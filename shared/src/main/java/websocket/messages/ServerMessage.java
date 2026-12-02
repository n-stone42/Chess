package websocket.messages;

import chess.ChessGame;

import java.util.Objects;

/**
 * Represents a Message the server can send through a WebSocket
 * <p>
 * Note: You can add to this class, but you should not alter the existing
 * methods.
 */
public class ServerMessage {
    ServerMessageType serverMessageType;

    public enum ServerMessageType {
        LOAD_GAME,
        ERROR,
        NOTIFICATION
    }

    public ServerMessage(ServerMessageType type) {
        this.serverMessageType = type;
    }

    public ServerMessageType getServerMessageType() {
        return this.serverMessageType;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ServerMessage that)) {
            return false;
        }
        return getServerMessageType() == that.getServerMessageType();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getServerMessageType());
    }

}
    class LoadGame extends ServerMessage {
        private final ChessGame game;
        public LoadGame(ServerMessage.ServerMessageType type, ChessGame game) {
            super(type);
            this.game = game;
        }
        public ChessGame getGame() {
            return game;
        }
    }

class ErrorMessage extends ServerMessage {
    private final String errorMessage;
    public ErrorMessage(ServerMessage.ServerMessageType type, String errorMessage) {
        super(type);
        this.errorMessage= errorMessage;
    }
    public String getMessage() {
        return errorMessage;
    }
}

class NotificationMessage extends ServerMessage {
    private final String message;
    public NotificationMessage(ServerMessage.ServerMessageType type, String message) {
        super(type);
        this.message= message;
    }
    public String getMessage() {
        return message;
    }
}