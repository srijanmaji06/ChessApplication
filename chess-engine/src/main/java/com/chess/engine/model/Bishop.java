package com.chess.engine.model;

import com.chess.engine.board.ChessBoard;
import java.util.ArrayList;
import java.util.List;

public class Bishop extends Piece {
    
    private static final int[][] DIAGONAL_DIRECTIONS = {
        {-1, -1}, {-1, 1}, {1, -1}, {1, 1}
    };

    public Bishop(PieceColor pieceColor) {
        super(pieceColor);
    }

    @Override
    public PieceType getPieceType() {
        return PieceType.BISHOP;
    }

    @Override
    public List<Move> generateMoves(ChessBoard board, int row, int col) {
        List<Move> bishopMoves = new ArrayList<>();

        for (int[] direction : DIAGONAL_DIRECTIONS) {
            int currentRow = row + direction[0];
            int currentCol = col + direction[1];

            while (isValidSquare(currentRow, currentCol)) {
                Piece targetPiece = board.getPieceAt(currentRow, currentCol);
                
                if (targetPiece == null) {
                    bishopMoves.add(new Move(row, col, currentRow, currentCol));
                } else {
                    if (targetPiece.getPieceColor() != pieceColor) {
                        bishopMoves.add(new Move(row, col, currentRow, currentCol));
                    }
                    break;
                }

                currentRow = currentRow + direction[0];
                currentCol = currentCol + direction[1];
            }
        }

        return bishopMoves;
    }

    @Override
    public boolean canAttackSquare(ChessBoard board, int fromRow, int fromCol, int targetRow, int targetCol) {
        int rowDiff = Math.abs(targetRow - fromRow);
        int colDiff = Math.abs(targetCol - fromCol);
        
        
        if (rowDiff != colDiff || rowDiff == 0) {
            return false;
        }

        
        int rowDirection = (targetRow - fromRow) > 0 ? 1 : -1;
        int colDirection = (targetCol - fromCol) > 0 ? 1 : -1;
        
        int currentRow = fromRow + rowDirection;
        int currentCol = fromCol + colDirection;
        
        while (currentRow != targetRow) {
            if (board.getPieceAt(currentRow, currentCol) != null) {
                return false;
            }
            currentRow = currentRow + rowDirection;
            currentCol = currentCol + colDirection;
        }
        
        return true;
    }
}
