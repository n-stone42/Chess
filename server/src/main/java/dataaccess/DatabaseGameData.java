package dataaccess;

import chess.ChessGame;
import chess.ChessMove;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import exception.DataAccessException;
import model.GameData;
import model.ModifiedGameData;

import java.sql.*;
import java.util.ArrayList;

public class DatabaseGameData implements GameDataAccess {


    private final String[] createGameTableStatement = {
        """
        CREATE TABLE IF NOT EXISTS GameData (
         `gameID` INT NOT NULL AUTO_INCREMENT,
         `whiteUser` VARCHAR(255),
         `blackUser` VARCHAR(255),
         `gameName` VARCHAR(255) NOT NULL,
         `chessGame` VARCHAR(4095) NOT NULL,
         PRIMARY KEY(`gameID`),
         INDEX(gameID),
         INDEX(whiteUser),
         INDEX(blackUser),
         INDEX(gameName)
        );
        """

    };

    public String chessGameToString(ChessGame chessGame) {
        Gson serializer = new Gson();
        return serializer.toJson(chessGame);
    }

    public ChessGame jsonToChessGame(String json) {
        Gson serializer = new Gson();
        return serializer.fromJson(json, ChessGame.class);
    }

    public void makeGameDataTables() throws DataAccessException {
        DatabaseManager.createDatabase();
        try (Connection connection = DatabaseManager.getConnection()) {
            for (String statement : createGameTableStatement) {
                try (var preparedStatement = connection.prepareStatement(statement)) {
                    preparedStatement.executeUpdate();
                }
            }
        } catch (SQLException ex) {throw new DataAccessException("Error could not create database" + ex, DataAccessException.Code.OtherError);
        }
    }
    public void clear() throws DataAccessException {
        makeGameDataTables();
        try (Connection connection = DatabaseManager.getConnection()) {
            try (var preparedStatement = connection.prepareStatement("TRUNCATE TABLE GameData")) {
                preparedStatement.executeUpdate();
            }
        } catch (SQLException ex) {throw new DataAccessException(
                "Error could not create Chess game data table " + ex.getMessage(), DataAccessException.Code.OtherError);
        }
    }

    public int createGame(String gameName) throws DataAccessException {
        makeGameDataTables();
        try (Connection connection = DatabaseManager.getConnection()) {
            try (PreparedStatement preparedStatement = connection.prepareStatement(
                "INSERT INTO GameData (whiteUser, blackUser, gameName, chessGame) VALUES(?,?,?,?)",
                    CallableStatement.RETURN_GENERATED_KEYS)) {
                preparedStatement.setString(1, null);
                preparedStatement.setString(2, null);
                preparedStatement.setString(3, gameName);
                preparedStatement.setString(4, chessGameToString(new ChessGame()));
                preparedStatement.executeUpdate();
                try (var keys = preparedStatement.getGeneratedKeys()) {
                    if (keys.next()) {
                        int gameID = keys.getInt(1);
                        return gameID;
                    }
                }

                }

        }
        catch (SQLException exception) {throw new DataAccessException(
                "could not create game " + exception.getMessage(), DataAccessException.Code.OtherError); }
        throw  new DataAccessException("other error in creating game", DataAccessException.Code.OtherError);
    }

