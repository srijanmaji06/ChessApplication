package com.chess.engine.model;

public class Move {
    private int startRow;
    private int startCol;
    private int endRow;
    private int endCol;
    private PieceType promotionPieceType;
    private boolean isCastlingMove;
    private boolean isEnPassantMove;

    public Move(int startRow, int startCol, int endRow, int endCol) {
        this.startRow = startRow;
        this.startCol = startCol;
        this.endRow = endRow;
        this.endCol = endCol;
        this.promotionPieceType = null;
        this.isCastlingMove = false;
        this.isEnPassantMove = false;
    }

    public Move(int startRow, int startCol, int endRow, int endCol, PieceType promotionPieceType) {
        this.startRow = startRow;
        this.startCol = startCol;
        this.endRow = endRow;
        this.endCol = endCol;
        this.promotionPieceType = promotionPieceType;
        this.isCastlingMove = false;
        this.isEnPassantMove = false;
    }

    public int getStartRow() {
        return startRow;
    }

    public int getStartCol() {
        return startCol;
    }

    public int getEndRow() {
        return endRow;
    }

    public int getEndCol() {
        return endCol;
    }

    public PieceType getPromotionPieceType() {
        return promotionPieceType;
    }

    public void setPromotionPieceType(PieceType promotionPieceType) {
        this.promotionPieceType = promotionPieceType;
    }

    public boolean isCastlingMove() {
        return isCastlingMove;
    }

    public void setCastlingMove(boolean castlingMove) {
        isCastlingMove = castlingMove;
    }

    public boolean isEnPassantMove() {
        return isEnPassantMove;
    }

    public void setEnPassantMove(boolean enPassantMove) {
        isEnPassantMove = enPassantMove;
    }

    public boolean isPromotion() {
        return promotionPieceType != null;
    }

    
    public String toAlgebraicNotation() {
        String startSquare = columnToFile(startCol) + rowToRank(startRow);
        String endSquare = columnToFile(endCol) + rowToRank(endRow);
        String moveNotation = startSquare + endSquare;
        
        if (promotionPieceType != null) {
            char promotionCharacter;
            switch (promotionPieceType) {
                case QUEEN:
                    promotionCharacter = 'q';
                    break;
                case ROOK:
                    promotionCharacter = 'r';
                    break;
                case BISHOP:
                    promotionCharacter = 'b';
                    break;
                case KNIGHT:
                    promotionCharacter = 'n';
                    break;
                default:
                    promotionCharacter = 'q';
            }
            moveNotation = moveNotation + promotionCharacter;
        }
        
        return moveNotation;
    }

    
    private String columnToFile(int columnIndex) {
        return String.valueOf((char) ('a' + columnIndex));
    }

    
    private String rowToRank(int rowIndex) {
        
        return String.valueOf(8 - rowIndex);
    }

    @Override
    public boolean equals(Object otherObject) {
        if (this == otherObject) return true;
        if (otherObject == null || getClass() != otherObject.getClass()) return false;
        Move otherMove = (Move) otherObject;
        return startRow == otherMove.startRow && 
               startCol == otherMove.startCol && 
               endRow == otherMove.endRow && 
               endCol == otherMove.endCol &&
               promotionPieceType == otherMove.promotionPieceType;
    }

    @Override
    public int hashCode() {
        int hashResult = startRow;
        hashResult = hashResult * 31 + startCol;
        hashResult = hashResult * 31 + endRow;
        hashResult = hashResult * 31 + endCol;
        if (promotionPieceType != null) {
            hashResult = hashResult * 31 + promotionPieceType.hashCode();
        }
        return hashResult;
    }

    @Override
    public String toString() {
        return toAlgebraicNotation();
    }
}
