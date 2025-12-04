package com.chess.client.network;

import com.chess.client.protocol.MessageType;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import javafx.application.Platform;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class ServerConnection {
    private Socket serverSocket;
    private BufferedReader inputFromServer;
    private PrintWriter outputToServer;
    private int sequenceNumberOut;
    private boolean isConnected;
    private MessageHandler messageHandler;
    private Thread receiverThread;

    public ServerConnection(MessageHandler messageHandler) {
        this.messageHandler = messageHandler;
        this.sequenceNumberOut = 0;
        this.isConnected = false;
    }

    
    public boolean connect(String serverAddress, int serverPort) {
        try {
            serverSocket = new Socket(serverAddress, serverPort);
            inputFromServer = new BufferedReader(new InputStreamReader(serverSocket.getInputStream()));
            outputToServer = new PrintWriter(serverSocket.getOutputStream(), true);
            isConnected = true;

            
            receiverThread = new Thread(new MessageReceiver());
            receiverThread.setDaemon(true);
            receiverThread.start();

            System.out.println("Connected to server at " + serverAddress + ":" + serverPort);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to connect to server");
            return false;
        }
    }

    
    public void disconnect() {
        isConnected = false;
        try {
            if (inputFromServer != null) inputFromServer.close();
            if (outputToServer != null) outputToServer.close();
            if (serverSocket != null) serverSocket.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
        System.out.println("Disconnected from server");
    }

    
    private void sendMessage(MessageType messageType, JsonObject payloadData) {
        try {
            JsonObject messageObject = new JsonObject();
            messageObject.addProperty("type", messageType.toString());
            messageObject.addProperty("seq", sequenceNumberOut);
            messageObject.add("payload", payloadData);

            String messageJson = messageObject.toString();
            outputToServer.println(messageJson);

            sequenceNumberOut = sequenceNumberOut + 1;
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Failed to send message");
        }
    }

    
    public void sendLoginRequest(String username, String password) {
        JsonObject payloadData = new JsonObject();
        payloadData.addProperty("username", username);
        payloadData.addProperty("password", password);
        sendMessage(MessageType.LOGIN_REQUEST, payloadData);
    }

    
    public void sendRegisterRequest(String username, String password, String email, String countryCode) {
        JsonObject payloadData = new JsonObject();
        payloadData.addProperty("username", username);
        payloadData.addProperty("password", password);
        payloadData.addProperty("email", email);
        payloadData.addProperty("countryCode", countryCode);
        sendMessage(MessageType.REGISTER_REQUEST, payloadData);
    }

    
    public void sendJoinQueue(String gameFormat) {
        JsonObject payloadData = new JsonObject();
        payloadData.addProperty("format", gameFormat);
        sendMessage(MessageType.JOIN_QUEUE, payloadData);
    }
    
    
    public void sendJoinQueue() {
        sendJoinQueue("Blitz");
    }

    
    public void sendLeaveQueue() {
        JsonObject payloadData = new JsonObject();
        sendMessage(MessageType.LEAVE_QUEUE, payloadData);
    }

    
    public void sendMove(String gameId, String fromSquare, String toSquare, String promotionPiece) {
        JsonObject payloadData = new JsonObject();
        payloadData.addProperty("gameId", gameId);
        payloadData.addProperty("from", fromSquare);
        payloadData.addProperty("to", toSquare);
        if (promotionPiece != null) {
            payloadData.addProperty("promotion", promotionPiece);
        } else {
            payloadData.add("promotion", null);
        }
        sendMessage(MessageType.MOVE, payloadData);
    }

    
    public void sendGameOver(String gameId, String winner, String reason, String pgnString) {
        JsonObject payloadData = new JsonObject();
        payloadData.addProperty("gameId", gameId);
        payloadData.addProperty("winner", winner);
        payloadData.addProperty("reason", reason);
        payloadData.addProperty("pgn", pgnString);
        sendMessage(MessageType.GAME_OVER, payloadData);
    }

    
    public void sendResign(String gameId) {
        JsonObject payloadData = new JsonObject();
        payloadData.addProperty("gameId", gameId);
        sendMessage(MessageType.RESIGN, payloadData);
    }

    
    public void sendChat(String gameId, String messageText) {
        JsonObject payloadData = new JsonObject();
        payloadData.addProperty("gameId", gameId);
        payloadData.addProperty("message", messageText);
        sendMessage(MessageType.CHAT, payloadData);
    }

    
    public void sendDrawOffer(String gameId) {
        JsonObject payloadData = new JsonObject();
        payloadData.addProperty("gameId", gameId);
        sendMessage(MessageType.DRAW_OFFER, payloadData);
    }

    
    public void sendDrawResponse(String gameId, boolean accepted) {
        JsonObject payloadData = new JsonObject();
        payloadData.addProperty("gameId", gameId);
        payloadData.addProperty("accepted", accepted);
        sendMessage(MessageType.DRAW_RESPONSE, payloadData);
    }

    
    public void sendLeaderboardRequest() {
        JsonObject payloadData = new JsonObject();
        sendMessage(MessageType.LEADERBOARD_REQUEST, payloadData);
    }

    public boolean isConnected() {
        return isConnected;
    }

    
    private class MessageReceiver implements Runnable {
        @Override
        public void run() {
            try {
                String messageJson;
                while (isConnected && (messageJson = inputFromServer.readLine()) != null) {
                    handleIncomingMessage(messageJson);
                }
            } catch (Exception e) {
                if (isConnected) {
                    e.printStackTrace();
                    System.out.println("Connection lost");
                }
            } finally {
                isConnected = false;
                
                Platform.runLater(() -> messageHandler.handleDisconnected());
            }
        }

        
        private void handleIncomingMessage(String messageJson) {
            try {
                JsonObject parsedJson = JsonParser.parseString(messageJson).getAsJsonObject();

                String messageTypeString = parsedJson.get("type").getAsString();
                MessageType messageType = MessageType.valueOf(messageTypeString);
                JsonObject payloadData = parsedJson.getAsJsonObject("payload");

                
                Platform.runLater(() -> {
                    switch (messageType) {
                        case LOGIN_SUCCESS:
                            messageHandler.handleLoginSuccess(payloadData);
                            break;
                        case LOGIN_FAILURE:
                            messageHandler.handleLoginFailure(payloadData);
                            break;
                        case REGISTER_SUCCESS:
                            messageHandler.handleRegisterSuccess(payloadData);
                            break;
                        case REGISTER_FAILURE:
                            messageHandler.handleRegisterFailure(payloadData);
                            break;
                        case GAME_START:
                            messageHandler.handleGameStart(payloadData);
                            break;
                        case MOVE:
                            messageHandler.handleMove(payloadData);
                            break;
                        case GAME_OVER:
                            messageHandler.handleGameOver(payloadData);
                            break;
                        case RESIGN:
                            messageHandler.handleResign(payloadData);
                            break;
                        case DRAW_OFFER:
                            messageHandler.handleDrawOffer(payloadData);
                            break;
                        case DRAW_RESPONSE:
                            messageHandler.handleDrawResponse(payloadData);
                            break;
                        case CHAT:
                            messageHandler.handleChat(payloadData);
                            break;
                        case LEADERBOARD_RESPONSE:
                            messageHandler.handleLeaderboardResponse(payloadData);
                            break;
                        case ERROR:
                            messageHandler.handleError(payloadData);
                            break;
                        default:
                            System.out.println("Unknown message type: " + messageType);
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                System.out.println("Failed to parse message");
            }
        }
    }
}
