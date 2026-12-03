package client;

import com.google.gson.Gson;
import com.sun.nio.sctp.NotificationHandler;
import exception.DataAccessException;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGame;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;
import java.net.URI;
import com.google.gson.Gson;

public class WebSocketConnector extends Endpoint {
    Session session;

    private final ChessClient cc;

    public WebSocketConnector(String url, ChessClient cc) throws DataAccessException {
        this.cc = cc;
        try {
            url = url.replace("http", "ws");
            URI socketURI = new URI(url + "/ws");

            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, socketURI);

            this.session.addMessageHandler(new MessageHandler.Whole<String>() {
                public void onMessage(String message) {
//                    System.out.println("in onMessage recived: "+ message);
                    ServerMessage base = new Gson().fromJson(message, ServerMessage.class);
                    if (base.getServerMessageType() == ServerMessage.ServerMessageType.NOTIFICATION) {
                        NotificationMessage nm = new Gson().fromJson(message, NotificationMessage.class);
                        cc.displayMessage(nm);
                    }
                    if (base.getServerMessageType() == ServerMessage.ServerMessageType.LOAD_GAME) {

                        LoadGame lg = new Gson().fromJson(message, LoadGame.class);
                        cc.displayMessage(lg);
                    }

                    if (base.getServerMessageType() == ServerMessage.ServerMessageType.ERROR) {
                        ErrorMessage em = new Gson().fromJson(message, ErrorMessage.class);
                        cc.displayMessage(em);
                    }
                }
            });
        }
        catch (Exception exception) {
            System.out.print("error: " + exception);
        }
    }

    public void send(String message) throws Exception {
        System.out.println("in WS connector");
        this.session.getBasicRemote().sendText(message);
    }


    @Override
    public void onOpen(Session session, EndpointConfig endpointConfig) {
        return;
    }

    public void sendGameCommand(UserGameCommand command) throws Exception{
        System.out.print("in sendGameCommand");
        Gson gson = new Gson();
        String message = gson.toJson(command);
        send(message);
    }



}
