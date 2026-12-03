package websocket;

import com.google.gson.Gson;
import dataaccess.AuthDataAccess;
import dataaccess.GameDataAccess;
import exception.DataAccessException;
import io.javalin.websocket.*;
import model.AuthData;
import model.GameData;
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
        System.out.println(context);
        context.enableAutomaticPings();
    }

    @Override
    public void handleClose(WsCloseContext context) {
        System.out.println("WebSocket connection closed");
    }

    @Override
    public void handleMessage(WsMessageContext context) throws Exception{
        UserGameCommand command = new Gson().fromJson(context.message(), UserGameCommand.class);
        if (!(verifyGameID(command.getGameID(), context.session))) {return;}
        System.out.println("here is the command  " + command.toString());
        if (command.getCommandType() == UserGameCommand.CommandType.CONNECT) {
            connect(command, context.session);
        }
    }

//for later connections.broadcast
    public void connect(UserGameCommand command, Session session) throws Exception {
        try {
            GameData data = gameData.getGame(command.getGameID());
            connections.add(data.gameID(), session);
            LoadGame loadGame = new LoadGame(ServerMessage.ServerMessageType.LOAD_GAME, data.game());
            AuthData userAuth = authData.getAuth(command.getAuthToken());
            String message = connectMessageHelper(command.getGameID(), userAuth.username());
            if (message != null && !message.isEmpty()) { //send message to other sessions
                NotificationMessage nMessage = new NotificationMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                        message);
                connections.broadcastToGame(data.gameID(), nMessage, session);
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

    public boolean veriftAuthToken(String authToekn) {return;}

}
