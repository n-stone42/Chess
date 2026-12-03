package dataaccess;

import chess.ChessGame;
import chess.ChessMove;
import exception.DataAccessException;
import model.GameData;
import model.ModifiedGameData;

import java.util.ArrayList;

public interface GameDataAccess {
    void clear() throws DataAccessException;

    void createGame(int gameID, String gameName) throws DataAccessException;

    ArrayList<ModifiedGameData> listGame() throws DataAccessException;

    GameData getGame(int gameID) throws DataAccessException;

    void joinGame(int gameID, ChessGame.TeamColor playerColor, String newUsername) throws DataAccessException;
    void makeMove(int gameID, ChessMove move) throws DataAccessException;

    void updateChessGame(ChessGame newChessGame, int gameID) throws DataAccessException;
    void setUserNull(ChessGame.TeamColor color, int gameID) throws DataAccessException;
}
