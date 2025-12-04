package com.chess.engine.ai;

import com.chess.engine.board.ChessBoard;
import com.chess.engine.model.*;

public class Evaluator {
    
    
    private static final int PAWN_VALUE = 100;
    private static final int KNIGHT_VALUE = 320;
    private static final int BISHOP_VALUE = 330;
    private static final int ROOK_VALUE = 500;
    private static final int QUEEN_VALUE = 900;
    private static final int KING_VALUE = 20000;

    
    
    
    private static final int[][] PAWN_POSITION_TABLE = {
        {0,  0,  0,  0,  0,  0,  0,  0},
        {50, 50, 50, 50, 50, 50, 50, 50},
        {10, 10, 20, 30, 30, 20, 10, 10},
        {5,  5, 10, 25, 25, 10,  5,  5},
        {0,  0,  0, 20, 20,  0,  0,  0},
        {5, -5,-10,  0,  0,-10, -5,  5},
        {5, 10, 10,-20,-20, 10, 10,  5},
        {0,  0,  0,  0,  0,  0,  0,  0}
    };

    private static final int[][] KNIGHT_POSITION_TABLE = {
        {-50,-40,-30,-30,-30,-30,-40,-50},
        {-40,-20,  0,  0,  0,  0,-20,-40},
        {-30,  0, 10, 15, 15, 10,  0,-30},
        {-30,  5, 15, 20, 20, 15,  5,-30},
        {-30,  0, 15, 20, 20, 15,  0,-30},
        {-30,  5, 10, 15, 15, 10,  5,-30},
        {-40,-20,  0,  5,  5,  0,-20,-40},
        {-50,-40,-30,-30,-30,-30,-40,-50}
    };

    private static final int[][] BISHOP_POSITION_TABLE = {
        {-20,-10,-10,-10,-10,-10,-10,-20},
        {-10,  0,  0,  0,  0,  0,  0,-10},
        {-10,  0,  5, 10, 10,  5,  0,-10},
        {-10,  5,  5, 10, 10,  5,  5,-10},
        {-10,  0, 10, 10, 10, 10,  0,-10},
        {-10, 10, 10, 10, 10, 10, 10,-10},
        {-10,  5,  0,  0,  0,  0,  5,-10},
        {-20,-10,-10,-10,-10,-10,-10,-20}
    };

    private static final int[][] ROOK_POSITION_TABLE = {
        {0,  0,  0,  0,  0,  0,  0,  0},
        {5, 10, 10, 10, 10, 10, 10,  5},
        {-5,  0,  0,  0,  0,  0,  0, -5},
        {-5,  0,  0,  0,  0,  0,  0, -5},
        {-5,  0,  0,  0,  0,  0,  0, -5},
        {-5,  0,  0,  0,  0,  0,  0, -5},
        {-5,  0,  0,  0,  0,  0,  0, -5},
        {0,  0,  0,  5,  5,  0,  0,  0}
    };

    private static final int[][] QUEEN_POSITION_TABLE = {
        {-20,-10,-10, -5, -5,-10,-10,-20},
        {-10,  0,  0,  0,  0,  0,  0,-10},
        {-10,  0,  5,  5,  5,  5,  0,-10},
        {-5,  0,  5,  5,  5,  5,  0, -5},
        {0,  0,  5,  5,  5,  5,  0, -5},
        {-10,  5,  5,  5,  5,  5,  0,-10},
        {-10,  0,  5,  0,  0,  0,  0,-10},
        {-20,-10,-10, -5, -5,-10,-10,-20}
    };

    private static final int[][] KING_POSITION_TABLE = {
        {-30,-40,-40,-50,-50,-40,-40,-30},
        {-30,-40,-40,-50,-50,-40,-40,-30},
        {-30,-40,-40,-50,-50,-40,-40,-30},
        {-30,-40,-40,-50,-50,-40,-40,-30},
        {-20,-30,-30,-40,-40,-30,-30,-20},
        {-10,-20,-20,-20,-20,-20,-20,-10},
        {20, 20,  0,  0,  0,  0, 20, 20},
        {20, 30, 10,  0,  0, 10, 30, 20}
    };

    public int evaluatePosition(ChessBoard currentBoard) {
        int totalEvaluation = 0;

        for (int rowIndex = 0; rowIndex < 8; rowIndex = rowIndex + 1) {
            for (int colIndex = 0; colIndex < 8; colIndex = colIndex + 1) {
                Piece pieceAtSquare = currentBoard.getPieceAt(rowIndex, colIndex);
                if (pieceAtSquare != null) {
                    int pieceValue = getPieceValue(pieceAtSquare.getPieceType());
                    int positionalValue = getPositionalValue(pieceAtSquare, rowIndex, colIndex);
                    int combinedValue = pieceValue + positionalValue;

                    if (pieceAtSquare.isWhite()) {
                        totalEvaluation = totalEvaluation + combinedValue;
                    } else {
                        totalEvaluation = totalEvaluation - combinedValue;
                    }
                }
            }
        }

        return totalEvaluation;
    }

    private int getPieceValue(PieceType pieceType) {
        switch (pieceType) {
            case PAWN:
                return PAWN_VALUE;
            case KNIGHT:
                return KNIGHT_VALUE;
            case BISHOP:
                return BISHOP_VALUE;
            case ROOK:
                return ROOK_VALUE;
            case QUEEN:
                return QUEEN_VALUE;
            case KING:
                return KING_VALUE;
            default:
                return 0;
        }
    }

    private int getPositionalValue(Piece piece, int row, int col) {
        PieceType pieceType = piece.getPieceType();
        
        
        int evaluationRow = piece.isWhite() ? row : 7 - row;

        switch (pieceType) {
            case PAWN:
                return PAWN_POSITION_TABLE[evaluationRow][col];
            case KNIGHT:
                return KNIGHT_POSITION_TABLE[evaluationRow][col];
            case BISHOP:
                return BISHOP_POSITION_TABLE[evaluationRow][col];
            case ROOK:
                return ROOK_POSITION_TABLE[evaluationRow][col];
            case QUEEN:
                return QUEEN_POSITION_TABLE[evaluationRow][col];
            case KING:
                return KING_POSITION_TABLE[evaluationRow][col];
            default:
                return 0;
        }
    }
}
