package com.chess.engine.model;

import com.chess.engine.board.ChessBoard;
import java.util.ArrayList;
import java.util.List;

public class Rook extends Piece {
    
    private static final int[][] STRAIGHT_DIRECTIONS = {
        {-1, 0}, {1, 0}, {0, -1}, {0, 1}
    };

    public Rook(PieceColor pieceColor) {
        super(pieceColor);
    }

    @Override
    public PieceType getPieceType() {
        return PieceType.ROOK;
    }

    @Override
    public List<Move> generateMoves(ChessBoard board, int row, int col) {
        List<Move> rookMoves = new ArrayList<>();

        for (int[] direction : STRAIGHT_DIRECTIONS) {
            int currentRow = row + direction[0];
            int currentCol = col + direction[1];

            while (isValidSquare(currentRow, currentCol)) {
                Piece targetPiece = board.getPieceAt(currentRow, currentCol);
                
                if (targetPiece == null) {
                    rookMoves.add(new Move(row, col, currentRow, currentCol));
                } else {
                    if (targetPiece.getPieceColor() != pieceColor) {
                        rookMoves.add(new Move(row, col, currentRow, currentCol));
                    }
                    break;
                }

                currentRow = currentRow + direction[0];
                currentCol = currentCol + direction[1];
            }
        }

        return rookMoves;
    }

    @Override
    public boolean canAttackSquare(ChessBoard board, int fromRow, int fromCol, int targetRow, int targetCol) {
        
        if (fromRow != targetRow && fromCol != targetCol) {
            return false;
        }

        
        if (fromRow == targetRow) {
            
            int colDirection = (targetCol - fromCol) > 0 ? 1 : -1;
            int currentCol = fromCol + colDirection;
            
            while (currentCol != targetCol) {
                if (board.getPieceAt(fromRow, currentCol) != null) {
                    return false;
                }
                currentCol = currentCol + colDirection;
            }
        } else {
            
            int rowDirection = (targetRow - fromRow) > 0 ? 1 : -1;
            int currentRow = fromRow + rowDirection;
            
            while (currentRow != targetRow) {
                if (board.getPieceAt(currentRow, fromCol) != null) {
                    return false;
                }
                currentRow = currentRow + rowDirection;
            }
        }
        
        return true;
    }
}
