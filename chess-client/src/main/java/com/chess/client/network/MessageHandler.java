package com.chess.client.network;

import com.google.gson.JsonObject;

public interface MessageHandler {
    
    void handleLoginSuccess(JsonObject payloadData);
    void handleLoginFailure(JsonObject payloadData);
    void handleRegisterSuccess(JsonObject payloadData);
    void handleRegisterFailure(JsonObject payloadData);
    
    
    void handleGameStart(JsonObject payloadData);
    
    
    void handleMove(JsonObject payloadData);
    void handleGameOver(JsonObject payloadData);
    void handleResign(JsonObject payloadData);
    void handleDrawOffer(JsonObject payloadData);
    void handleDrawResponse(JsonObject payloadData);
    
    
    void handleChat(JsonObject payloadData);
    
    
    void handleLeaderboardResponse(JsonObject payloadData);
    
    
    void handleError(JsonObject payloadData);
    
    
    void handleDisconnected();
}
