package com.chess.server.matchmaking;

import com.chess.server.network.ClientHandler;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

public class MatchmakingQueue {
    private ConcurrentLinkedQueue<QueueEntry> waitingPlayers;

    public MatchmakingQueue() {
        this.waitingPlayers = new ConcurrentLinkedQueue<>();
    }

    
    public void addPlayer(ClientHandler playerHandler, Map<String, Object> playerData) {
        QueueEntry newEntry = new QueueEntry(playerHandler, playerData);
        waitingPlayers.add(newEntry);
        System.out.println("Player " + playerData.get("username") + " joined queue. Queue size: " + waitingPlayers.size());
    }

    
    public void removePlayer(ClientHandler playerHandler) {
        waitingPlayers.removeIf(entry -> entry.getPlayerHandler() == playerHandler);
    }

    
    public QueueEntry[] findMatch() {
        if (waitingPlayers.size() >= 2) {
            QueueEntry firstPlayer = waitingPlayers.poll();
            QueueEntry secondPlayer = waitingPlayers.poll();
            
            if (firstPlayer != null && secondPlayer != null) {
                return new QueueEntry[]{firstPlayer, secondPlayer};
            }
        }
        return null;
    }

    
    public QueueEntry[] findEloMatch() {
        if (waitingPlayers.size() < 2) {
            return null;
        }

        QueueEntry[] playersArray = waitingPlayers.toArray(new QueueEntry[0]);
        
        for (int firstIndex = 0; firstIndex < playersArray.length; firstIndex = firstIndex + 1) {
            QueueEntry firstPlayer = playersArray[firstIndex];
            int firstPlayerElo = (int) firstPlayer.getPlayerData().get("eloRating");
            String firstPlayerFormat = (String) firstPlayer.getPlayerData().get("gameFormat");
            if (firstPlayerFormat == null) {
                firstPlayerFormat = "Blitz"; 
            }

            for (int secondIndex = firstIndex + 1; secondIndex < playersArray.length; secondIndex = secondIndex + 1) {
                QueueEntry secondPlayer = playersArray[secondIndex];
                int secondPlayerElo = (int) secondPlayer.getPlayerData().get("eloRating");
                String secondPlayerFormat = (String) secondPlayer.getPlayerData().get("gameFormat");
                if (secondPlayerFormat == null) {
                    secondPlayerFormat = "Blitz"; 
                }

                
                if (!firstPlayerFormat.equals(secondPlayerFormat)) {
                    continue; 
                }

                int eloDifference = Math.abs(firstPlayerElo - secondPlayerElo);
                if (eloDifference <= 200) {
                    
                    waitingPlayers.remove(firstPlayer);
                    waitingPlayers.remove(secondPlayer);
                    return new QueueEntry[]{firstPlayer, secondPlayer};
                }
            }
        }

        
        if (playersArray.length >= 2 && playersArray[0] != null && playersArray[1] != null) {
            String firstPlayerFormat = (String) playersArray[0].getPlayerData().get("gameFormat");
            String secondPlayerFormat = (String) playersArray[1].getPlayerData().get("gameFormat");
            if (firstPlayerFormat == null) {
                firstPlayerFormat = "Blitz";
            }
            if (secondPlayerFormat == null) {
                secondPlayerFormat = "Blitz";
            }
            
            
            if (firstPlayerFormat.equals(secondPlayerFormat)) {
                long currentTime = System.currentTimeMillis();
                long firstPlayerWaitTime = currentTime - playersArray[0].getJoinTimestamp();
                
                if (firstPlayerWaitTime > 30000) {
                    QueueEntry firstPlayer = playersArray[0];
                    QueueEntry secondPlayer = playersArray[1];
                    waitingPlayers.remove(firstPlayer);
                    waitingPlayers.remove(secondPlayer);
                    return new QueueEntry[]{firstPlayer, secondPlayer};
                }
            }
        }

        return null;
    }

    public int getQueueSize() {
        return waitingPlayers.size();
    }

    
    public static class QueueEntry {
        private ClientHandler playerHandler;
        private Map<String, Object> playerData;
        private long joinTimestamp;

        public QueueEntry(ClientHandler playerHandler, Map<String, Object> playerData) {
            this.playerHandler = playerHandler;
            this.playerData = playerData;
            this.joinTimestamp = System.currentTimeMillis();
        }

        public ClientHandler getPlayerHandler() {
            return playerHandler;
        }

        public Map<String, Object> getPlayerData() {
            return playerData;
        }

        public long getJoinTimestamp() {
            return joinTimestamp;
        }
    }
}
