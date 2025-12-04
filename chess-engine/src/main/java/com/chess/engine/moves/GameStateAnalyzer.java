package com.chess.engine.moves;

import com.chess.engine.board.ChessBoard;
import com.chess.engine.model.PieceColor;
import java.util.List;
import com.chess.engine.model.Move;

public class GameStateAnalyzer {
    private MoveGenerator moveGenerator;

    public GameStateAnalyzer() {
        this.moveGenerator = new MoveGenerator();
    }

    
    public boolean isInCheck(ChessBoard currentBoard, PieceColor playerColor) {
        int[] kingPosition = currentBoard.findKingPosition(playerColor);
        if (kingPosition == null) {
            return false;
        }
        
        return moveGenerator.isSquareUnderAttack(currentBoard, kingPosition[0], kingPosition[1], playerColor.opposite());
    }

    
    public boolean isCheckmate(ChessBoard currentBoard) {
        PieceColor currentPlayerColor = currentBoard.getActivePlayerColor();
        
        
        if (!isInCheck(currentBoard, currentPlayerColor)) {
            return false;
        }
        
        
        List<Move> legalMoves = moveGenerator.generateLegalMoves(currentBoard);
        return legalMoves.isEmpty();
    }

    
    public boolean isStalemate(ChessBoard currentBoard) {
        PieceColor currentPlayerColor = currentBoard.getActivePlayerColor();
        
        
        if (isInCheck(currentBoard, currentPlayerColor)) {
            return false;
        }
        
        
        List<Move> legalMoves = moveGenerator.generateLegalMoves(currentBoard);
        return legalMoves.isEmpty();
    }

    
    public boolean isFiftyMoveRule(ChessBoard currentBoard) {
        return currentBoard.getHalfMoveClock() >= 100;
    }

    
    public boolean isInsufficientMaterial(ChessBoard currentBoard) {
        int whitePieceCount = 0;
        int blackPieceCount = 0;
        boolean hasWhitePawn = false;
        boolean hasBlackPawn = false;
        boolean hasWhiteRook = false;
        boolean hasBlackRook = false;
        boolean hasWhiteQueen = false;
        boolean hasBlackQueen = false;

        for (int rowIndex = 0; rowIndex < 8; rowIndex = rowIndex + 1) {
            for (int colIndex = 0; colIndex < 8; colIndex = colIndex + 1) {
                var pieceAtSquare = currentBoard.getPieceAt(rowIndex, colIndex);
                if (pieceAtSquare != null) {
                    if (pieceAtSquare.isWhite()) {
                        whitePieceCount = whitePieceCount + 1;
                        switch (pieceAtSquare.getPieceType()) {
                            case PAWN:
                                hasWhitePawn = true;
                                break;
                            case ROOK:
                                hasWhiteRook = true;
                                break;
                            case QUEEN:
                                hasWhiteQueen = true;
                                break;
                        }
                    } else {
                        blackPieceCount = blackPieceCount + 1;
                        switch (pieceAtSquare.getPieceType()) {
                            case PAWN:
                                hasBlackPawn = true;
                                break;
                            case ROOK:
                                hasBlackRook = true;
                                break;
                            case QUEEN:
                                hasBlackQueen = true;
                                break;
                        }
                    }
                }
            }
        }

        
        if (whitePieceCount == 1 && blackPieceCount == 1) {
            return true;
        }

        
        if (whitePieceCount == 2 && blackPieceCount == 1 && !hasWhitePawn && !hasWhiteRook && !hasWhiteQueen) {
            return true;
        }
        if (blackPieceCount == 2 && whitePieceCount == 1 && !hasBlackPawn && !hasBlackRook && !hasBlackQueen) {
            return true;
        }

        return false;
    }

    
    public boolean isGameOver(ChessBoard currentBoard) {
        return isCheckmate(currentBoard) || isStalemate(currentBoard) || 
               isFiftyMoveRule(currentBoard) || isInsufficientMaterial(currentBoard);
    }

    
    public String getGameResult(ChessBoard currentBoard) {
        if (isCheckmate(currentBoard)) {
            PieceColor winner = currentBoard.getActivePlayerColor().opposite();
            return winner == PieceColor.WHITE ? "1-0" : "0-1";
        } else if (isStalemate(currentBoard) || isFiftyMoveRule(currentBoard) || isInsufficientMaterial(currentBoard)) {
            return "1/2-1/2";
        }
        return "*";
    }
}
