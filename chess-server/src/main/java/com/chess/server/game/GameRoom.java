package com.chess.server.game;

import com.chess.server.network.ClientHandler;
import java.util.Map;

public class GameRoom {
    private String roomId;
    private ClientHandler whitePlayerHandler;
    private ClientHandler blackPlayerHandler;
    private Map<String, Object> whitePlayerData;
    private Map<String, Object> blackPlayerData;
    
    private long whiteTimeRemaining;
    private long blackTimeRemaining;
    private long lastMoveTimestamp;
    private boolean isWhiteTurn;
    
    private int moveCount;

    public GameRoom(String roomId, ClientHandler whiteHandler, ClientHandler blackHandler,
                    Map<String, Object> whiteData, Map<String, Object> blackData) {
        this.roomId = roomId;
        this.whitePlayerHandler = whiteHandler;
        this.blackPlayerHandler = blackHandler;
        this.whitePlayerData = whiteData;
        this.blackPlayerData = blackData;
        
        this.whiteTimeRemaining = 600000;
        this.blackTimeRemaining = 600000;
        this.lastMoveTimestamp = System.currentTimeMillis();
        this.isWhiteTurn = true;
        this.moveCount = 0;
    }

    public String getRoomId() {
        return roomId;
    }

    public ClientHandler getWhitePlayerHandler() {
        return whitePlayerHandler;
    }

    public ClientHandler getBlackPlayerHandler() {
        return blackPlayerHandler;
    }

    public Map<String, Object> getWhitePlayerData() {
        return whitePlayerData;
    }

    public Map<String, Object> getBlackPlayerData() {
        return blackPlayerData;
    }

    public long getWhiteTimeRemaining() {
        return whiteTimeRemaining;
    }

    public long getBlackTimeRemaining() {
        return blackTimeRemaining;
    }

    public boolean isWhiteTurn() {
        return isWhiteTurn;
    }

    public int getMoveCount() {
        return moveCount;
    }

    
    public void updateTimeAfterMove() {
        long currentTimestamp = System.currentTimeMillis();
        long elapsedTime = currentTimestamp - lastMoveTimestamp;

        if (isWhiteTurn) {
            whiteTimeRemaining = whiteTimeRemaining - elapsedTime;
        } else {
            blackTimeRemaining = blackTimeRemaining - elapsedTime;
        }

        lastMoveTimestamp = currentTimestamp;
        isWhiteTurn = !isWhiteTurn;
        moveCount = moveCount + 1;
    }

    
    public boolean isTimeExpired() {
        long currentTimestamp = System.currentTimeMillis();
        long elapsedTime = currentTimestamp - lastMoveTimestamp;

        if (isWhiteTurn) {
            return (whiteTimeRemaining - elapsedTime) <= 0;
        } else {
            return (blackTimeRemaining - elapsedTime) <= 0;
        }
    }

    
    public ClientHandler getOpponentHandler(ClientHandler playerHandler) {
        if (playerHandler == whitePlayerHandler) {
            return blackPlayerHandler;
        } else if (playerHandler == blackPlayerHandler) {
            return whitePlayerHandler;
        }
        return null;
    }

    
    public boolean containsPlayer(ClientHandler playerHandler) {
        return playerHandler == whitePlayerHandler || playerHandler == blackPlayerHandler;
    }

    
    public String getPlayerColor(ClientHandler playerHandler) {
        if (playerHandler == whitePlayerHandler) {
            return "WHITE";
        } else if (playerHandler == blackPlayerHandler) {
            return "BLACK";
        }
        return null;
    }
}
