package com.chess.engine.model;

import com.chess.engine.board.ChessBoard;
import java.util.List;

public abstract class Piece {
    protected PieceColor pieceColor;

    public Piece(PieceColor pieceColor) {
        this.pieceColor = pieceColor;
    }

    public abstract PieceType getPieceType();
    
    public abstract List<Move> generateMoves(ChessBoard board, int row, int col);
    
    public abstract boolean canAttackSquare(ChessBoard board, int fromRow, int fromCol, int targetRow, int targetCol);

    public PieceColor getPieceColor() {
        return pieceColor;
    }

    public boolean isWhite() {
        return pieceColor == PieceColor.WHITE;
    }

    public boolean isBlack() {
        return pieceColor == PieceColor.BLACK;
    }

    @Override
    public boolean equals(Object otherObject) {
        if (this == otherObject) return true;
        if (otherObject == null || getClass() != otherObject.getClass()) return false;
        Piece otherPiece = (Piece) otherObject;
        return getPieceType() == otherPiece.getPieceType() && pieceColor == otherPiece.pieceColor;
    }

    @Override
    public int hashCode() {
        int hashResult = getPieceType().hashCode();
        hashResult = hashResult * 31 + pieceColor.hashCode();
        return hashResult;
    }

    @Override
    public String toString() {
        return pieceColor + "_" + getPieceType();
    }

    public char toFENChar() {
        char fenCharacter;
        switch (getPieceType()) {
            case PAWN:
                fenCharacter = 'P';
                break;
            case KNIGHT:
                fenCharacter = 'N';
                break;
            case BISHOP:
                fenCharacter = 'B';
                break;
            case ROOK:
                fenCharacter = 'R';
                break;
            case QUEEN:
                fenCharacter = 'Q';
                break;
            case KING:
                fenCharacter = 'K';
                break;
            default:
                fenCharacter = '?';
        }
        return pieceColor == PieceColor.BLACK ? Character.toLowerCase(fenCharacter) : fenCharacter;
    }

    public static Piece fromFENChar(char fenCharacter) {
        PieceColor colorFromChar = Character.isUpperCase(fenCharacter) ? PieceColor.WHITE : PieceColor.BLACK;
        char upperCharacter = Character.toUpperCase(fenCharacter);
        
        switch (upperCharacter) {
            case 'P':
                return new Pawn(colorFromChar);
            case 'N':
                return new Knight(colorFromChar);
            case 'B':
                return new Bishop(colorFromChar);
            case 'R':
                return new Rook(colorFromChar);
            case 'Q':
                return new Queen(colorFromChar);
            case 'K':
                return new King(colorFromChar);
            default:
                return null;
        }
    }

    
    protected boolean isValidSquare(int row, int col) {
        return row >= 0 && row < 8 && col >= 0 && col < 8;
    }

    
    protected boolean canMoveTo(ChessBoard board, int row, int col) {
        if (!isValidSquare(row, col)) {
            return false;
        }
        Piece targetPiece = board.getPieceAt(row, col);
        return targetPiece == null || targetPiece.getPieceColor() != this.pieceColor;
    }
}
