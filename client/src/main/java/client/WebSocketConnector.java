package client;

import com.google.gson.Gson;
import com.sun.nio.sctp.NotificationHandler;
import exception.DataAccessException;
import jakarta.websocket.*;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;
import java.net.URI;
import com.google.gson.Gson;

public class WebSocketConnector extends Endpoint {
    Session session;


    public WebSocketConnector(String url) throws DataAccessException {

        try {
            url = url.replace("http", "ws");
            URI socketURI = new URI(url + "/ws");

            WebSocketContainer container = ContainerProvider.getWebSocketContainer();
            this.session = container.connectToServer(this, socketURI);

            this.session.addMessageHandler(new MessageHandler.Whole<String>() {
                public void onMessage(String message) {
                    System.out.println("message recived in WebSocket Connector" + message);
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
        Gson gson = new Gson();
        String message = gson.toJson(command);
        send(message);
    }

    //create a helper function to JSON serlize each message



}
