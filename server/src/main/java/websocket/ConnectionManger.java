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
    public boolean confrimGameAndSession(int gameID, String session) {
        Set <Session> test = getSessions(gameID);
        if (test!= null) {
            if (test.contains(session)) {
                return true;
            }
        }
        return false;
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
//        System.out.println("broadcasting");
        try {
            for (Session session : getSessions(gameID)) {
                if (session.isOpen()) {
                    if (session != currentSession) {
//                    System.out.println("broadcasting to game ID:" + gameID);
//                        System.out.print("json beign send from server:" + message);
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
