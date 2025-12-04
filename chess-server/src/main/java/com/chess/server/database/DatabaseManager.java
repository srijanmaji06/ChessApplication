package com.chess.server.database;

import org.mindrot.jbcrypt.BCrypt;
import java.sql.*;
import java.io.BufferedReader;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DatabaseManager {
    private Connection databaseConnection;

    public DatabaseManager(String databasePath) {
        try {
            databaseConnection = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
            initializeSchema();
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to connect to database");
        }
    }

    
    private void initializeSchema() {
        try {
            Statement schemaStatement = databaseConnection.createStatement();
            
            
            
            schemaStatement.execute(
                "CREATE TABLE IF NOT EXISTS users (" +
                "user_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "username VARCHAR(20) NOT NULL UNIQUE, " +
                "password_hash VARCHAR(255) NOT NULL, " +
                "email VARCHAR(100) UNIQUE, " +
                "country_code CHAR(2) DEFAULT 'XX', " +
                "avatar_id INTEGER DEFAULT 0, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)"
            );

            
            schemaStatement.execute(
                "CREATE TABLE IF NOT EXISTS player_stats (" +
                "user_id INTEGER PRIMARY KEY, " +
                "elo_rating INTEGER DEFAULT 1200, " +
                "total_games INTEGER DEFAULT 0, " +
                "wins INTEGER DEFAULT 0, " +
                "losses INTEGER DEFAULT 0, " +
                "draws INTEGER DEFAULT 0, " +
                "FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE)"
            );

            
            schemaStatement.execute(
                "CREATE TABLE IF NOT EXISTS games (" +
                "game_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "white_player_id INTEGER NOT NULL, " +
                "black_player_id INTEGER NOT NULL, " +
                "winner_id INTEGER, " +
                "result_type VARCHAR(20), " +
                "pgn_string TEXT, " +
                "played_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (white_player_id) REFERENCES users(user_id), " +
                "FOREIGN KEY (black_player_id) REFERENCES users(user_id))"
            );

            
            schemaStatement.execute(
                "CREATE TABLE IF NOT EXISTS friendships (" +
                "user_id INTEGER NOT NULL, " +
                "friend_id INTEGER NOT NULL, " +
                "status VARCHAR(10) DEFAULT 'PENDING', " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "PRIMARY KEY (user_id, friend_id), " +
                "FOREIGN KEY (user_id) REFERENCES users(user_id), " +
                "FOREIGN KEY (friend_id) REFERENCES users(user_id))"
            );

            
            schemaStatement.execute("CREATE INDEX IF NOT EXISTS idx_elo_rating ON player_stats(elo_rating)");
            schemaStatement.execute("CREATE INDEX IF NOT EXISTS idx_white_player ON games(white_player_id)");
            schemaStatement.execute("CREATE INDEX IF NOT EXISTS idx_black_player ON games(black_player_id)");

            schemaStatement.close();
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to initialize schema");
        }
    }

    
    public boolean registerUser(String username, String password, String email, String countryCode) {
        try {
            
            String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt());

            PreparedStatement insertUserStatement = databaseConnection.prepareStatement(
                "INSERT INTO users (username, password_hash, email, country_code) VALUES (?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS
            );
            insertUserStatement.setString(1, username);
            insertUserStatement.setString(2, hashedPassword);
            
            if (email == null || email.trim().isEmpty()) {
                insertUserStatement.setNull(3, Types.VARCHAR);
            } else {
                insertUserStatement.setString(3, email);
            }
            insertUserStatement.setString(4, countryCode);

            int rowsAffected = insertUserStatement.executeUpdate();
            
            if (rowsAffected > 0) {
                ResultSet generatedKeys = insertUserStatement.getGeneratedKeys();
                if (generatedKeys.next()) {
                    int newUserId = generatedKeys.getInt(1);
                    
                    
                    PreparedStatement insertStatsStatement = databaseConnection.prepareStatement(
                        "INSERT INTO player_stats (user_id) VALUES (?)"
                    );
                    insertStatsStatement.setInt(1, newUserId);
                    insertStatsStatement.executeUpdate();
                    insertStatsStatement.close();
                }
                generatedKeys.close();
            }

            insertUserStatement.close();
            return rowsAffected > 0;
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Registration failed");
            return false;
        }
    }

    
    public int authenticateUser(String username, String password) {
        try {
            PreparedStatement selectStatement = databaseConnection.prepareStatement(
                "SELECT user_id, password_hash FROM users WHERE username = ?"
            );
            selectStatement.setString(1, username);

            ResultSet resultSet = selectStatement.executeQuery();
            
            if (resultSet.next()) {
                int userId = resultSet.getInt("user_id");
                String storedHash = resultSet.getString("password_hash");
                
                
                if (BCrypt.checkpw(password, storedHash)) {
                    resultSet.close();
                    selectStatement.close();
                    return userId;
                }
            }

            resultSet.close();
            selectStatement.close();
            return -1;
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Authentication failed");
            return -1;
        }
    }

    
    public Map<String, Object> getUserProfile(int userId) {
        try {
            PreparedStatement selectStatement = databaseConnection.prepareStatement(
                "SELECT u.user_id, u.username, u.email, u.country_code, u.avatar_id, " +
                "p.elo_rating, p.total_games, p.wins, p.losses, p.draws " +
                "FROM users u " +
                "LEFT JOIN player_stats p ON u.user_id = p.user_id " +
                "WHERE u.user_id = ?"
            );
            selectStatement.setInt(1, userId);

            ResultSet resultSet = selectStatement.executeQuery();
            
            if (resultSet.next()) {
                Map<String, Object> profileData = new HashMap<>();
                profileData.put("userId", resultSet.getInt("user_id"));
                profileData.put("username", resultSet.getString("username"));
                profileData.put("email", resultSet.getString("email"));
                profileData.put("countryCode", resultSet.getString("country_code"));
                profileData.put("avatarId", resultSet.getInt("avatar_id"));
                profileData.put("eloRating", resultSet.getInt("elo_rating"));
                profileData.put("totalGames", resultSet.getInt("total_games"));
                profileData.put("wins", resultSet.getInt("wins"));
                profileData.put("losses", resultSet.getInt("losses"));
                profileData.put("draws", resultSet.getInt("draws"));
                
                resultSet.close();
                selectStatement.close();
                return profileData;
            }

            resultSet.close();
            selectStatement.close();
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to get user profile");
            return null;
        }
    }

    
    public void updateElo(int userId, int newEloRating) {
        try {
            PreparedStatement updateStatement = databaseConnection.prepareStatement(
                "UPDATE player_stats SET elo_rating = ? WHERE user_id = ?"
            );
            updateStatement.setInt(1, newEloRating);
            updateStatement.setInt(2, userId);
            updateStatement.executeUpdate();
            updateStatement.close();
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to update Elo");
        }
    }

    
    public void saveGame(int whitePlayerId, int blackPlayerId, Integer winnerId, String resultType, String pgnString) {
        try {
            
            PreparedStatement insertGameStatement = databaseConnection.prepareStatement(
                "INSERT INTO games (white_player_id, black_player_id, winner_id, result_type, pgn_string) VALUES (?, ?, ?, ?, ?)"
            );
            insertGameStatement.setInt(1, whitePlayerId);
            insertGameStatement.setInt(2, blackPlayerId);
            if (winnerId != null) {
                insertGameStatement.setInt(3, winnerId);
            } else {
                insertGameStatement.setNull(3, Types.INTEGER);
            }
            insertGameStatement.setString(4, resultType);
            insertGameStatement.setString(5, pgnString);
            insertGameStatement.executeUpdate();
            insertGameStatement.close();

            
            updatePlayerStatsAfterGame(whitePlayerId, blackPlayerId, winnerId);

        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to save game");
        }
    }

    
    private void updatePlayerStatsAfterGame(int whitePlayerId, int blackPlayerId, Integer winnerId) {
        try {
            PreparedStatement updateWhiteStatement = databaseConnection.prepareStatement(
                "UPDATE player_stats SET total_games = total_games + 1, " +
                "wins = wins + ?, losses = losses + ?, draws = draws + ? WHERE user_id = ?"
            );
            
            PreparedStatement updateBlackStatement = databaseConnection.prepareStatement(
                "UPDATE player_stats SET total_games = total_games + 1, " +
                "wins = wins + ?, losses = losses + ?, draws = draws + ? WHERE user_id = ?"
            );

            if (winnerId == null) {
                
                updateWhiteStatement.setInt(1, 0);
                updateWhiteStatement.setInt(2, 0);
                updateWhiteStatement.setInt(3, 1);
                updateWhiteStatement.setInt(4, whitePlayerId);
                
                updateBlackStatement.setInt(1, 0);
                updateBlackStatement.setInt(2, 0);
                updateBlackStatement.setInt(3, 1);
                updateBlackStatement.setInt(4, blackPlayerId);
            } else if (winnerId == whitePlayerId) {
                
                updateWhiteStatement.setInt(1, 1);
                updateWhiteStatement.setInt(2, 0);
                updateWhiteStatement.setInt(3, 0);
                updateWhiteStatement.setInt(4, whitePlayerId);
                
                updateBlackStatement.setInt(1, 0);
                updateBlackStatement.setInt(2, 1);
                updateBlackStatement.setInt(3, 0);
                updateBlackStatement.setInt(4, blackPlayerId);
            } else {
                
                updateWhiteStatement.setInt(1, 0);
                updateWhiteStatement.setInt(2, 1);
                updateWhiteStatement.setInt(3, 0);
                updateWhiteStatement.setInt(4, whitePlayerId);
                
                updateBlackStatement.setInt(1, 1);
                updateBlackStatement.setInt(2, 0);
                updateBlackStatement.setInt(3, 0);
                updateBlackStatement.setInt(4, blackPlayerId);
            }

            updateWhiteStatement.executeUpdate();
            updateBlackStatement.executeUpdate();
            
            updateWhiteStatement.close();
            updateBlackStatement.close();
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to update stats");
        }
    }

    
    public List<Map<String, Object>> getLeaderboard(int limitCount) {
        List<Map<String, Object>> leaderboardList = new ArrayList<>();
        
        try {
            PreparedStatement selectStatement = databaseConnection.prepareStatement(
                "SELECT u.username, p.elo_rating, u.country_code " +
                "FROM player_stats p " +
                "JOIN users u ON p.user_id = u.user_id " +
                "ORDER BY p.elo_rating DESC " +
                "LIMIT ?"
            );
            selectStatement.setInt(1, limitCount);

            ResultSet resultSet = selectStatement.executeQuery();
            
            while (resultSet.next()) {
                Map<String, Object> playerData = new HashMap<>();
                playerData.put("username", resultSet.getString("username"));
                playerData.put("elo", resultSet.getInt("elo_rating"));
                playerData.put("country", resultSet.getString("country_code"));
                leaderboardList.add(playerData);
            }

            resultSet.close();
            selectStatement.close();
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to get leaderboard");
        }

        return leaderboardList;
    }

    
    public int getUserIdByUsername(String username) {
        try {
            PreparedStatement selectStatement = databaseConnection.prepareStatement(
                "SELECT user_id FROM users WHERE username = ?"
            );
            selectStatement.setString(1, username);

            ResultSet resultSet = selectStatement.executeQuery();
            
            if (resultSet.next()) {
                int userId = resultSet.getInt("user_id");
                resultSet.close();
                selectStatement.close();
                return userId;
            }

            resultSet.close();
            selectStatement.close();
            return -1;
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to get user ID");
            return -1;
        }
    }

    public void closeConnection() {
        try {
            if (databaseConnection != null) {
                databaseConnection.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
