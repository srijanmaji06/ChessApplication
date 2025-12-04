package com.chess.server.network;

import com.chess.server.ChessServer;
import com.chess.server.protocol.MessageEnvelope;
import com.chess.server.protocol.MessageType;
import com.google.gson.*;
import java.io.*;
import java.net.Socket;
import java.util.Map;

public class ClientHandler implements Runnable {
    private Socket clientSocket;
    private BufferedReader inputFromClient;
    private PrintWriter outputToClient;
    private int sequenceNumberOut;
    private boolean isConnected;
    
    private Integer authenticatedUserId;
    private Map<String, Object> userProfileData;
    
    private ChessServer serverInstance;

    public ClientHandler(Socket clientSocket, ChessServer serverInstance) {
        this.clientSocket = clientSocket;
        this.serverInstance = serverInstance;
        this.sequenceNumberOut = 0;
        this.isConnected = true;
        this.authenticatedUserId = null;

        try {
            this.inputFromClient = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
            this.outputToClient = new PrintWriter(clientSocket.getOutputStream(), true);
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to create streams");
        }
    }

    @Override
    public void run() {
        System.out.println("Client connected from " + clientSocket.getInetAddress());

        try {
            String messageJson;
            while (isConnected && (messageJson = inputFromClient.readLine()) != null) {
                handleIncomingMessage(messageJson);
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Client disconnected unexpectedly");
        } finally {
            disconnect();
        }
    }

    
    private void handleIncomingMessage(String messageJson) {
        try {
            JsonObject parsedJson = JsonParser.parseString(messageJson).getAsJsonObject();
            
            String messageTypeString = parsedJson.get("type").getAsString();
            MessageType messageType = MessageType.valueOf(messageTypeString);
            int sequenceNumber = parsedJson.get("seq").getAsInt();
            JsonObject payloadData = parsedJson.getAsJsonObject("payload");

            
            switch (messageType) {
                case LOGIN_REQUEST:
                    handleLoginRequest(payloadData);
                    break;
                case REGISTER_REQUEST:
                    handleRegisterRequest(payloadData);
                    break;
                case JOIN_QUEUE:
                    handleJoinQueue(payloadData);
                    break;
                case LEAVE_QUEUE:
                    handleLeaveQueue(payloadData);
                    break;
                case MOVE:
                    handleMove(payloadData);
                    break;
                case GAME_OVER:
                    handleGameOver(payloadData);
                    break;
                case RESIGN:
                    handleResign(payloadData);
                    break;
                case CHAT:
                    handleChat(payloadData);
                    break;
                case DRAW_OFFER:
                    handleDrawOffer(payloadData);
                    break;
                case DRAW_RESPONSE:
                    handleDrawResponse(payloadData);
                    break;
                case LEADERBOARD_REQUEST:
                    handleLeaderboardRequest(payloadData);
                    break;
                default:
                    System.out.println("Unknown message type: " + messageType);
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to handle message");
        }
    }

    private void handleLoginRequest(JsonObject payloadData) {
        String username = payloadData.get("username").getAsString();
        String password = payloadData.get("password").getAsString();

        int userId = serverInstance.getDatabaseManager().authenticateUser(username, password);

        if (userId != -1) {
            this.authenticatedUserId = userId;
            this.userProfileData = serverInstance.getDatabaseManager().getUserProfile(userId);

            JsonObject responsePayload = new JsonObject();
            responsePayload.addProperty("userId", userId);
            responsePayload.addProperty("username", userProfileData.get("username").toString());
            responsePayload.addProperty("elo", Integer.parseInt(userProfileData.get("eloRating").toString()));
            responsePayload.addProperty("countryCode", userProfileData.get("countryCode").toString());
            responsePayload.addProperty("avatarId", Integer.parseInt(userProfileData.get("avatarId").toString()));

            sendMessage(MessageType.LOGIN_SUCCESS, responsePayload);
        } else {
            JsonObject responsePayload = new JsonObject();
            responsePayload.addProperty("reason", "Invalid credentials");
            sendMessage(MessageType.LOGIN_FAILURE, responsePayload);
        }
    }

    private void handleRegisterRequest(JsonObject payloadData) {
        String username = payloadData.get("username").getAsString();
        String password = payloadData.get("password").getAsString();
        String email = payloadData.has("email") ? payloadData.get("email").getAsString() : "";
        String countryCode = payloadData.has("countryCode") ? payloadData.get("countryCode").getAsString() : "XX";

        boolean registrationSuccess = serverInstance.getDatabaseManager().registerUser(username, password, email, countryCode);

        if (registrationSuccess) {
            JsonObject responsePayload = new JsonObject();
            responsePayload.addProperty("message", "Registration successful");
            sendMessage(MessageType.REGISTER_SUCCESS, responsePayload);
        } else {
            JsonObject responsePayload = new JsonObject();
            responsePayload.addProperty("reason", "Username already exists");
            sendMessage(MessageType.REGISTER_FAILURE, responsePayload);
        }
    }

    private void handleJoinQueue(JsonObject payloadData) {
        if (authenticatedUserId == null) {
            sendError("Not authenticated");
            return;
        }

        
        String gameFormat = "Blitz"; 
        if (payloadData.has("format")) {
            gameFormat = payloadData.get("format").getAsString();
        }
        
        
        userProfileData.put("gameFormat", gameFormat);
        
        serverInstance.addToMatchmakingQueue(this, userProfileData);
    }

    private void handleLeaveQueue(JsonObject payloadData) {
        serverInstance.removeFromMatchmakingQueue(this);
    }

    private void handleMove(JsonObject payloadData) {
        String gameId = payloadData.get("gameId").getAsString();
        
        
        serverInstance.relayMoveToOpponent(this, gameId, payloadData);
    }

    private void handleGameOver(JsonObject payloadData) {
        String gameId = payloadData.get("gameId").getAsString();
        String winner = payloadData.get("winner").getAsString();
        String reason = payloadData.get("reason").getAsString();
        String pgnString = payloadData.get("pgn").getAsString();

        
        ClientHandler opponentHandler = serverInstance.getOpponentHandler(this, gameId);
        Map<String, Object> whitePlayerData = serverInstance.getWhitePlayerData(gameId);
        Map<String, Object> blackPlayerData = serverInstance.getBlackPlayerData(gameId);
        
        if (whitePlayerData == null || blackPlayerData == null) {
            return; 
        }
        
        int whiteUserId = Integer.parseInt(whitePlayerData.get("userId").toString());
        int blackUserId = Integer.parseInt(blackPlayerData.get("userId").toString());
        
        
        int[] newEloRatings = serverInstance.handleGameOver(gameId, winner, reason, pgnString);
        
        if (newEloRatings == null) {
            return; 
        }
        
        
        JsonObject gameOverPayload = new JsonObject();
        gameOverPayload.addProperty("gameId", gameId);
        gameOverPayload.addProperty("winner", winner);
        gameOverPayload.addProperty("reason", reason);
        gameOverPayload.addProperty("pgn", pgnString);
        gameOverPayload.addProperty("whiteNewElo", newEloRatings[0]);
        gameOverPayload.addProperty("blackNewElo", newEloRatings[1]);
        
        
        int senderUserId = authenticatedUserId;
        int senderNewElo = (senderUserId == whiteUserId) ? newEloRatings[0] : newEloRatings[1];
        int opponentUserId = (senderUserId == whiteUserId) ? blackUserId : whiteUserId;
        int opponentNewElo = (senderUserId == whiteUserId) ? newEloRatings[1] : newEloRatings[0];
        
        
        JsonObject senderPayload = gameOverPayload.deepCopy();
        senderPayload.addProperty("yourNewElo", senderNewElo);
        sendMessage(MessageType.GAME_OVER, senderPayload);
        
        
        if (opponentHandler != null) {
            JsonObject opponentPayload = gameOverPayload.deepCopy();
            opponentPayload.addProperty("yourNewElo", opponentNewElo);
            opponentHandler.sendMessage(MessageType.GAME_OVER, opponentPayload);
        }
    }

    private void handleResign(JsonObject payloadData) {
        String gameId = payloadData.get("gameId").getAsString();
        
        
        String resignerColor = serverInstance.getPlayerColorInGame(this, gameId);
        if (resignerColor == null) {
            return; 
        }
        
        String winner = resignerColor.equals("WHITE") ? "BLACK" : "WHITE";
        
        
        ClientHandler opponentHandler = serverInstance.getOpponentHandler(this, gameId);
        Map<String, Object> whitePlayerData = serverInstance.getWhitePlayerData(gameId);
        Map<String, Object> blackPlayerData = serverInstance.getBlackPlayerData(gameId);
        
        if (whitePlayerData == null || blackPlayerData == null) {
            return; 
        }
        
        int whiteUserId = Integer.parseInt(whitePlayerData.get("userId").toString());
        int blackUserId = Integer.parseInt(blackPlayerData.get("userId").toString());
        
        
        int[] newEloRatings = serverInstance.handleGameOver(gameId, winner, "RESIGNATION", "");
        
        if (newEloRatings == null) {
            return; 
        }
        
        
        JsonObject gameOverPayload = new JsonObject();
        gameOverPayload.addProperty("gameId", gameId);
        gameOverPayload.addProperty("winner", winner);
        gameOverPayload.addProperty("reason", "RESIGNATION");
        gameOverPayload.addProperty("pgn", "");
        gameOverPayload.addProperty("whiteNewElo", newEloRatings[0]);
        gameOverPayload.addProperty("blackNewElo", newEloRatings[1]);
        
        
        int resignerUserId = authenticatedUserId;
        int resignerNewElo = (resignerUserId == whiteUserId) ? newEloRatings[0] : newEloRatings[1];
        int opponentUserId = (resignerUserId == whiteUserId) ? blackUserId : whiteUserId;
        int opponentNewElo = (resignerUserId == whiteUserId) ? newEloRatings[1] : newEloRatings[0];
        
        
        JsonObject resignerPayload = gameOverPayload.deepCopy();
        resignerPayload.addProperty("yourNewElo", resignerNewElo);
        sendMessage(MessageType.GAME_OVER, resignerPayload);
        
        
        if (opponentHandler != null) {
            JsonObject opponentPayload = gameOverPayload.deepCopy();
            opponentPayload.addProperty("yourNewElo", opponentNewElo);
            opponentHandler.sendMessage(MessageType.GAME_OVER, opponentPayload);
        }
    }

    private void handleChat(JsonObject payloadData) {
        String gameId = payloadData.get("gameId").getAsString();
        serverInstance.relayMessageToOpponent(this, gameId, MessageType.CHAT, payloadData);
    }

    private void handleDrawOffer(JsonObject payloadData) {
        String gameId = payloadData.get("gameId").getAsString();
        serverInstance.relayMessageToOpponent(this, gameId, MessageType.DRAW_OFFER, payloadData);
    }

    private void handleDrawResponse(JsonObject payloadData) {
        String gameId = payloadData.get("gameId").getAsString();
        boolean accepted = payloadData.get("accepted").getAsBoolean();
        
        if (accepted) {
            
            
            
            ClientHandler opponentHandler = serverInstance.getOpponentHandler(this, gameId);
            Map<String, Object> whitePlayerData = serverInstance.getWhitePlayerData(gameId);
            Map<String, Object> blackPlayerData = serverInstance.getBlackPlayerData(gameId);
            
            if (whitePlayerData == null || blackPlayerData == null) {
                return; 
            }
            
            int whiteUserId = Integer.parseInt(whitePlayerData.get("userId").toString());
            int blackUserId = Integer.parseInt(blackPlayerData.get("userId").toString());
            
            
            int[] newEloRatings = serverInstance.handleGameOver(gameId, "DRAW", "DRAW_AGREEMENT", "");
            
            if (newEloRatings == null) {
                return; 
            }
            
            
            JsonObject gameOverPayload = new JsonObject();
            gameOverPayload.addProperty("gameId", gameId);
            gameOverPayload.addProperty("winner", "DRAW");
            gameOverPayload.addProperty("reason", "DRAW_AGREEMENT");
            gameOverPayload.addProperty("pgn", "");
            gameOverPayload.addProperty("whiteNewElo", newEloRatings[0]);
            gameOverPayload.addProperty("blackNewElo", newEloRatings[1]);
            
            
            int responderUserId = authenticatedUserId;
            int responderNewElo = (responderUserId == whiteUserId) ? newEloRatings[0] : newEloRatings[1];
            int offererUserId = (responderUserId == whiteUserId) ? blackUserId : whiteUserId;
            int offererNewElo = (responderUserId == whiteUserId) ? newEloRatings[1] : newEloRatings[0];
            
            
            JsonObject responderPayload = gameOverPayload.deepCopy();
            responderPayload.addProperty("yourNewElo", responderNewElo);
            sendMessage(MessageType.GAME_OVER, responderPayload);
            
            
            if (opponentHandler != null) {
                JsonObject offererPayload = gameOverPayload.deepCopy();
                offererPayload.addProperty("yourNewElo", offererNewElo);
                opponentHandler.sendMessage(MessageType.GAME_OVER, offererPayload);
            }
        } else {
            
            serverInstance.relayMessageToOpponent(this, gameId, MessageType.DRAW_RESPONSE, payloadData);
        }
    }

    private void handleLeaderboardRequest(JsonObject payloadData) {
        var leaderboardData = serverInstance.getDatabaseManager().getLeaderboard(10);

        JsonObject responsePayload = new JsonObject();
        JsonArray topPlayersArray = new JsonArray();

        for (Map<String, Object> playerData : leaderboardData) {
            JsonObject playerObject = new JsonObject();
            playerObject.addProperty("username", playerData.get("username").toString());
            playerObject.addProperty("elo", Integer.parseInt(playerData.get("elo").toString()));
            topPlayersArray.add(playerObject);
        }

        responsePayload.add("topPlayers", topPlayersArray);
        sendMessage(MessageType.LEADERBOARD_RESPONSE, responsePayload);
    }

    
    public void sendMessage(MessageType messageType, JsonObject payloadData) {
        try {
            JsonObject messageObject = new JsonObject();
            messageObject.addProperty("type", messageType.toString());
            messageObject.addProperty("seq", sequenceNumberOut);
            messageObject.add("payload", payloadData);

            String messageJson = messageObject.toString();
            outputToClient.println(messageJson);
            
            sequenceNumberOut = sequenceNumberOut + 1;
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to send message");
        }
    }

    private void sendError(String errorMessage) {
        JsonObject errorPayload = new JsonObject();
        errorPayload.addProperty("message", errorMessage);
        sendMessage(MessageType.ERROR, errorPayload);
    }

    public void disconnect() {
        isConnected = false;
        
        
        serverInstance.removeFromMatchmakingQueue(this);
        
        
        serverInstance.handleDisconnect(this);

        try {
            if (inputFromClient != null) inputFromClient.close();
            if (outputToClient != null) outputToClient.close();
            if (clientSocket != null) clientSocket.close();
        } catch (Exception e) {
            e.printStackTrace();
        }

        System.out.println("Client disconnected");
    }

    public Integer getAuthenticatedUserId() {
        return authenticatedUserId;
    }

    public Map<String, Object> getUserProfileData() {
        return userProfileData;
    }

    public boolean isAuthenticated() {
        return authenticatedUserId != null;
    }
}
