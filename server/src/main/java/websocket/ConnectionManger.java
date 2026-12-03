package websocket;

import org.eclipse.jetty.websocket.api.Session;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.HashMap;

public class ConnectionManger {
    public HashMap<Integer, ArrayList <Session> > connections = new HashMap<>();

    public ArrayList<Session> getSessions(int gameID) {
        return connections.get(gameID);
    }
    public boolean confrimGameAndSession(int gameID, String session) {
        ArrayList <Session> test = getSessions(gameID);
        if (test!= null) {
            if (test.contains(session)) {
                return true;
            }
        }
        return false;
    }

    public void add(int gameID, Session session) {
        if (connections.get(gameID) != null) {
            ArrayList<Session> temp = connections.get(gameID);
            temp.add(session);
            connections.remove(gameID);
            connections.put(gameID, temp);
            return;
        }
        ArrayList<Session> temp = new ArrayList<>();
        temp.add(session);
        connections.put(gameID, temp);
    }

    public void remove(int gameID, Session session) {
        ArrayList<Session> temp = connections.get(gameID);
        ArrayList<Session> newList = new ArrayList<>();
        for (Session sess : temp) {
            if (sess != session) {
                newList.add(session);
            }
        }
        connections.remove(gameID);
        connections.put(gameID, newList);
    }

    public void broadcastToGame(int gameID, NotificationMessage notification, Session currentSession) throws Exception {
        // put in current session to not brodcast to it
        // put in null to brodcast to all
        try {
            for (Session session : getSessions(gameID)) {
                if (session.isOpen()) {
                    if (session != currentSession) {
//                    System.out.println("broadcasting to game ID:" + gameID);
                        String message = new Gson().toJson(notification);
                        System.out.print("json beign send from server:" + message);
                        session.getRemote().sendString(message);
                    }
                }
            }
        }
        catch (Exception e)
        { System.out.print("error in broadCasting to game");
        }
    }
}
