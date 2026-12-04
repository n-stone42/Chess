package websocket;

import chess.ChessGame;
import chess.ChessMove;
import chess.ChessPosition;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import dataaccess.AuthDataAccess;
import dataaccess.GameDataAccess;
import exception.DataAccessException;
import io.javalin.websocket.*;
import model.AuthData;
import model.GameData;
import server.Server;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGame;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;
import org.eclipse.jetty.websocket.api.Session;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final ConnectionManger connections = new ConnectionManger();
    private GameDataAccess gameData;
    private AuthDataAccess authData;

    public WebSocketHandler(GameDataAccess gameData, AuthDataAccess authData) {
        this.gameData = gameData;
        this.authData = authData;
    }

    @Override
    public void handleConnect(WsConnectContext context) {
        System.out.println("Connecting to webSocket");
//        System.out.println(context);
        context.enableAutomaticPings();
    }

    @Override
    public void handleClose(WsCloseContext context) {
        System.out.println("WebSocket connection closed");
    }

    @Override
    public void handleMessage(WsMessageContext context) throws Exception{
        UserGameCommand command = new Gson().fromJson(context.message(), UserGameCommand.class);
        if (!basicTests(command, context.session)) {return;}

//        System.out.println("here is the command  " + command.toString());
        if (command.getCommandType() == UserGameCommand.CommandType.CONNECT) {
            connect(command, context.session);
        }
        else if (command.getCommandType() == UserGameCommand.CommandType.MAKE_MOVE) {
            if (!authrizedForCommand(command, context.session)) {return;}
//            System.out.println("testing" + context.message());
            MakeMoveCommand moveCommand = new Gson().fromJson(context.message(), MakeMoveCommand.class);
//            System.out.println(moveCommand.getClass());
//            System.out.println(new Gson().toJson(moveCommand));
//            System.out.println("testing2:" + moveCommand.getMove().toString());
            makeMove(moveCommand, context.session);
            return;
        }
        else if (command.getCommandType() == UserGameCommand.CommandType.RESIGN) {
            if (!authrizedForCommand(command, context.session)) {return;}
            AuthData userAuth = authData.getAuth(command.getAuthToken());
            resign(context.session, command.getGameID(), userAuth.username());
        }

        else if (command.getCommandType() == UserGameCommand.CommandType.LEAVE) {
            leave(command, context.session);
        }
    }

