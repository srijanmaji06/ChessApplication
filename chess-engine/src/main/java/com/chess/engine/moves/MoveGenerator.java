package com.chess.engine.moves;

import com.chess.engine.board.ChessBoard;
import com.chess.engine.model.*;
import java.util.ArrayList;
import java.util.List;

public class MoveGenerator {

    
    public List<Move> generateLegalMoves(ChessBoard currentBoard) {
        List<Move> pseudoLegalMoves = generatePseudoLegalMoves(currentBoard);
        List<Move> legalMovesList = new ArrayList<>();

        
        for (Move moveToCheck : pseudoLegalMoves) {
            ChessBoard simulatedBoard = currentBoard.copy();
            simulatedBoard.makeMove(moveToCheck);
            
            
            PieceColor originalActiveColor = currentBoard.getActivePlayerColor();
            int[] kingPosition = simulatedBoard.findKingPosition(originalActiveColor);
            
            if (kingPosition != null && !isSquareUnderAttack(simulatedBoard, kingPosition[0], kingPosition[1], originalActiveColor.opposite())) {
                legalMovesList.add(moveToCheck);
            }
        }

        return legalMovesList;
    }

    
    private List<Move> generatePseudoLegalMoves(ChessBoard currentBoard) {
        List<Move> movesForAllPieces = new ArrayList<>();
        PieceColor activeColor = currentBoard.getActivePlayerColor();

        for (int rowIndex = 0; rowIndex < 8; rowIndex = rowIndex + 1) {
            for (int colIndex = 0; colIndex < 8; colIndex = colIndex + 1) {
                Piece pieceAtSquare = currentBoard.getPieceAt(rowIndex, colIndex);
                if (pieceAtSquare != null && pieceAtSquare.getPieceColor() == activeColor) {
                    List<Move> pieceMoves = generatePieceMoves(currentBoard, rowIndex, colIndex);
                    movesForAllPieces.addAll(pieceMoves);
                }
            }
        }

        return movesForAllPieces;
    }

    
    private List<Move> generatePieceMoves(ChessBoard currentBoard, int row, int col) {
        Piece pieceToMove = currentBoard.getPieceAt(row, col);
        if (pieceToMove == null) {
            return new ArrayList<>();
        }

        
        return pieceToMove.generateMoves(currentBoard, row, col);
    }


    
    public boolean isSquareUnderAttack(ChessBoard currentBoard, int row, int col, PieceColor attackingColor) {
        
        for (int checkRow = 0; checkRow < 8; checkRow = checkRow + 1) {
            for (int checkCol = 0; checkCol < 8; checkCol = checkCol + 1) {
                Piece pieceAtSquare = currentBoard.getPieceAt(checkRow, checkCol);
                
                if (pieceAtSquare != null && pieceAtSquare.getPieceColor() == attackingColor) {
                    
                    if (pieceAtSquare.canAttackSquare(currentBoard, checkRow, checkCol, row, col)) {
                        return true;
                    }
                }
            }
        }
        
        return false;
    }

    private boolean isValidSquare(int row, int col) {
        return row >= 0 && row < 8 && col >= 0 && col < 8;
    }
}
