package websocket;

import com.google.gson.Gson;
import dataaccess.GameDataAccess;
import exception.DataAccessException;
import io.javalin.websocket.*;
import model.GameData;
import websocket.commands.UserGameCommand;
import websocket.messages.LoadGame;
import websocket.messages.ServerMessage;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final ConnectionManger connections = new ConnectionManger();
    private GameDataAccess gameData;

    public WebSocketHandler(GameDataAccess gameData) {
        this.gameData = gameData;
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
    public void handleMessage(WsMessageContext context) {
        UserGameCommand command = new Gson().fromJson(context.message(), UserGameCommand.class);
    }

    public LoadGame connect(UserGameCommand command) throws DataAccessException {
        GameData data = gameData.getGame(command.getGameID());
        LoadGame message = new LoadGame(ServerMessage.ServerMessageType.LOAD_GAME, data.game());
        return message;

    }



}
