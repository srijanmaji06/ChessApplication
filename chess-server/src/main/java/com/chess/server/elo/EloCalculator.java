package com.chess.server.elo;

public class EloCalculator {
    
    
    public static int[] calculateNewRatings(int whiteElo, int blackElo, String gameResult) {
        
        int whiteKFactor = getKFactor(whiteElo);
        int blackKFactor = getKFactor(blackElo);

        
        double whiteExpectedScore = getExpectedScore(whiteElo, blackElo);
        double blackExpectedScore = getExpectedScore(blackElo, whiteElo);

        
        double whiteActualScore;
        double blackActualScore;

        if (gameResult.equals("WHITE_WIN")) {
            whiteActualScore = 1.0;
            blackActualScore = 0.0;
        } else if (gameResult.equals("BLACK_WIN")) {
            whiteActualScore = 0.0;
            blackActualScore = 1.0;
        } else {
            
            whiteActualScore = 0.5;
            blackActualScore = 0.5;
        }

        
        
        int newWhiteElo = whiteElo + (int) Math.round(whiteKFactor * (whiteActualScore - whiteExpectedScore));
        int newBlackElo = blackElo + (int) Math.round(blackKFactor * (blackActualScore - blackExpectedScore));

        return new int[]{newWhiteElo, newBlackElo};
    }

    
    private static int getKFactor(int currentRating) {
        if (currentRating < 2100) {
            return 32;
        } else if (currentRating < 2400) {
            return 24;
        } else {
            return 16;
        }
    }

    
    private static double getExpectedScore(int playerRating, int opponentRating) {
        double ratingDifference = opponentRating - playerRating;
        return 1.0 / (1.0 + Math.pow(10.0, ratingDifference / 400.0));
    }
}
