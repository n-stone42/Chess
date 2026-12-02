package websocket;

import org.eclipse.jetty.websocket.api.Session;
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
}
