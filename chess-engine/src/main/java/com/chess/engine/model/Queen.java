package com.chess.engine.model;

import com.chess.engine.board.ChessBoard;
import java.util.ArrayList;
import java.util.List;

public class Queen extends Piece {
    
    private static final int[][] ALL_DIRECTIONS = {
        {-1, -1}, {-1, 0}, {-1, 1},
        {0, -1},           {0, 1},
        {1, -1},  {1, 0},  {1, 1}
    };

    public Queen(PieceColor pieceColor) {
        super(pieceColor);
    }

    @Override
    public PieceType getPieceType() {
        return PieceType.QUEEN;
    }

    @Override
    public List<Move> generateMoves(ChessBoard board, int row, int col) {
        List<Move> queenMoves = new ArrayList<>();

        for (int[] direction : ALL_DIRECTIONS) {
            int currentRow = row + direction[0];
            int currentCol = col + direction[1];

            while (isValidSquare(currentRow, currentCol)) {
                Piece targetPiece = board.getPieceAt(currentRow, currentCol);
                
                if (targetPiece == null) {
                    queenMoves.add(new Move(row, col, currentRow, currentCol));
                } else {
                    if (targetPiece.getPieceColor() != pieceColor) {
                        queenMoves.add(new Move(row, col, currentRow, currentCol));
                    }
                    break;
                }

                currentRow = currentRow + direction[0];
                currentCol = currentCol + direction[1];
            }
        }

        return queenMoves;
    }

    @Override
    public boolean canAttackSquare(ChessBoard board, int fromRow, int fromCol, int targetRow, int targetCol) {
        int rowDiff = Math.abs(targetRow - fromRow);
        int colDiff = Math.abs(targetCol - fromCol);
        
        
        boolean isStraight = (fromRow == targetRow || fromCol == targetCol);
        boolean isDiagonal = (rowDiff == colDiff && rowDiff > 0);
        
        if (!isStraight && !isDiagonal) {
            return false;
        }

        
        int rowDirection = 0;
        int colDirection = 0;
        
        if (targetRow != fromRow) {
            rowDirection = (targetRow - fromRow) > 0 ? 1 : -1;
        }
        if (targetCol != fromCol) {
            colDirection = (targetCol - fromCol) > 0 ? 1 : -1;
        }
        
        int currentRow = fromRow + rowDirection;
        int currentCol = fromCol + colDirection;
        
        while (currentRow != targetRow || currentCol != targetCol) {
            if (board.getPieceAt(currentRow, currentCol) != null) {
                return false;
            }
            currentRow = currentRow + rowDirection;
            currentCol = currentCol + colDirection;
        }
        
        return true;
    }
}
