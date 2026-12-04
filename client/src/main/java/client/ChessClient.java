package client;


import chess.*;
import gamerecord.CreateGameRequest;
import gamerecord.CreateGameResult;
import gamerecord.JoinGameResult;
import gamerecord.ListGameResult;
import userrecords.*;
import exception.DataAccessException;
import model.ModifiedGameData;
import websocket.commands.MakeMoveCommand;
import websocket.commands.UserGameCommand;
import websocket.messages.ErrorMessage;
import websocket.messages.LoadGame;
import websocket.messages.NotificationMessage;
import websocket.messages.ServerMessage;

import javax.management.Notification;
import java.util.*;

public class ChessClient  {

    private String sessionAuthToken;
    private Integer connectionGameID;
    private ServerFacade serverFacade;
    private DrawBoard drawBoard = new DrawBoard();
    private ChessBoard currentBoard;
    private ChessGame.TeamColor userPlayerColor;
    private final WebSocketConnector ws;
    private Map<Integer, Integer> gameIDMap;


    public ChessClient(String url) throws DataAccessException {
        serverFacade = new ServerFacade(url);
        ws = new WebSocketConnector(url, this);
    }

    public void displayMessage(NotificationMessage nm) {
        System.out.println(nm.getMessage() + " ");
    }

    public void displayMessage(LoadGame lg) {
        ChessBoard newBoard = lg.getGame().getBoard();
        currentBoard = newBoard;
        System.out.println(showBoard() + " ");
    }

    public void displayMessage(ErrorMessage em) {
        System.out.print(em.getMessage() + " ");
    }

    public boolean isSignedIn() {
        return (sessionAuthToken != null);
    }

    public void read() { // will read and print the needed statement
        System.out.println("welcome to the CS240 Chess Server");
        System.out.println(help());

        Scanner scanner =  new Scanner(System.in);
        String evaluation = "";
        System.out.print(basicPrint());
        while (!evaluation.equals("quit")) { //if quit, is just breaks the loop
            String nextLine = scanner.nextLine();
            try {
                evaluation = eval(nextLine);
                System.out.println(evaluation);
                System.out.print(basicPrint());
            } catch (Exception exception) {
                System.out.println(exception.toString());
            }
        }
        System.out.println();
    }

    private String basicPrint() {
        if (isInGameplay()) {
            return "gameplay >>>: ";
        }
        if (isSignedIn()) {
            return "[logged in] >>>: ";
        }
        return "[logged out] >>>: ";
    }

    public String eval(String input) {
        try {
            String[] tokens = input.toLowerCase().split(" ");
            String command;
            String[] params = Arrays.copyOfRange(tokens, 1, tokens.length);
            if (tokens.length > 0) {
                command = tokens[0];
            }
            else { command = "help";}

            return switch (command) {
                default -> "unknown command \n" + help();
                case "quit" -> "quit";
                case "help" -> help();
                case "register" -> register(params);
                case "login" -> login(params);
                case "logout" -> logout();
                case "list" -> list();
                case "create" -> createGame(params);
                case "join" -> joinGame(params);
                case "connect" -> connect(params);
                case "redraw" -> showBoard();
                case "leave" -> leave();
                case "resign" -> resign();
                case "make" -> makeMove(params);
                case "highlight" -> highlight(params);
                case "observe" -> viewGame(params);
                    //connect, redraw chessboard, leave, make move, resign, highlight legal moves
            };
        } catch (Exception exception) {
            return exception.getMessage();
        }
    }

    public String highlight(String[] params) {
        if (isInGameplay()) {
            if (params.length == 4) {
                int col = letterToNumber(params[2]);
                int row = Integer.parseInt(params[3]);
                if (col == -1 || row <1 || row > 8) {
                    return "square is not on  board";
                }
                ChessPosition testPosition = new ChessPosition(row, col);
                ChessPiece piece = currentBoard.getPiece(testPosition);
                if (piece == null) {
                    return "given square is empty, no legal moves";
                }
                ChessGame.TeamColor pieceColor = currentBoard.getPiece(testPosition).getTeamColor();
                ChessGame tempGame = new ChessGame(currentBoard, pieceColor);
                Collection<ChessMove> validMoves = tempGame.validMoves(testPosition);
                return drawBoard.toString(currentBoard, userPlayerColor, validMoves);
            }

        }
        return "";
    }

