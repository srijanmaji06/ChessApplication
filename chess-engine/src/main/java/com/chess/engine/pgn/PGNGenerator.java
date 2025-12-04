package com.chess.engine.pgn;

import com.chess.engine.board.ChessBoard;
import com.chess.engine.model.*;
import com.chess.engine.moves.GameStateAnalyzer;
import com.chess.engine.moves.MoveGenerator;
import java.util.List;

public class PGNGenerator {
    
    
    public String generatePGN(ChessBoard initialBoard, List<Move> moveHistory, String whitePlayerName, String blackPlayerName, String result) {
        StringBuilder pgnBuilder = new StringBuilder();

        
        pgnBuilder.append("[Event \"Chess Game\"]\n");
        pgnBuilder.append("[Site \"Chess Application\"]\n");
        pgnBuilder.append("[White \"").append(whitePlayerName).append("\"]\n");
        pgnBuilder.append("[Black \"").append(blackPlayerName).append("\"]\n");
        pgnBuilder.append("[Result \"").append(result).append("\"]\n");
        pgnBuilder.append("\n");

        
        ChessBoard reconstructedBoard = new ChessBoard();
        MoveGenerator moveGenerator = new MoveGenerator();
        GameStateAnalyzer gameAnalyzer = new GameStateAnalyzer();

        for (int moveIndex = 0; moveIndex < moveHistory.size(); moveIndex = moveIndex + 1) {
            Move currentMove = moveHistory.get(moveIndex);
            
            
            if (moveIndex % 2 == 0) {
                int moveNumber = (moveIndex / 2) + 1;
                pgnBuilder.append(moveNumber).append(". ");
            }

            
            String algebraicMove = convertToStandardAlgebraic(reconstructedBoard, currentMove, moveGenerator, gameAnalyzer);
            pgnBuilder.append(algebraicMove);
            pgnBuilder.append(" ");

            
            reconstructedBoard.makeMove(currentMove);

            
            if ((moveIndex + 1) % 8 == 0) {
                pgnBuilder.append("\n");
            }
        }

        pgnBuilder.append(result);

        return pgnBuilder.toString();
    }

    
    private String convertToStandardAlgebraic(ChessBoard boardState, Move moveToConvert, MoveGenerator moveGen, GameStateAnalyzer analyzer) {
        int startRow = moveToConvert.getStartRow();
        int startCol = moveToConvert.getStartCol();
        int endRow = moveToConvert.getEndRow();
        int endCol = moveToConvert.getEndCol();

        Piece movingPiece = boardState.getPieceAt(startRow, startCol);
        if (movingPiece == null) {
            return moveToConvert.toAlgebraicNotation();
        }

        PieceType pieceType = movingPiece.getPieceType();

        
        if (moveToConvert.isCastlingMove()) {
            if (endCol == 6) {
                return "O-O";
            } else if (endCol == 2) {
                return "O-O-O";
            }
        }

        StringBuilder notationBuilder = new StringBuilder();

        
        if (pieceType != PieceType.PAWN) {
            notationBuilder.append(getPieceSymbol(pieceType));

            
            List<Move> legalMoves = moveGen.generateLegalMoves(boardState);
            boolean needsDisambiguation = false;
            boolean sameFile = false;
            boolean sameRank = false;

            for (Move otherMove : legalMoves) {
                if (otherMove.getEndRow() == endRow && otherMove.getEndCol() == endCol) {
                    Piece otherPiece = boardState.getPieceAt(otherMove.getStartRow(), otherMove.getStartCol());
                    if (otherPiece != null && otherPiece.getPieceType() == pieceType) {
                        if (otherMove.getStartRow() != startRow || otherMove.getStartCol() != startCol) {
                            needsDisambiguation = true;
                            if (otherMove.getStartCol() == startCol) {
                                sameFile = true;
                            }
                            if (otherMove.getStartRow() == startRow) {
                                sameRank = true;
                            }
                        }
                    }
                }
            }

            if (needsDisambiguation) {
                if (!sameFile) {
                    notationBuilder.append((char) ('a' + startCol));
                } else if (!sameRank) {
                    notationBuilder.append(8 - startRow);
                } else {
                    notationBuilder.append((char) ('a' + startCol));
                    notationBuilder.append(8 - startRow);
                }
            }
        } else {
            
            Piece capturedPiece = boardState.getPieceAt(endRow, endCol);
            if (capturedPiece != null || moveToConvert.isEnPassantMove()) {
                notationBuilder.append((char) ('a' + startCol));
            }
        }

        
        Piece targetPiece = boardState.getPieceAt(endRow, endCol);
        if (targetPiece != null || moveToConvert.isEnPassantMove()) {
            notationBuilder.append('x');
        }

        
        notationBuilder.append((char) ('a' + endCol));
        notationBuilder.append(8 - endRow);

        
        if (moveToConvert.isPromotion()) {
            notationBuilder.append('=');
            notationBuilder.append(getPieceSymbol(moveToConvert.getPromotionPieceType()));
        }

        
        ChessBoard afterMoveBoard = boardState.copy();
        afterMoveBoard.makeMove(moveToConvert);
        
        if (analyzer.isCheckmate(afterMoveBoard)) {
            notationBuilder.append('#');
        } else if (analyzer.isInCheck(afterMoveBoard, afterMoveBoard.getActivePlayerColor())) {
            notationBuilder.append('+');
        }

        return notationBuilder.toString();
    }

    private char getPieceSymbol(PieceType pieceType) {
        switch (pieceType) {
            case KNIGHT:
                return 'N';
            case BISHOP:
                return 'B';
            case ROOK:
                return 'R';
            case QUEEN:
                return 'Q';
            case KING:
                return 'K';
            default:
                return ' ';
        }
    }
}
