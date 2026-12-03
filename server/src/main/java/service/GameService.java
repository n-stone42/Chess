package service;

import chess.ChessMove;
import gamerecord.CreateGameRequest;
import gamerecord.CreateGameResult;
import gamerecord.JoinGameRequest;
import gamerecord.ListGameResult;
import chess.ChessGame;
import dataaccess.*;
import exception.DataAccessException;
import model.*;

public class GameService {
    private UserDataAccess userData;
    private GameDataAccess gameData;
    private AuthDataAccess authData;

    private int gameIDCounter = 1;

    public GameService(UserDataAccess userData, GameDataAccess gameData, AuthDataAccess authData) {
        this.userData = userData;
        this.gameData = gameData;
        this.authData = authData;
    }

    public record JoinGameResult() {
    }

    public Boolean verifyAuthToken(String authToken) throws DataAccessException {

        if (authData.getAuth(authToken) != null) {
            return true;
        }
        throw new DataAccessException("verifyAuthToken function failed", DataAccessException.Code.Unathurized);
    }

    private int createGameID() {
        int newID = gameIDCounter;
        gameIDCounter++;
        return newID;
    }

    public CreateGameResult creatGame(String authToken,
                                      CreateGameRequest request) throws DataAccessException {// returns the game ID
        if (verifyAuthToken(authToken)) {
            int newGameID = createGameID();
            gameData.createGame(newGameID, request.gameName());
            return new CreateGameResult(newGameID);
        }
        throw new DataAccessException("Error: authToken not verfied", DataAccessException.Code.Unathurized);
    }

    public JoinGameResult joinGame(String authToken, JoinGameRequest request) throws DataAccessException {
        if (gameData.getGame(request.gameID()) != null) {
            AuthData userAuthData = authData.getAuth(authToken);
            String username = userAuthData.username();
            String playerColor = request.playerColor().toLowerCase();
            if (playerColor.equals("white")) {
                gameData.joinGame(request.gameID(), ChessGame.TeamColor.WHITE, username);
                return new JoinGameResult();
            } else if (playerColor.equals("black")) {
                gameData.joinGame(request.gameID(), ChessGame.TeamColor.BLACK, username);
                return new JoinGameResult();
            } else {
                throw new DataAccessException("Error: Player color not found", DataAccessException.Code.BadRequest);
            }
        }
        throw new DataAccessException("Error: Game ID not found", DataAccessException.Code.BadRequest);
    }

    public ListGameResult listGames(String authToken) throws DataAccessException {
        if (verifyAuthToken(authToken)) {
            return new ListGameResult(gameData.listGame());
        }
        throw new DataAccessException("Error: authToken not verfied", DataAccessException.Code.OtherError); // changed 11-7
    }

    public GameData getGameData(Integer gameID) throws DataAccessException {
        return gameData.getGame(gameID);
    }

    public void makeMove(Integer gameID, ChessMove move) throws Exception{
        GameData oldGameData = getGameData(gameID);
        ChessGame oldGame = oldGameData.game();
        oldGame.makeMove(move);
        GameData newGameData = new GameData(oldGameData.gameID(), oldGameData.whiteUsername(),
                oldGameData.blackUsername(), oldGameData.gameName(), oldGame);
    }
}