    public Integer letterToNumber(String letter) {
        letter = letter.toLowerCase();
        return switch (letter) {
            case "a" ->  1;
            case "b" -> 2;
            case "c" -> 3;
            case "d" -> 4;
            case "e" -> 5;
            case "f" -> 6;
            case "g" -> 7;
            case "h" -> 8;
            default -> -1;
        };
    }

    public ChessPiece.PieceType toChessPiece(String feed) {
        String input = feed.toLowerCase();
        return switch (input) {
            case "q" -> ChessPiece.PieceType.QUEEN;
            case "queen" -> ChessPiece.PieceType.QUEEN;
            case "r" -> ChessPiece.PieceType.ROOK;
            case "rook" -> ChessPiece.PieceType.ROOK;
            case "b" -> ChessPiece.PieceType.BISHOP;
            case "bishop" -> ChessPiece.PieceType.BISHOP;
            case "k" -> ChessPiece.PieceType.KNIGHT;
            case "knight" -> ChessPiece.PieceType.KNIGHT;
            default -> ChessPiece.PieceType.QUEEN;
        };
    }

    public String makeMove(String[] params) throws Exception{ //format - row col row col promption piece a 2 a 4 Q
        if (isInGameplay()) {
            if (params.length < 5) {
                return "error with parameters, please enter row col row col promption piece. " +
                        "example a 7 a 8 Queen";
            }
            // 0 is move - command is make move
            int startCol = letterToNumber(params[1]);
            int startRow = Integer.parseInt(params[2]);
            int endCol = letterToNumber(params[3]);
            int endRow = Integer.parseInt(params[4]);

            if (startRow == -1 || endRow ==-1 ) {
                return "could not find letter in row, must be letter a-h";
            }

            ChessPosition start = new ChessPosition(startRow, startCol);
            ChessPosition end = new ChessPosition(endRow, endCol);

            ChessMove move;
            if (params.length == 6) {
                ChessPiece.PieceType pieceType = toChessPiece(params[5]);
                move = new ChessMove(start, end, pieceType);
            }

            else {
                move = new ChessMove(start, end , null);
            }
//            System.out.println("sending move" + move.toString());
            MakeMoveCommand command = new MakeMoveCommand(UserGameCommand.CommandType.MAKE_MOVE, sessionAuthToken, connectionGameID, move);
            ws.sendGameCommand(command);
            return "";

        }
        return "not in game play";
    }
    public String leave() throws Exception{
        UserGameCommand leaveCommand = new UserGameCommand(UserGameCommand.CommandType.LEAVE, sessionAuthToken, connectionGameID);
        ws.sendGameCommand(leaveCommand);
        connectionGameID = null;
        userPlayerColor = null;
        return "";
    }

    public String resign() throws Exception{
        System.out.print("confirm resign <Y> or <N>");

        Scanner scanner =  new Scanner(System.in);
        String evaluation = "";

        String nextLine = scanner.nextLine();


       if (nextLine.equalsIgnoreCase("y")) {
           UserGameCommand resignCommand = new UserGameCommand(UserGameCommand.CommandType.RESIGN, sessionAuthToken,
                   connectionGameID);
           ws.sendGameCommand(resignCommand);
           return "";
       }
       else {
           return "canceled resign";
       }
    }

