package com.chess.engine.board;

import com.chess.engine.model.*;
import java.util.ArrayList;
import java.util.List;

public class ChessBoard {
    
    private Piece[][] boardGrid;
    private PieceColor activePlayerColor;
    
    
    private boolean whiteKingSideCastle;
    private boolean whiteQueenSideCastle;
    private boolean blackKingSideCastle;
    private boolean blackQueenSideCastle;
    
    
    private int enPassantRow;
    private int enPassantCol;
    
    
    private int halfMoveClock;
    
    
    private int fullMoveNumber;
    
    
    private List<Move> moveHistory;
    private List<Piece> capturedPieces;

    public ChessBoard() {
        boardGrid = new Piece[8][8];
        activePlayerColor = PieceColor.WHITE;
        whiteKingSideCastle = true;
        whiteQueenSideCastle = true;
        blackKingSideCastle = true;
        blackQueenSideCastle = true;
        enPassantRow = -1;
        enPassantCol = -1;
        halfMoveClock = 0;
        fullMoveNumber = 1;
        moveHistory = new ArrayList<>();
        capturedPieces = new ArrayList<>();
        initializeStartingPosition();
    }

    
    private void initializeStartingPosition() {
        
        for (int rowIndex = 0; rowIndex < 8; rowIndex = rowIndex + 1) {
            for (int colIndex = 0; colIndex < 8; colIndex = colIndex + 1) {
                boardGrid[rowIndex][colIndex] = null;
            }
        }

        
        boardGrid[7][0] = new Rook(PieceColor.WHITE);
        boardGrid[7][1] = new Knight(PieceColor.WHITE);
        boardGrid[7][2] = new Bishop(PieceColor.WHITE);
        boardGrid[7][3] = new Queen(PieceColor.WHITE);
        boardGrid[7][4] = new King(PieceColor.WHITE);
        boardGrid[7][5] = new Bishop(PieceColor.WHITE);
        boardGrid[7][6] = new Knight(PieceColor.WHITE);
        boardGrid[7][7] = new Rook(PieceColor.WHITE);
        
        for (int colIndex = 0; colIndex < 8; colIndex = colIndex + 1) {
            boardGrid[6][colIndex] = new Pawn(PieceColor.WHITE);
        }

        
        boardGrid[0][0] = new Rook(PieceColor.BLACK);
        boardGrid[0][1] = new Knight(PieceColor.BLACK);
        boardGrid[0][2] = new Bishop(PieceColor.BLACK);
        boardGrid[0][3] = new Queen(PieceColor.BLACK);
        boardGrid[0][4] = new King(PieceColor.BLACK);
        boardGrid[0][5] = new Bishop(PieceColor.BLACK);
        boardGrid[0][6] = new Knight(PieceColor.BLACK);
        boardGrid[0][7] = new Rook(PieceColor.BLACK);
        
        for (int colIndex = 0; colIndex < 8; colIndex = colIndex + 1) {
            boardGrid[1][colIndex] = new Pawn(PieceColor.BLACK);
        }
    }

    public Piece getPieceAt(int row, int col) {
        if (row < 0 || row >= 8 || col < 0 || col >= 8) {
            return null;
        }
        return boardGrid[row][col];
    }

    public void setPieceAt(int row, int col, Piece pieceToSet) {
        if (row >= 0 && row < 8 && col >= 0 && col < 8) {
            boardGrid[row][col] = pieceToSet;
        }
    }

    public PieceColor getActivePlayerColor() {
        return activePlayerColor;
    }

    public void setActivePlayerColor(PieceColor colorToSet) {
        this.activePlayerColor = colorToSet;
    }

    public boolean canWhiteCastleKingSide() {
        return whiteKingSideCastle;
    }

    public boolean canWhiteCastleQueenSide() {
        return whiteQueenSideCastle;
    }

    public boolean canBlackCastleKingSide() {
        return blackKingSideCastle;
    }

    public boolean canBlackCastleQueenSide() {
        return blackQueenSideCastle;
    }

    public int getEnPassantRow() {
        return enPassantRow;
    }

    public int getEnPassantCol() {
        return enPassantCol;
    }

    public int getHalfMoveClock() {
        return halfMoveClock;
    }

    public int getFullMoveNumber() {
        return fullMoveNumber;
    }

    public List<Move> getMoveHistory() {
        return new ArrayList<>(moveHistory);
    }