    public ArrayList<ModifiedGameData> listGame() throws DataAccessException {
        //int gameID, String whiteUsername, String blackUsername, String gameName)
        ArrayList<model.ModifiedGameData> gameList = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection()) {
            try (PreparedStatement preparedStatement = connection.prepareStatement(
                    "SELECT gameID, whiteUser, blackUser, gameName FROM GameData")) {

                try (ResultSet resultSet = preparedStatement.executeQuery()) {
                    while (resultSet.next()){
                        Integer gameID = resultSet.getInt("gameID");
                        String whiteUser = resultSet.getString("whiteUser");
                        String blackUser = resultSet.getString("blackUser");
                        String gameName = resultSet.getString("gameName");
                        gameList.add(new model.ModifiedGameData(gameID, whiteUser, blackUser, gameName));
                    }
                } return gameList;
        }

    } catch (SQLException ex) {throw new DataAccessException(
            "Error in listing games " + ex.getMessage(), DataAccessException.Code.OtherError);}
    }

    public GameData getGame(int gameID) throws DataAccessException {
        makeGameDataTables();
        try (Connection connection = DatabaseManager.getConnection()) {
            try (PreparedStatement preparedStatement = connection.prepareStatement(
                    "SELECT whiteUser, blackUser, gameName, chessGame FROM GameData WHERE gameID=?")) {
                preparedStatement.setInt(1, gameID);
                try (ResultSet resultSet = preparedStatement.executeQuery()) {
                    while (resultSet.next()){
                        String whiteUser = resultSet.getString("whiteUser");
                        String blackUser = resultSet.getString("blackUser");
                        String gameName = resultSet.getString("gameName");
                        ChessGame chessGame = jsonToChessGame(resultSet.getString("chessGame"));
                        return new GameData(gameID,whiteUser, blackUser, gameName, chessGame);
                    } throw new DataAccessException(
                            "Error could not find chess game", DataAccessException.Code.BadRequest);
                }

            } catch (SQLException ex) {
                throw new DataAccessException("Error could not get user" + ex, DataAccessException.Code.OtherError);}

        } catch (SQLException ex) {
            throw new DataAccessException("Error could not create database" + ex, DataAccessException.Code.OtherError);}
    }

    public void joinGame(int gameID, ChessGame.TeamColor playerColor, String newUsername) throws DataAccessException {
        GameData pendingGame = getGame(gameID);
        if (playerColor == ChessGame.TeamColor.WHITE) {
            if (pendingGame.whiteUsername() == null) {
                try (Connection connection = DatabaseManager.getConnection()) {
                    try (PreparedStatement preparedStatement = connection.prepareStatement(
                            "UPDATE GameData SET whiteUser =(?) WHERE gameID = (?)")) {
                        preparedStatement.setString(1, newUsername);
                        preparedStatement.setInt(2, gameID);
                        preparedStatement.executeUpdate();
                        return;
                        }
                } catch (SQLException ex) {
                    throw new DataAccessException("Error could not create database" + ex, DataAccessException.Code.OtherError);}

            } throw new DataAccessException("Error player color already taken", DataAccessException.Code.AlreadyTaken);
        }

        else if (playerColor == ChessGame.TeamColor.BLACK) {
            if (pendingGame.blackUsername() == null) {
                try (Connection connection = DatabaseManager.getConnection()) {
                    try (PreparedStatement preparedStatement = connection.prepareStatement(
                            "UPDATE GameData SET blackUser =(?) WHERE gameID = (?)")) {
                        preparedStatement.setString(1, newUsername);
                        preparedStatement.setInt(2, gameID);
                        preparedStatement.executeUpdate();
                        return;
                    }
                } catch (SQLException ex) {
                    throw new DataAccessException("Error could not create database" + ex, DataAccessException.Code.AlreadyTaken);}
            }
            throw new DataAccessException("Error player color already taken", DataAccessException.Code.AlreadyTaken);
        } throw new DataAccessException("Error could not match color on pending join game request", DataAccessException.Code.OtherError);
    }

    public void makeMove(int gameID, ChessMove move) throws DataAccessException  {
        try (Connection connection = DatabaseManager.getConnection()) {
            GameData oldGameData = getGame(gameID);
            ChessGame oldGame = oldGameData.game();

            try {
                oldGame.makeMove(move);
            } catch (InvalidMoveException e) {
                throw new DataAccessException("invalid move" + e, DataAccessException.Code.BadRequest);
            }
            try (var preparedStatement = connection.prepareStatement("UPDATE GameData SET chessGame=(?) WHERE gameID = (?)")) {
                preparedStatement.setString(1, chessGameToString(oldGame));
                preparedStatement.setInt(2, gameID);
                preparedStatement.executeUpdate();
                return;
            }
        }
        catch (SQLException ex) { throw new DataAccessException("Error in updating chess game" + ex, DataAccessException.Code.OtherError);
        }
    }

    public void updateChessGame(ChessGame newChessGame, int gameID) throws DataAccessException  {
        try (Connection connection = DatabaseManager.getConnection()) {

            try (var preparedStatement = connection.prepareStatement(
                    "UPDATE GameData SET chessGame=(?) WHERE gameID = (?)")) {
                preparedStatement.setString(1, chessGameToString(newChessGame));
                preparedStatement.setInt(2, gameID);
                preparedStatement.executeUpdate();
                return;
            }
        }
        catch (SQLException ex) { throw new DataAccessException("Error in updating chess game" + ex, DataAccessException.Code.OtherError);
        }
    }

    public void setUserNull(ChessGame.TeamColor color, int gameID) throws DataAccessException  {
        try (Connection connection = DatabaseManager.getConnection()) {
            if (color == ChessGame.TeamColor.WHITE) {
                try (var preparedStatement = connection.prepareStatement(
                        "UPDATE GameData SET whiteUser=(?) WHERE gameID = (?)")) {
                    preparedStatement.setString(1, null);
                    preparedStatement.setInt(2, gameID);
                    preparedStatement.executeUpdate();
                    return;
                }
            }
            else if (color == ChessGame.TeamColor.BLACK) {
                try (var preparedStatement = connection.prepareStatement(
                        "UPDATE GameData SET blackUser=(?) WHERE gameID = (?)")) {
                    preparedStatement.setString(1, null);
                    preparedStatement.setInt(2, gameID);
                    preparedStatement.executeUpdate();
                    return;
                }
            }
        }
        catch (SQLException ex) { throw new DataAccessException("Error in updating chess game" + ex, DataAccessException.Code.OtherError);
        }
    }
}