    public String connect(String[] params) throws Exception{
        try {
            if (isSignedIn()) {
                if (params.length != 1) {
                    throw new DataAccessException("Error finding parameters expected gameID",
                            DataAccessException.Code.BadRequest);
                }
                updateGameIDMap();
                int gameNumber = Integer.parseInt(params[0]);
                if (Collections.max(gameIDMap.keySet()) < gameNumber || gameNumber < 1) {
                    return "game number " + gameNumber + " is out of bounds";
                }
                int gameID = convertGameNumberToID(gameNumber);
                UserGameCommand connectCommand = new UserGameCommand(UserGameCommand.CommandType.CONNECT,
                        sessionAuthToken, gameID);
                ws.sendGameCommand(connectCommand);
                connectionGameID = gameID;
                return "connected";
            }
            return "error, failed to connect, try to signin in first";
        }
        catch (NumberFormatException exception) {
            throw new DataAccessException("expected number got:  " + params[0],
                    DataAccessException.Code.BadRequest);
        }
    }
    public String showBoard() {
        return drawBoard.toString(currentBoard, userPlayerColor, null);
    }
    public String help() {
        if (!isSignedIn()) {
            return """
                register <username> <password> <email> - register a new user
                login <Username> <password> - once a user is registered, login with that user
                help
                quit""";
        }

        if (isInGameplay()) {
            return """
            gameplay
            redraw chess board - given new chess board
            leave - leave game
            make move - input chess move
                enter starting position <letter>  <square>
                enter end position <letter> <square>
                if needed then enter promotion pice letter
                be sure to include spaces between each entry
            resign - resign chess game
            highlight legal moves - select piece to highlight legal moves
                enter <column / letter> <row / number>
                be sure to include a space between the column and number
            help - list possible commands
            """;
        }

        return """
                create <GameName> - create a new chess game
                list - list chess games
                join <gameID> <White or Black>
                observe <GameID> - to watch a Chess game
                logout  - logs out current user
                quit - quits program
                """;
    }

