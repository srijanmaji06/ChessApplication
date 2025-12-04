package com.chess.engine.ai;

import com.chess.engine.board.ChessBoard;
import com.chess.engine.model.*;
import com.chess.engine.moves.GameStateAnalyzer;
import com.chess.engine.moves.MoveGenerator;
import java.util.List;
import java.util.Random;

public class ChessEngine {
    private MoveGenerator moveGenerator;
    private Evaluator positionEvaluator;
    private GameStateAnalyzer gameAnalyzer;
    private Random randomSelector;

    public ChessEngine() {
        this.moveGenerator = new MoveGenerator();
        this.positionEvaluator = new Evaluator();
        this.gameAnalyzer = new GameStateAnalyzer();
        this.randomSelector = new Random();
    }

    
    public Move getBestMove(ChessBoard currentBoard, int searchDepth) {
        List<Move> legalMoves = moveGenerator.generateLegalMoves(currentBoard);
        
        if (legalMoves.isEmpty()) {
            return null;
        }

        Move bestMoveFound = null;
        int bestEvaluation = Integer.MIN_VALUE;
        int alphaCutoff = Integer.MIN_VALUE;
        int betaCutoff = Integer.MAX_VALUE;

        PieceColor maximizingColor = currentBoard.getActivePlayerColor();

        
        for (Move moveToEvaluate : legalMoves) {
            ChessBoard simulatedBoard = currentBoard.copy();
            simulatedBoard.makeMove(moveToEvaluate);

            
            int moveEvaluation = minimax(simulatedBoard, searchDepth - 1, alphaCutoff, betaCutoff, false, maximizingColor);

            if (moveEvaluation > bestEvaluation) {
                bestEvaluation = moveEvaluation;
                bestMoveFound = moveToEvaluate;
            }

            alphaCutoff = Math.max(alphaCutoff, bestEvaluation);
        }

        
        if (searchDepth <= 2) {
            List<Move> equallyGoodMoves = new java.util.ArrayList<>();
            for (Move moveToCheck : legalMoves) {
                ChessBoard testBoard = currentBoard.copy();
                testBoard.makeMove(moveToCheck);
                int evalCheck = minimax(testBoard, searchDepth - 1, Integer.MIN_VALUE, Integer.MAX_VALUE, false, maximizingColor);
                if (evalCheck == bestEvaluation) {
                    equallyGoodMoves.add(moveToCheck);
                }
            }
            if (equallyGoodMoves.size() > 1) {
                bestMoveFound = equallyGoodMoves.get(randomSelector.nextInt(equallyGoodMoves.size()));
            }
        }

        return bestMoveFound;
    }

    
    private int minimax(ChessBoard boardState, int remainingDepth, int alpha, int beta, boolean isMaximizing, PieceColor maximizingColor) {
        
        if (remainingDepth == 0 || gameAnalyzer.isGameOver(boardState)) {
            return evaluateFromPerspective(boardState, maximizingColor);
        }

        List<Move> availableMoves = moveGenerator.generateLegalMoves(boardState);

        if (isMaximizing) {
            int maximumEvaluation = Integer.MIN_VALUE;
            
            for (Move moveOption : availableMoves) {
                ChessBoard nextBoardState = boardState.copy();
                nextBoardState.makeMove(moveOption);
                
                int evaluation = minimax(nextBoardState, remainingDepth - 1, alpha, beta, false, maximizingColor);
                maximumEvaluation = Math.max(maximumEvaluation, evaluation);
                alpha = Math.max(alpha, evaluation);
                
                
                if (beta <= alpha) {
                    break;
                }
            }
            
            return maximumEvaluation;
        } else {
            int minimumEvaluation = Integer.MAX_VALUE;
            
            for (Move moveOption : availableMoves) {
                ChessBoard nextBoardState = boardState.copy();
                nextBoardState.makeMove(moveOption);
                
                int evaluation = minimax(nextBoardState, remainingDepth - 1, alpha, beta, true, maximizingColor);
                minimumEvaluation = Math.min(minimumEvaluation, evaluation);
                beta = Math.min(beta, evaluation);
                
                
                if (beta <= alpha) {
                    break;
                }
            }
            
            return minimumEvaluation;
        }
    }

    
    private int evaluateFromPerspective(ChessBoard boardState, PieceColor perspectiveColor) {
        int rawEvaluation = positionEvaluator.evaluatePosition(boardState);
        
        
        if (perspectiveColor == PieceColor.BLACK) {
            return -rawEvaluation;
        }
        
        return rawEvaluation;
    }

    
    public static int getDepthForDifficulty(String difficultyLevel) {
        switch (difficultyLevel.toLowerCase()) {
            case "easy":
            case "beginner":
                return 2;
            case "medium":
            case "intermediate":
                return 4;
            case "hard":
            case "grandmaster":
                return 6;
            default:
                try {
                    return Integer.parseInt(difficultyLevel);
                } catch (Exception e) {
                    e.printStackTrace();
                    return 3;
                }
        }
    }
}