    public List<Piece> getCapturedPieces() {
        return new ArrayList<>(capturedPieces);
    }

    
    public boolean makeMove(Move moveToMake) {
        int startRow = moveToMake.getStartRow();
        int startCol = moveToMake.getStartCol();
        int endRow = moveToMake.getEndRow();
        int endCol = moveToMake.getEndCol();

        Piece movingPiece = boardGrid[startRow][startCol];
        if (movingPiece == null) {
            return false;
        }

        if (movingPiece.getPieceColor() != activePlayerColor) {
            return false;
        }

        Piece capturedPiece = boardGrid[endRow][endCol];
        
        
        if (moveToMake.isEnPassantMove()) {
            
            int capturedPawnRow = activePlayerColor == PieceColor.WHITE ? endRow + 1 : endRow - 1;
            capturedPiece = boardGrid[capturedPawnRow][endCol];
            boardGrid[capturedPawnRow][endCol] = null;
        }

        
        if (moveToMake.isCastlingMove()) {
            
            if (endCol == 6) {
                
                Piece rookAtKingSide = boardGrid[startRow][7];
                boardGrid[startRow][7] = null;
                boardGrid[startRow][5] = rookAtKingSide;
            } else if (endCol == 2) {
                
                Piece rookAtQueenSide = boardGrid[startRow][0];
                boardGrid[startRow][0] = null;
                boardGrid[startRow][3] = rookAtQueenSide;
            }
        }

        
        boardGrid[startRow][startCol] = null;
        boardGrid[endRow][endCol] = movingPiece;

        
        if (moveToMake.isPromotion()) {
            PieceType promotionType = moveToMake.getPromotionPieceType();
            PieceColor color = movingPiece.getPieceColor();
            
            switch (promotionType) {
                case QUEEN:
                    boardGrid[endRow][endCol] = new Queen(color);
                    break;
                case ROOK:
                    boardGrid[endRow][endCol] = new Rook(color);
                    break;
                case BISHOP:
                    boardGrid[endRow][endCol] = new Bishop(color);
                    break;
                case KNIGHT:
                    boardGrid[endRow][endCol] = new Knight(color);
                    break;
            }
        }

        
        if (movingPiece.getPieceType() == PieceType.KING) {
            if (movingPiece.isWhite()) {
                whiteKingSideCastle = false;
                whiteQueenSideCastle = false;
            } else {
                blackKingSideCastle = false;
                blackQueenSideCastle = false;
            }
        }

        if (movingPiece.getPieceType() == PieceType.ROOK) {
            if (startRow == 7 && startCol == 0) whiteQueenSideCastle = false;
            if (startRow == 7 && startCol == 7) whiteKingSideCastle = false;
            if (startRow == 0 && startCol == 0) blackQueenSideCastle = false;
            if (startRow == 0 && startCol == 7) blackKingSideCastle = false;
        }

        
        enPassantRow = -1;
        enPassantCol = -1;
        if (movingPiece.getPieceType() == PieceType.PAWN) {
            int rowDifference = endRow - startRow;
            if (rowDifference == 2 || rowDifference == -2) {
                
                enPassantRow = (startRow + endRow) / 2;
                enPassantCol = endCol;
            }
        }

        
        if (movingPiece.getPieceType() == PieceType.PAWN || capturedPiece != null) {
            halfMoveClock = 0;
        } else {
            halfMoveClock = halfMoveClock + 1;
        }

        
        if (activePlayerColor == PieceColor.BLACK) {
            fullMoveNumber = fullMoveNumber + 1;
        }

        
        if (capturedPiece != null) {
            capturedPieces.add(capturedPiece);
        }

        
        moveHistory.add(moveToMake);

        
        activePlayerColor = activePlayerColor.opposite();

        return true;
    }

    
    public ChessBoard copy() {
        ChessBoard copiedBoard = new ChessBoard();
        
        
        for (int rowIndex = 0; rowIndex < 8; rowIndex = rowIndex + 1) {
            for (int colIndex = 0; colIndex < 8; colIndex = colIndex + 1) {
                Piece pieceAtSquare = boardGrid[rowIndex][colIndex];
                if (pieceAtSquare != null) {
                    
                    PieceType type = pieceAtSquare.getPieceType();
                    PieceColor color = pieceAtSquare.getPieceColor();
                    
                    switch (type) {
                        case PAWN:
                            copiedBoard.boardGrid[rowIndex][colIndex] = new Pawn(color);
                            break;
                        case KNIGHT:
                            copiedBoard.boardGrid[rowIndex][colIndex] = new Knight(color);
                            break;
                        case BISHOP:
                            copiedBoard.boardGrid[rowIndex][colIndex] = new Bishop(color);
                            break;
                        case ROOK:
                            copiedBoard.boardGrid[rowIndex][colIndex] = new Rook(color);
                            break;
                        case QUEEN:
                            copiedBoard.boardGrid[rowIndex][colIndex] = new Queen(color);
                            break;
                        case KING:
                            copiedBoard.boardGrid[rowIndex][colIndex] = new King(color);
                            break;
                    }
                } else {
                    copiedBoard.boardGrid[rowIndex][colIndex] = null;
                }
            }
        }
        
        
        copiedBoard.activePlayerColor = this.activePlayerColor;
        copiedBoard.whiteKingSideCastle = this.whiteKingSideCastle;
        copiedBoard.whiteQueenSideCastle = this.whiteQueenSideCastle;
        copiedBoard.blackKingSideCastle = this.blackKingSideCastle;
        copiedBoard.blackQueenSideCastle = this.blackQueenSideCastle;
        copiedBoard.enPassantRow = this.enPassantRow;
        copiedBoard.enPassantCol = this.enPassantCol;
        copiedBoard.halfMoveClock = this.halfMoveClock;
        copiedBoard.fullMoveNumber = this.fullMoveNumber;
        
        return copiedBoard;
    }

    
    public int[] findKingPosition(PieceColor kingColor) {
        for (int rowIndex = 0; rowIndex < 8; rowIndex = rowIndex + 1) {
            for (int colIndex = 0; colIndex < 8; colIndex = colIndex + 1) {
                Piece pieceAtSquare = boardGrid[rowIndex][colIndex];
                if (pieceAtSquare != null && 
                    pieceAtSquare.getPieceType() == PieceType.KING && 
                    pieceAtSquare.getPieceColor() == kingColor) {
                    return new int[]{rowIndex, colIndex};
                }
            }
        }
        return null;
    }

    
    public String toFEN() {
        StringBuilder fenBuilder = new StringBuilder();

        
        for (int rowIndex = 0; rowIndex < 8; rowIndex = rowIndex + 1) {
            int emptySquareCount = 0;
            for (int colIndex = 0; colIndex < 8; colIndex = colIndex + 1) {
                Piece pieceAtSquare = boardGrid[rowIndex][colIndex];
                if (pieceAtSquare == null) {
                    emptySquareCount = emptySquareCount + 1;
                } else {
                    if (emptySquareCount > 0) {
                        fenBuilder.append(emptySquareCount);
                        emptySquareCount = 0;
                    }
                    fenBuilder.append(pieceAtSquare.toFENChar());
                }
            }
            if (emptySquareCount > 0) {
                fenBuilder.append(emptySquareCount);
            }
            if (rowIndex < 7) {
                fenBuilder.append('/');
            }
        }

        fenBuilder.append(' ');

        
        fenBuilder.append(activePlayerColor == PieceColor.WHITE ? 'w' : 'b');
        fenBuilder.append(' ');

        
        StringBuilder castlingBuilder = new StringBuilder();
        if (whiteKingSideCastle) castlingBuilder.append('K');
        if (whiteQueenSideCastle) castlingBuilder.append('Q');
        if (blackKingSideCastle) castlingBuilder.append('k');
        if (blackQueenSideCastle) castlingBuilder.append('q');
        if (castlingBuilder.length() == 0) {
            fenBuilder.append('-');
        } else {
            fenBuilder.append(castlingBuilder.toString());
        }
        fenBuilder.append(' ');

        
        if (enPassantRow == -1) {
            fenBuilder.append('-');
        } else {
            char fileChar = (char) ('a' + enPassantCol);
            int rankNumber = 8 - enPassantRow;
            fenBuilder.append(fileChar);
            fenBuilder.append(rankNumber);
        }
        fenBuilder.append(' ');

        
        fenBuilder.append(halfMoveClock);
        fenBuilder.append(' ');

        
        fenBuilder.append(fullMoveNumber);

        return fenBuilder.toString();
    }
}