//for later connections.broadcast
    public boolean basicTests(UserGameCommand command, Session session) throws Exception{
        if (!(verifyGameID(command.getGameID(), session))) {return false;}
        if (!verifyAuthToken(command.getAuthToken(), session)) {return false;}
        return true;
    }
    public void connect(UserGameCommand command, Session session) throws Exception {
        try {
//            System.out.println("adding "+ authData.getAuth(command.getAuthToken()).username() + " as session " + session.toString());
            GameData data = gameData.getGame(command.getGameID());
            connections.add(data.gameID(), session);
            LoadGame loadGame = new LoadGame(ServerMessage.ServerMessageType.LOAD_GAME, data.game());
            AuthData userAuth = authData.getAuth(command.getAuthToken());
            String message = connectMessageHelper(command.getGameID(), userAuth.username());
            if (message != null && !message.isEmpty()) { //send message to other sessions
                NotificationMessage nMessage = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                        message);
                String output = new Gson().toJson(nMessage);
                connections.broadcastToGame(data.gameID(), output, session);
            }
            String output = new Gson().toJson(loadGame);
            session.getRemote().sendString(output);
            return;
        }
        catch (Exception e) {
            System.out.println("error in connect in WebSocketHandler: "+ e);
            return;
        }
    }

    public void resign(Session session, int gameID, String username) throws Exception{
        GameData data = gameData.getGame(gameID);
        ChessGame game = data.game();

        if (checkGameFinished(game, session)) {return;}

        game.setGameAsfinished();
        String message = username +" has resigned";
        NotificationMessage nm = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);
        String json = new Gson().toJson(nm);
        connections.broadcastToGame(gameID, json, session);
        session.getRemote().sendString(json);
        gameData.updateChessGame(game, gameID);
    }

    public boolean checkGameFinished(ChessGame game, Session session) throws Exception{
        if (game.finished) {
            System.out.print("sending game is finished error message, can't request action");
            ErrorMessage em = new ErrorMessage(ServerMessage.ServerMessageType.ERROR,
                    "game is finished, can't rejuest action");
            String emString = new Gson().toJson(em);
            session.getRemote().sendString(emString);
            return true;
        }
        return false;
    }
    public void makeMove(MakeMoveCommand command, Session session) throws Exception {
        GameData oldGameData = gameData.getGame(command.getGameID());
        ChessGame oldGame = oldGameData.game();
        try {
            if (checkGameFinished(oldGame, session)) {return;}
            oldGame.makeMove(command.getMove());
            gameData.makeMove(oldGameData.gameID(), command.getMove());

            // send the load game to everyone
            LoadGame loadGame = new LoadGame(ServerMessage.ServerMessageType.LOAD_GAME, oldGame);
            String output = new Gson().toJson(loadGame);
            connections.broadcastToGame(command.getGameID(), output, session);
            session.getRemote().sendString(output);

            // send the notification to all but the current session
            ChessMove move = command.getMove();
            move.getStartPosition();
            String moveMessage = helperGiveChessMove(move);
            NotificationMessage nm = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, moveMessage);
            String nmAsJson = new Gson().toJson(nm);
            connections.broadcastToGame(command.getGameID(), nmAsJson, session);

            // see if game ended and brodcast
            checkEndCondtion(oldGame, session, command.getGameID());


        }

        catch (Exception e) {
            ErrorMessage em = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, "Invalid move");
            String output = new Gson().toJson(em);
            session.getRemote().sendString(output);
            System.out.println("Something in makeMove failed: "+ e);
        }
    }

    public String helperGiveChessMove(ChessMove move) {
        ChessPosition startPos = move.getStartPosition();
        ChessPosition endPos = move.getEndPosition();

        int startRow = startPos.getRow();
        int startCol = startPos.getColumn();
        int endRow = endPos.getRow();
        int endCol = endPos.getColumn();

        String startLetter = numberToLetter(startCol);
        String endLetter = numberToLetter(endCol);

        String output = "move was " + startLetter + startRow + " to " + endLetter + endRow;

        if (move.getPromotionPiece() != null) {
            output += " promoted to " + move.getPromotionPiece().toString();
        }

        return output;
    }

    public String numberToLetter(int number) {
        return switch (number) {
            case 1 ->  "a";
            case 2 -> "b";
            case 3 -> "c";
            case 4 -> "d";
            case 5 -> "e";
            case 6 -> "f";
            case 7 -> "g";
            case 8 -> "h";
            default -> "a";
        };
    }

    public void checkEndCondtion(ChessGame game, Session session, int gameID) throws Exception{
        //broadcast to ALL
        NotificationMessage endMessage;
        if (game.isInCheckmate(ChessGame.TeamColor.WHITE)) {
            String message = "White is in Checkmate, Black Wins";
            helperEndCondtion(game, session, gameID, message);

        }
        else if (game.isInCheckmate(ChessGame.TeamColor.BLACK)) {
            String message = "Black is in Checkmate, White Wins";
            helperEndCondtion(game, session, gameID, message);
        }
        else if (game.isInStalemate(ChessGame.TeamColor.WHITE) || game.isInStalemate(ChessGame.TeamColor.BLACK)) {
            String message = "StaleMate";
            helperEndCondtion(game, session, gameID, message);
        }
        else if (game.isInCheck(ChessGame.TeamColor.WHITE)) {
            String message = "White is in check";
            helperEndCondtion(game, session, gameID, message);
        }
        else if (game.isInCheck(ChessGame.TeamColor.BLACK)) {
            String message = "Black is in check";
            helperEndCondtion(game, session, gameID, message);
        }

        }

    public void helperEndCondtion(ChessGame game, Session session, int gameID, String message) throws Exception{
        game.setGameAsfinished();
        NotificationMessage endMessage = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, message);
        String json = new Gson().toJson(endMessage);
        session.getRemote().sendString(json);
        connections.broadcastToGame(gameID, json, session);
    }

    public String connectMessageHelper(int gameID, String username) throws DataAccessException {
        try {
            GameData game = gameData.getGame(gameID);
            if (game.whiteUsername() != null && game.whiteUsername().equals(username)) {
//                System.out.println("white connecting");
                return username +" is connecting as white";
            }
            if (game.blackUsername() != null && game.blackUsername().equals(username)) {
//                System.out.println("black connecting");
                return username + " is connecting as black";
            }
//            System.out.println("joining as an observer");
            return username + " is connecting as observer";
        }
        catch (Exception e) {
//            System.out.print("could not find connecting player color: " + e);
        }
        return null;
    }

    public boolean verifyGameID(int gameID, Session session) throws Exception{
        try {
            if (gameData.getGame(gameID) == null) {
                ErrorMessage em = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, "gameID not found");
                String output = new Gson().toJson(em);
                session.getRemote().sendString(output);
                return false;
            }
            return true;
        }
        catch (Exception e) {
            ErrorMessage em = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, "gameID not found");
            String output = new Gson().toJson(em);
            session.getRemote().sendString(output);
            return false;
        }
    }

    public boolean verifyAuthToken(String authToken, Session session) throws Exception{
        try {
            authData.getAuth(authToken);
        } catch (Exception e) {
            ErrorMessage em = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, "authToken not found");
            String output = new Gson().toJson(em);
            session.getRemote().sendString(output);
            return false;
        }
        return true;
    }

    public boolean authrizedForCommand(UserGameCommand command, Session session) throws Exception {
        String authToken = command.getAuthToken();
        int gameID = command.getGameID();
        GameData data = gameData.getGame(gameID);
        String whitePlayer = data.whiteUsername();
        String blackPlayer = data.blackUsername();
        String reqesingUser = authData.getAuth(authToken).username();

        if (!(reqesingUser.equals(whitePlayer) || reqesingUser.equals(blackPlayer))) {
            System.out.println("Observer trying to do something");
            ErrorMessage em = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, "observer can't request action");
            String json = new Gson().toJson(em);
            session.getRemote().sendString(json);
            return false;
        }

        if (command.getCommandType() == UserGameCommand.CommandType.MAKE_MOVE) {
                    ChessGame game = data.game();
                    if (reqesingUser.equals(whitePlayer)  && game.getTeamTurn() == ChessGame.TeamColor.WHITE) {
                        return true;
                    }
                    if (reqesingUser.equals(blackPlayer)  && game.getTeamTurn() == ChessGame.TeamColor.BLACK) {
                        return true;
                    }

                //making move for opponet
                ErrorMessage em = new ErrorMessage(ServerMessage.ServerMessageType.ERROR, "can't make move for opponet");
                String json = new Gson().toJson(em);
                session.getRemote().sendString(json);
                return false;
            }

        return true;
    }

    public void leave(UserGameCommand command, Session session) throws Exception {
        String username = authData.getAuth(command.getAuthToken()).username();
        NotificationMessage nm = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION, username +" has left the game");
        String json = new Gson().toJson(nm);
        connections.broadcastToGame(command.getGameID(),json, session);
        connections.remove(command.getGameID(),session);

        //update the game
        int gameID = command.getGameID();
        GameData data = gameData.getGame(gameID);
        if (username.equals(data.whiteUsername())) {
            gameData.setUserNull(ChessGame.TeamColor.WHITE, gameID);
        }
        else if (username.equals(data.blackUsername())) {
            gameData.setUserNull(ChessGame.TeamColor.BLACK, gameID);
        }


    }

}
