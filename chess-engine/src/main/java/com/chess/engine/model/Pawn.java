package com.chess.engine.model;

import com.chess.engine.board.ChessBoard;
import java.util.ArrayList;
import java.util.List;

public class Pawn extends Piece {
    
    public Pawn(PieceColor pieceColor) {
        super(pieceColor);
    }

    @Override
    public PieceType getPieceType() {
        return PieceType.PAWN;
    }

    @Override
    public List<Move> generateMoves(ChessBoard board, int row, int col) {
        List<Move> pawnMoves = new ArrayList<>();
        int direction = pieceColor == PieceColor.WHITE ? -1 : 1;
        int startingRow = pieceColor == PieceColor.WHITE ? 6 : 1;
        int promotionRow = pieceColor == PieceColor.WHITE ? 0 : 7;

        
        int newRow = row + direction;
        if (isValidSquare(newRow, col) && board.getPieceAt(newRow, col) == null) {
            if (newRow == promotionRow) {
                
                pawnMoves.add(createPromotionMove(row, col, newRow, col, PieceType.QUEEN));
                pawnMoves.add(createPromotionMove(row, col, newRow, col, PieceType.ROOK));
                pawnMoves.add(createPromotionMove(row, col, newRow, col, PieceType.BISHOP));
                pawnMoves.add(createPromotionMove(row, col, newRow, col, PieceType.KNIGHT));
            } else {
                pawnMoves.add(new Move(row, col, newRow, col));
            }

            
            if (row == startingRow) {
                int doubleRow = row + (direction * 2);
                if (board.getPieceAt(doubleRow, col) == null) {
                    pawnMoves.add(new Move(row, col, doubleRow, col));
                }
            }
        }

        
        int[] captureColumns = {col - 1, col + 1};
        for (int captureCol : captureColumns) {
            if (isValidSquare(newRow, captureCol)) {
                Piece targetPiece = board.getPieceAt(newRow, captureCol);
                if (targetPiece != null && targetPiece.getPieceColor() != pieceColor) {
                    if (newRow == promotionRow) {
                        
                        pawnMoves.add(createPromotionMove(row, col, newRow, captureCol, PieceType.QUEEN));
                        pawnMoves.add(createPromotionMove(row, col, newRow, captureCol, PieceType.ROOK));
                        pawnMoves.add(createPromotionMove(row, col, newRow, captureCol, PieceType.BISHOP));
                        pawnMoves.add(createPromotionMove(row, col, newRow, captureCol, PieceType.KNIGHT));
                    } else {
                        pawnMoves.add(new Move(row, col, newRow, captureCol));
                    }
                }
            }
        }

        
        int enPassantRow = board.getEnPassantRow();
        int enPassantCol = board.getEnPassantCol();
        if (enPassantRow != -1 && enPassantCol != -1) {
            if (newRow == enPassantRow && Math.abs(col - enPassantCol) == 1) {
                Move enPassantMove = new Move(row, col, newRow, enPassantCol);
                enPassantMove.setEnPassantMove(true);
                pawnMoves.add(enPassantMove);
            }
        }

        return pawnMoves;
    }

    @Override
    public boolean canAttackSquare(ChessBoard board, int fromRow, int fromCol, int targetRow, int targetCol) {
        int direction = pieceColor == PieceColor.WHITE ? -1 : 1;
        int expectedRow = fromRow + direction;
        
        
        return targetRow == expectedRow && Math.abs(targetCol - fromCol) == 1;
    }

    private Move createPromotionMove(int startRow, int startCol, int endRow, int endCol, PieceType promotionType) {
        Move promotionMove = new Move(startRow, startCol, endRow, endCol, promotionType);
        return promotionMove;
    }
}
