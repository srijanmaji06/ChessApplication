package com.chess.engine.model;

import com.chess.engine.board.ChessBoard;
import java.util.ArrayList;
import java.util.List;

public class King extends Piece {
    
    private static final int[][] KING_OFFSETS = {
        {-1, -1}, {-1, 0}, {-1, 1},
        {0, -1},           {0, 1},
        {1, -1},  {1, 0},  {1, 1}
    };

    public King(PieceColor pieceColor) {
        super(pieceColor);
    }

    @Override
    public PieceType getPieceType() {
        return PieceType.KING;
    }

    @Override
    public List<Move> generateMoves(ChessBoard board, int row, int col) {
        List<Move> kingMoves = new ArrayList<>();

        
        for (int[] offset : KING_OFFSETS) {
            int newRow = row + offset[0];
            int newCol = col + offset[1];

            if (canMoveTo(board, newRow, newCol)) {
                kingMoves.add(new Move(row, col, newRow, newCol));
            }
        }

        
        addCastlingMoves(board, row, col, kingMoves);

        return kingMoves;
    }

    @Override
    public boolean canAttackSquare(ChessBoard board, int fromRow, int fromCol, int targetRow, int targetCol) {
        int rowDiff = Math.abs(targetRow - fromRow);
        int colDiff = Math.abs(targetCol - fromCol);
        
        
        return rowDiff <= 1 && colDiff <= 1 && (rowDiff > 0 || colDiff > 0);
    }

    private void addCastlingMoves(ChessBoard board, int row, int col, List<Move> kingMoves) {
        
        if (pieceColor == PieceColor.WHITE && row == 7 && col == 4) {
            
            if (board.canWhiteCastleKingSide()) {
                if (isCastlingPathClear(board, row, col, 7, true)) {
                    Move castleMove = new Move(row, col, row, 6);
                    castleMove.setCastlingMove(true);
                    kingMoves.add(castleMove);
                }
            }
            
            
            if (board.canWhiteCastleQueenSide()) {
                if (isCastlingPathClear(board, row, col, 0, false)) {
                    Move castleMove = new Move(row, col, row, 2);
                    castleMove.setCastlingMove(true);
                    kingMoves.add(castleMove);
                }
            }
        } else if (pieceColor == PieceColor.BLACK && row == 0 && col == 4) {
            
            if (board.canBlackCastleKingSide()) {
                if (isCastlingPathClear(board, row, col, 7, true)) {
                    Move castleMove = new Move(row, col, row, 6);
                    castleMove.setCastlingMove(true);
                    kingMoves.add(castleMove);
                }
            }
            
            
            if (board.canBlackCastleQueenSide()) {
                if (isCastlingPathClear(board, row, col, 0, false)) {
                    Move castleMove = new Move(row, col, row, 2);
                    castleMove.setCastlingMove(true);
                    kingMoves.add(castleMove);
                }
            }
        }
    }

    private boolean isCastlingPathClear(ChessBoard board, int row, int kingCol, int rookCol, boolean isKingSide) {
        
        int start = Math.min(kingCol, rookCol) + 1;
        int end = Math.max(kingCol, rookCol);
        
        for (int col = start; col < end; col = col + 1) {
            if (board.getPieceAt(row, col) != null) {
                return false;
            }
        }
        
        
        Piece rookPiece = board.getPieceAt(row, rookCol);
        if (rookPiece == null || rookPiece.getPieceType() != PieceType.ROOK || 
            rookPiece.getPieceColor() != pieceColor) {
            return false;
        }
        
        return true;
    }
}
