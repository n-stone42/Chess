package websocket.commands;

import chess.ChessMove;

public class MakeMoveCommand extends UserGameCommand {
    private final ChessMove newMove;
    public MakeMoveCommand(CommandType commandType, String authToken, Integer gameID, ChessMove newMove) {
        super(commandType, authToken, gameID);
        this.newMove = newMove;
    }
    private ChessMove getMove() {
        return newMove;
    }
}
