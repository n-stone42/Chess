package client;

import chess.*;

import java.util.Collection;
import java.util.List;

import static ui.EscapeSequences.*;

public class DrawBoard {
    private List<ChessMove> highlightHelper() {
        return null;
    }

    public String toString(ChessBoard board, ChessGame.TeamColor playerColor, Collection<ChessMove> highlightMoves) {
        if (playerColor == ChessGame.TeamColor.WHITE || playerColor ==null) {
            String returnString = "\n";
            String rowOfLettersForward = RESET_TEXT_COLOR + "   a   b   c  d   e   f  g   h" + "\n";
            returnString += rowOfLettersForward;
            for (int i = 8; i > 0; i--) {
                returnString += printRow(board, i, true, highlightMoves);
            }
            returnString += rowOfLettersForward;
            return returnString;
        }
        else {
            String returnString = "\n";
            String rowOfLettersBackwards = RESET_TEXT_COLOR + "   h   g   f  e   d   c  b   a " + "\n";
            returnString += rowOfLettersBackwards;
            for (int i = 1; i <= 8; i++) {
                returnString += printRow(board, i, false, highlightMoves);
            }
            returnString += rowOfLettersBackwards;
            return returnString;
        }
    }

    private String printRow(ChessBoard board, int row, boolean forward, Collection<ChessMove> highlightMoves) {
        String returnString = "";
        returnString += RESET_TEXT_COLOR +row + " ";
        if (forward) {
            for (int j = 1; j <= 8; j++) {
                returnString += squareColor(row, j, highlightMoves);
                returnString += getObjectInSquare(board, row, j);

            }
        }
        else {
        for (int j = 8; j > 0; j--) {
            returnString += squareColor(row, j, highlightMoves);
            returnString += getObjectInSquare(board, row, j);
            }
        }

        returnString += RESET_BG_COLOR ;
        returnString += " " + RESET_TEXT_COLOR +row;
        returnString += "\n";
        return returnString;
    }

    private String getObjectInSquare(ChessBoard board, int row, int col)  {
        ChessPiece piece = board.getPiece(new ChessPosition(row,col));
        if (board.getPiece(new ChessPosition(row,col)) == null) {
            return EMPTY;
        }


        if (piece.getTeamColor() == ChessGame.TeamColor.WHITE) {
            return switch (piece.getPieceType()) {
                case PAWN -> SET_TEXT_COLOR_DARK_GREY   + WHITE_PAWN;
                case ROOK -> SET_TEXT_COLOR_DARK_GREY  + WHITE_ROOK;
                case BISHOP -> SET_TEXT_COLOR_DARK_GREY  + WHITE_BISHOP;
                case KNIGHT -> SET_TEXT_COLOR_DARK_GREY  + WHITE_KNIGHT;
                case KING -> SET_TEXT_COLOR_DARK_GREY + WHITE_KING;
                case QUEEN -> SET_TEXT_COLOR_DARK_GREY  + WHITE_QUEEN;
            };
        }
        return switch (piece.getPieceType()) {
            case PAWN -> SET_TEXT_COLOR_BLACK + BLACK_PAWN;
            case ROOK -> SET_TEXT_COLOR_BLACK + BLACK_ROOK;
            case BISHOP -> SET_TEXT_COLOR_BLACK + BLACK_BISHOP;
            case KNIGHT -> SET_TEXT_COLOR_BLACK + BLACK_KNIGHT;
            case KING -> SET_TEXT_COLOR_BLACK + BLACK_KING;
            case QUEEN -> SET_TEXT_COLOR_BLACK + BLACK_QUEEN;
        };
    }
    private String squareColor(int row, int col, Collection<ChessMove> highlightMoves) {
        if (isSquareBlack(row,col)) {
            if (highlightMoves ==null) {
                return SET_BG_COLOR_BLUE;
            }

            for (ChessMove highlightMove: highlightMoves) {
                ChessPosition testPosition = new ChessPosition(row, col);
                if (highlightMove.getEndPosition().equals(testPosition) ) {
                    return SET_BG_COLOR_DARK_GREEN;
                }
            } return SET_BG_COLOR_BLUE;
        }

        if (highlightMoves ==null) {
            return SET_BG_COLOR_WHITE;
        }
        for (ChessMove highlightMove: highlightMoves) {
            if (highlightMove.getEndPosition().equals(new ChessPosition(row, col))) {
                return SET_BG_COLOR_GREEN;
            }
        }
        return SET_BG_COLOR_WHITE;
    }

    private boolean isSquareBlack(int row, int col) {
        return (row % 2 == col % 2);
    }

}
