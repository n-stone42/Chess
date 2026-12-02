package websocket;

import io.javalin.websocket.*;

public class WebSocketHandler implements WsConnectHandler, WsMessageHandler, WsCloseHandler {

    private final ConnectionManger connections = new ConnectionManger();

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
        System.out.print("handeling message");
    }



}