    public String register(String[] params) throws DataAccessException {
        if (params.length != 3) {
            throw new DataAccessException("Error finding parameters, expected <Username> <Client> <email>",
                    DataAccessException.Code.BadRequest);
        }
        String username = params[0];
        String password = params[1];
        String email = params[2];
        try {
            if (isSignedIn()) {
                throw new DataAccessException("already registered", DataAccessException.Code.BadRequest);
            }
            RegisterResult result = serverFacade.registerUser(new RegisterRequest(username, password, email));
            sessionAuthToken = result.authToken();
            return username + " registered successfully";
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    public String login(String[] params) throws DataAccessException {
        if (params.length != 2) {
            throw new DataAccessException("error finding parameters, expected <Username> <Password>",
                    DataAccessException.Code.BadRequest);
        }
        String username = params[0];
        String password = params[1];
        try {
            LoginResult result = serverFacade.login(new LoginRequest(username, password));
            sessionAuthToken = result.authToken();
            return username + " signed in successfully";
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }

    public String logout() {
        try {
            if (isSignedIn()) {
                LogoutResult result = serverFacade.logout(sessionAuthToken);
                sessionAuthToken = null;
            }
            else {throw new DataAccessException("Not logged in, must be logged in first to logout",
                    DataAccessException.Code.BadRequest); }

        } catch (DataAccessException e) {
            throw new RuntimeException(e.getMessage());
        }
        return "logged out";
    }

    private void updateGameIDMap() throws DataAccessException{
        Map<Integer, Integer> mapIDs = new HashMap<>();
        int gameNumber =1;
        ListGameResult result = serverFacade.listGame(sessionAuthToken);
        ArrayList<ModifiedGameData> gameList = result.games();
        for (ModifiedGameData gameData: gameList) {
            mapIDs.put(gameNumber, gameData.gameID());
            gameNumber++;
        }
        gameIDMap = mapIDs;
    }

    public String list() throws DataAccessException {
        if (isSignedIn()) {
            try {
                Map<Integer, Integer> mapIDs = new HashMap<>();
                int gameNumber =1;
                String output ="";
                ListGameResult result = serverFacade.listGame(sessionAuthToken);
                ArrayList<ModifiedGameData> gameList = result.games();
                for (ModifiedGameData gameData: gameList) {
                    output += "Game " + gameNumber++ + " Game Name " + gameData.gameName()
                            + " Player of White: " + gameData.whiteUsername() + " Player of Black: " + gameData.blackUsername() + "\n";
                    mapIDs.put(gameNumber, gameData.gameID());
                }
                gameIDMap = mapIDs;
                return output;
            } catch (DataAccessException e) {
                throw new RuntimeException(e.getMessage());
            }
        } throw new DataAccessException("not signed in", DataAccessException.Code.Unathurized);
    }

    public int convertGameNumberToID(int gameNumber) {
        return gameIDMap.get(gameNumber);
    }

    public String createGame(String[] params) throws DataAccessException {
        if (params.length != 1) {
            throw new DataAccessException("error finding parameters, expected <gameName>",
                    DataAccessException.Code.BadRequest);
        }
        if (isSignedIn()) {
            try {
                CreateGameResult result = serverFacade.createGame(new CreateGameRequest(params[0]) , sessionAuthToken);
                int gameID = result.gameID();
                return "Created game:" + params[0];
            } catch (Exception exception) {
                throw new RuntimeException(exception.getMessage());
            }
        } throw new DataAccessException("not signed in", DataAccessException.Code.Unathurized);
    }

    public String joinGame(String[] params) throws DataAccessException {
        try {
            if (!isSignedIn()) {
                throw new DataAccessException("not signed in", DataAccessException.Code.Unathurized);
            }
            if (params.length != 2) {
                throw new DataAccessException(
                        "error finding parameters, expected <gameID> playerColor <White or Black>",
                        DataAccessException.Code.BadRequest);
            }
            try {
                try {
                    updateGameIDMap();
                    int gameNumber = Integer.parseInt(params[0]);
                    if (Collections.max(gameIDMap.keySet()) < gameNumber || gameNumber < 0) {
                        return "game number " + gameNumber + " is out of bounds";
                    }
                    int gameID = convertGameNumberToID(gameNumber);
                    JoinGameResult result = serverFacade.joinGame(sessionAuthToken, params[1], gameID);
                    String output = "joined game" + "\n";
                    ChessBoard board = new ChessBoard();
                    board.resetBoard();
                    if (params[1].toLowerCase(Locale.ROOT).equals("white")) {
                        output += drawBoard.toString(board, ChessGame.TeamColor.WHITE, null);
                        userPlayerColor = ChessGame.TeamColor.WHITE;
                    } else {
                        output += drawBoard.toString(board, ChessGame.TeamColor.BLACK, null);
                        userPlayerColor = ChessGame.TeamColor.BLACK;
                    }
                    return output;
                } catch (NumberFormatException exception) {
                    throw new DataAccessException("expected number for gameID, got " + params[0],
                            DataAccessException.Code.BadRequest);
                }
            } catch (DataAccessException exception) {
                throw new RuntimeException(exception.getMessage());
            }
        } catch (Exception e) {return "an error happened trying to join game";}
    }

    public String viewGame(String[] params) throws DataAccessException {
        if (!isSignedIn()) {
            throw new DataAccessException("not signed in", DataAccessException.Code.Unathurized);
        }
        if (params.length != 1) {
            throw new DataAccessException("error finding parameters, expected <gameID>",
                    DataAccessException.Code.BadRequest);
        }
        try {
            int gameID = Integer.parseInt(params[0]);
            ListGameResult result = serverFacade.listGame(sessionAuthToken);
            ArrayList<ModifiedGameData> gameList = result.games();
            for (ModifiedGameData gameData: gameList) {
                if (gameData.gameID() == gameID) {

                    return drawBoard.toString(currentBoard, ChessGame.TeamColor.WHITE, null);
                }
            }
            throw new DataAccessException("game not found", DataAccessException.Code.BadRequest);

        } catch (NumberFormatException exception) {
            throw new DataAccessException("Error : expected number for gameID, got " + params[0],
                    DataAccessException.Code.BadRequest);}
    }

    public boolean isInGameplay() {
        return !(connectionGameID == null);
    }
}
