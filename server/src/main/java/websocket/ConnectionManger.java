package websocket;

import org.eclipse.jetty.websocket.api.Session;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

public class ConnectionManger {
    public HashMap<Integer, Set<Session>> connections = new HashMap<>();

    public Set<Session> getSessions(int gameID) {
        return connections.get(gameID);
    }

    public void add(int gameID, Session session) {
        if (connections.get(gameID) != null) {
            Set<Session> temp = connections.get(gameID);
            temp.add(session);
            connections.remove(gameID);
            connections.put(gameID, temp);
            return;
        }
        Set<Session> temp = new HashSet<>();
        temp.add(session);
        connections.put(gameID, temp);
    }

    public void remove(int gameID, Session session) {

        Set<Session> temp = connections.get(gameID);
        Set<Session> newList = new HashSet<>();
        for (Session sess : temp) {
            if (!sess.equals(session)) {
                newList.add(sess);
            }
        }
        connections.remove(gameID);
        connections.put(gameID, newList);
    }

    public void broadcastToGame(int gameID, String notification, Session currentSession) throws Exception {
        try {
            for (Session session : getSessions(gameID)) {
                if (session.isOpen()) {
                    if (session != currentSession) {
                        session.getRemote().sendString(notification);
                    }
                }
            }
        }
        catch (Exception e)
        { System.out.print("error in broadCasting to game");
        }
    }
}
