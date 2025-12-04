package com.chess.server;

import com.chess.server.database.DatabaseManager;
import com.chess.server.elo.EloCalculator;
import com.chess.server.game.GameRoom;
import com.chess.server.matchmaking.MatchmakingQueue;
import com.chess.server.network.ClientHandler;
import com.chess.server.protocol.MessageType;
import com.google.gson.JsonObject;

import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChessServer {
    private ServerSocket serverSocket;
    private List<ClientHandler> connectedClients;
    private Map<String, GameRoom> activeGameRooms;
    private MatchmakingQueue matchmakingQueue;
    private DatabaseManager databaseManager;
    private boolean isServerRunning;
    private int nextRoomId;

    public ChessServer() {
        this.connectedClients = new CopyOnWriteArrayList<>();
        this.activeGameRooms = new ConcurrentHashMap<>();
        this.matchmakingQueue = new MatchmakingQueue();
        this.databaseManager = new DatabaseManager("chess.db");
        this.isServerRunning = false;
        this.nextRoomId = 1;
    }

    public void start() {
        try {
            serverSocket = new ServerSocket(5000);
            isServerRunning = true;
            System.out.println("Chess Server started on port 5000");

            
            Thread matchmakingThread = new Thread(new MatchmakingMonitor());
            matchmakingThread.setDaemon(true);
            matchmakingThread.start();

            
            while (isServerRunning) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    ClientHandler newClientHandler = new ClientHandler(clientSocket, this);
                    connectedClients.add(newClientHandler);

                    Thread clientThread = new Thread(newClientHandler);
                    clientThread.start();
                } catch (Exception e) {
                    if (isServerRunning) {
                        e.printStackTrace();
                        System.out.println("Error accepting client");
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Server failed to start");
        }
    }

    public void stop() {
        isServerRunning = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        databaseManager.closeConnection();
    }

    
    public void addToMatchmakingQueue(ClientHandler playerHandler, Map<String, Object> playerData) {
        matchmakingQueue.addPlayer(playerHandler, playerData);
    }

    
    public void removeFromMatchmakingQueue(ClientHandler playerHandler) {
        matchmakingQueue.removePlayer(playerHandler);
    }

    
    private void createGameRoom(ClientHandler player1Handler, ClientHandler player2Handler,
                                Map<String, Object> player1Data, Map<String, Object> player2Data) {
        String roomId = "room_" + nextRoomId;
        nextRoomId = nextRoomId + 1;

        
        boolean player1IsWhite = (System.currentTimeMillis() % 2) == 0;
        
        ClientHandler whiteHandler;
        ClientHandler blackHandler;
        Map<String, Object> whiteData;
        Map<String, Object> blackData;

        if (player1IsWhite) {
            whiteHandler = player1Handler;
            blackHandler = player2Handler;
            whiteData = player1Data;
            blackData = player2Data;
        } else {
            whiteHandler = player2Handler;
            blackHandler = player1Handler;
            whiteData = player2Data;
            blackData = player1Data;
        }

        GameRoom newGameRoom = new GameRoom(roomId, whiteHandler, blackHandler, whiteData, blackData);
        activeGameRooms.put(roomId, newGameRoom);

        
        JsonObject whitePayload = new JsonObject();
        whitePayload.addProperty("gameId", roomId);
        whitePayload.addProperty("opponentName", blackData.get("username").toString());
        whitePayload.addProperty("opponentElo", Integer.parseInt(blackData.get("eloRating").toString()));
        whitePayload.addProperty("yourColor", "WHITE");
        whiteHandler.sendMessage(MessageType.GAME_START, whitePayload);

        JsonObject blackPayload = new JsonObject();
        blackPayload.addProperty("gameId", roomId);
        blackPayload.addProperty("opponentName", whiteData.get("username").toString());
        blackPayload.addProperty("opponentElo", Integer.parseInt(whiteData.get("eloRating").toString()));
        blackPayload.addProperty("yourColor", "BLACK");
        blackHandler.sendMessage(MessageType.GAME_START, blackPayload);

        System.out.println("Game room " + roomId + " created: " + whiteData.get("username") + " vs " + blackData.get("username"));
    }

    
    public void relayMoveToOpponent(ClientHandler senderHandler, String gameId, JsonObject movePayload) {
        GameRoom gameRoom = activeGameRooms.get(gameId);
        if (gameRoom == null) {
            return;
        }

        
        gameRoom.updateTimeAfterMove();

        
        JsonObject enrichedPayload = movePayload.deepCopy();
        enrichedPayload.addProperty("whiteTime", gameRoom.getWhiteTimeRemaining());
        enrichedPayload.addProperty("blackTime", gameRoom.getBlackTimeRemaining());

        ClientHandler opponentHandler = gameRoom.getOpponentHandler(senderHandler);
        if (opponentHandler != null) {
            opponentHandler.sendMessage(MessageType.MOVE, enrichedPayload);
        }

        
        if (gameRoom.isTimeExpired()) {
            String winner = gameRoom.isWhiteTurn() ? "BLACK" : "WHITE";
            
            
            Map<String, Object> whitePlayerData = gameRoom.getWhitePlayerData();
            Map<String, Object> blackPlayerData = gameRoom.getBlackPlayerData();
            
            int whiteUserId = Integer.parseInt(whitePlayerData.get("userId").toString());
            int blackUserId = Integer.parseInt(blackPlayerData.get("userId").toString());
            
            
            int[] newEloRatings = handleGameOver(gameId, winner, "TIMEOUT", "");
            
            if (newEloRatings != null) {
                
                JsonObject gameOverPayload = new JsonObject();
                gameOverPayload.addProperty("gameId", gameId);
                gameOverPayload.addProperty("winner", winner);
                gameOverPayload.addProperty("reason", "TIMEOUT");
                gameOverPayload.addProperty("pgn", "");
                gameOverPayload.addProperty("whiteNewElo", newEloRatings[0]);
                gameOverPayload.addProperty("blackNewElo", newEloRatings[1]);
                
                
                int senderUserId = senderHandler.getAuthenticatedUserId();
                int senderNewElo = (senderUserId == whiteUserId) ? newEloRatings[0] : newEloRatings[1];
                int opponentNewElo = (senderUserId == whiteUserId) ? newEloRatings[1] : newEloRatings[0];
                
                JsonObject senderPayload = gameOverPayload.deepCopy();
                senderPayload.addProperty("yourNewElo", senderNewElo);
                senderHandler.sendMessage(MessageType.GAME_OVER, senderPayload);
                
                
                if (opponentHandler != null) {
                    JsonObject opponentPayload = gameOverPayload.deepCopy();
                    opponentPayload.addProperty("yourNewElo", opponentNewElo);
                    opponentHandler.sendMessage(MessageType.GAME_OVER, opponentPayload);
                }
            }
        }
    }

    
    public void relayMessageToOpponent(ClientHandler senderHandler, String gameId, MessageType messageType, JsonObject payloadData) {
        GameRoom gameRoom = activeGameRooms.get(gameId);
        if (gameRoom == null) {
            return;
        }

        ClientHandler opponentHandler = gameRoom.getOpponentHandler(senderHandler);
        if (opponentHandler != null) {
            opponentHandler.sendMessage(messageType, payloadData);
        }
    }

    
    public int[] handleGameOver(String gameId, String winner, String reason, String pgnString) {
        GameRoom gameRoom = activeGameRooms.get(gameId);
        if (gameRoom == null) {
            return null;
        }

        Map<String, Object> whiteData = gameRoom.getWhitePlayerData();
        Map<String, Object> blackData = gameRoom.getBlackPlayerData();

        int whiteUserId = Integer.parseInt(whiteData.get("userId").toString());
        int blackUserId = Integer.parseInt(blackData.get("userId").toString());
        
        
        
        Map<String, Object> currentWhiteProfile = databaseManager.getUserProfile(whiteUserId);
        Map<String, Object> currentBlackProfile = databaseManager.getUserProfile(blackUserId);
        
        int whiteElo = Integer.parseInt(currentWhiteProfile.get("eloRating").toString());
        int blackElo = Integer.parseInt(currentBlackProfile.get("eloRating").toString());

        
        Integer winnerId = null;
        String eloResult;

        if (winner.equals("WHITE")) {
            winnerId = whiteUserId;
            eloResult = "WHITE_WIN";
        } else if (winner.equals("BLACK")) {
            winnerId = blackUserId;
            eloResult = "BLACK_WIN";
        } else {
            eloResult = "DRAW";
        }

        
        int[] newRatings = EloCalculator.calculateNewRatings(whiteElo, blackElo, eloResult);
        databaseManager.updateElo(whiteUserId, newRatings[0]);
        databaseManager.updateElo(blackUserId, newRatings[1]);

        
        databaseManager.saveGame(whiteUserId, blackUserId, winnerId, reason, pgnString);

        
        activeGameRooms.remove(gameId);

        System.out.println("Game " + gameId + " ended. Winner: " + winner + " (" + reason + ")");
        System.out.println("Elo changes: White " + whiteElo + " -> " + newRatings[0] + ", Black " + blackElo + " -> " + newRatings[1]);
        
        return newRatings; 
    }
    
    
    public String getPlayerColorInGame(ClientHandler playerHandler, String gameId) {
        GameRoom gameRoom = activeGameRooms.get(gameId);
        if (gameRoom == null) {
            return null;
        }
        return gameRoom.getPlayerColor(playerHandler);
    }
    
    
    public ClientHandler getOpponentHandler(ClientHandler playerHandler, String gameId) {
        GameRoom gameRoom = activeGameRooms.get(gameId);
        if (gameRoom == null) {
            return null;
        }
        return gameRoom.getOpponentHandler(playerHandler);
    }
    
    
    public Map<String, Object> getWhitePlayerData(String gameId) {
        GameRoom gameRoom = activeGameRooms.get(gameId);
        if (gameRoom == null) {
            return null;
        }
        return gameRoom.getWhitePlayerData();
    }
    
    
    public Map<String, Object> getBlackPlayerData(String gameId) {
        GameRoom gameRoom = activeGameRooms.get(gameId);
        if (gameRoom == null) {
            return null;
        }
        return gameRoom.getBlackPlayerData();
    }

    
    public void handleDisconnect(ClientHandler disconnectedHandler) {
        connectedClients.remove(disconnectedHandler);

        
        for (Map.Entry<String, GameRoom> entry : activeGameRooms.entrySet()) {
            GameRoom gameRoom = entry.getValue();
            if (gameRoom.containsPlayer(disconnectedHandler)) {
                String gameId = entry.getKey();
                
                
                String winner = gameRoom.getPlayerColor(disconnectedHandler).equals("WHITE") ? "BLACK" : "WHITE";
                handleGameOver(gameId, winner, "DISCONNECT", "");

                
                ClientHandler opponentHandler = gameRoom.getOpponentHandler(disconnectedHandler);
                if (opponentHandler != null) {
                    JsonObject notificationPayload = new JsonObject();
                    notificationPayload.addProperty("gameId", gameId);
                    notificationPayload.addProperty("winner", winner);
                    notificationPayload.addProperty("reason", "DISCONNECT");
                    notificationPayload.addProperty("pgn", "");
                    opponentHandler.sendMessage(MessageType.GAME_OVER, notificationPayload);
                }

                break;
            }
        }
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    
    private class MatchmakingMonitor implements Runnable {
        @Override
        public void run() {
            while (isServerRunning) {
                try {
                    Thread.sleep(1000);

                    
                    MatchmakingQueue.QueueEntry[] matchedPlayers = matchmakingQueue.findEloMatch();
                    
                    while (matchedPlayers != null) {
                        createGameRoom(
                            matchedPlayers[0].getPlayerHandler(),
                            matchedPlayers[1].getPlayerHandler(),
                            matchedPlayers[0].getPlayerData(),
                            matchedPlayers[1].getPlayerData()
                        );

                        matchedPlayers = matchmakingQueue.findEloMatch();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    System.out.println("Matchmaking monitor error");
                }
            }
        }
    }

    public static void main(String[] args) {
        ChessServer server = new ChessServer();
        server.start();
    }
}
