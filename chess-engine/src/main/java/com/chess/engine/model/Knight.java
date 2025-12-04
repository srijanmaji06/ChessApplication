package com.chess.engine.model;

import com.chess.engine.board.ChessBoard;
import java.util.ArrayList;
import java.util.List;

public class Knight extends Piece {
    
    private static final int[][] KNIGHT_OFFSETS = {
        {-2, -1}, {-2, 1}, {-1, -2}, {-1, 2},
        {1, -2}, {1, 2}, {2, -1}, {2, 1}
    };

    public Knight(PieceColor pieceColor) {
        super(pieceColor);
    }

    @Override
    public PieceType getPieceType() {
        return PieceType.KNIGHT;
    }

    @Override
    public List<Move> generateMoves(ChessBoard board, int row, int col) {
        List<Move> knightMoves = new ArrayList<>();

        for (int[] offset : KNIGHT_OFFSETS) {
            int newRow = row + offset[0];
            int newCol = col + offset[1];

            if (canMoveTo(board, newRow, newCol)) {
                knightMoves.add(new Move(row, col, newRow, newCol));
            }
        }

        return knightMoves;
    }

    @Override
    public boolean canAttackSquare(ChessBoard board, int fromRow, int fromCol, int targetRow, int targetCol) {
        int rowDiff = Math.abs(targetRow - fromRow);
        int colDiff = Math.abs(targetCol - fromCol);
        
        
        return (rowDiff == 2 && colDiff == 1) || (rowDiff == 1 && colDiff == 2);
    }
}
