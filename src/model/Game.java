package model;

import java.util.*;

public class Game {
    private final Board board = new Board();
    private final Map<PlayerColor, Set<Position>> targetPositions = new EnumMap<>(PlayerColor.class);
    private final Map<PlayerColor, Integer> moveCounts = new EnumMap<>(PlayerColor.class);
    private final List<GameListener> listeners = new ArrayList<>();

    private PlayerColor currentPlayer;
    private GameStatus status;

    public Game() {
        reset();
    }

    public final void reset() {
        board.clearPieces();
        targetPositions.clear();

        for (PlayerColor player : PlayerColor.values()) {
            board.getTriangle(player.getHomeTriangle()).forEach(p -> board.placePiece(p, player));
            targetPositions.put(player, board.getTriangle(player.getTargetTriangle()));
            moveCounts.put(player, 0);
        }

        this.currentPlayer = PlayerColor.RED;
        this.status = GameStatus.IN_PROGRESS;
        listeners.forEach(GameListener::onGameReset);
    }

    public void restoreState(Map<Position, PlayerColor> pieces,
                             PlayerColor currentPlayer,
                             GameStatus status,
                             int redMoves,
                             int blueMoves) {
        board.clearPieces();
        pieces.forEach(board::placePiece);

        moveCounts.put(PlayerColor.RED, redMoves);
        moveCounts.put(PlayerColor.BLUE, blueMoves);
        this.currentPlayer = currentPlayer;
        this.status = status;

        listeners.forEach(GameListener::onGameReset);
    }

    public void addListener(GameListener listener) {
        listeners.add(Objects.requireNonNull(listener));
    }

    public List<Move> getValidMoves(Position from) {
        if (status != GameStatus.IN_PROGRESS
                || !board.hasPiece(from)
                || board.getPieceColor(from) != currentPlayer) {
            return List.of();
        }

        List<Move> moves = new ArrayList<>();
        for (Position neighbor : board.getNeighbors(from)) {
            if (!board.hasPiece(neighbor)) {
                moves.add(new Move(from, neighbor));
            }
        }
        moves.addAll(getJumpMoves(from));
        return moves;
    }

    private List<Move> getJumpMoves(Position from) {
        Map<Position, Position> parentMap = new HashMap<>();
        Queue<Position> queue = new ArrayDeque<>();

        queue.add(from);
        parentMap.put(from, null);

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            for (Position neighbor : board.getNeighbors(current)) {
                if (board.hasPiece(neighbor)) {
                    Position jumpTarget = neighbor.add(neighbor.subtract(current));
                    if (board.isValidPosition(jumpTarget)
                            && !board.hasPiece(jumpTarget)
                            && !parentMap.containsKey(jumpTarget)) {
                        parentMap.put(jumpTarget, current);
                        queue.add(jumpTarget);
                    }
                }
            }
        }

        List<Move> jumpMoves = new ArrayList<>();
        for (Position dest : parentMap.keySet()) {
            if (!dest.equals(from)) {
                jumpMoves.add(new Move(from, dest, buildPath(parentMap, dest)));
            }
        }
        return jumpMoves;
    }

    private List<Position> buildPath(Map<Position, Position> parentMap, Position target) {
        LinkedList<Position> path = new LinkedList<>();
        for (Position curr = target; curr != null; curr = parentMap.get(curr)) {
            path.addFirst(curr);
        }
        return List.copyOf(path);
    }

    public boolean makeMove(Move requestedMove) {
        if (status != GameStatus.IN_PROGRESS) {
            return false;
        }

        Optional<Move> actualMoveOpt = getValidMoves(requestedMove.from()).stream()
                .filter(m -> m.to().equals(requestedMove.to()))
                .findFirst();

        if (actualMoveOpt.isEmpty()) {
            return false;
        }

        Move move = actualMoveOpt.get();
        PlayerColor movingPlayer = currentPlayer;

        board.movePiece(move.from(), move.to());
        moveCounts.put(movingPlayer, moveCounts.get(movingPlayer) + 1);
        listeners.forEach(l -> l.onMoveMade(movingPlayer, move));

        evaluateRoundState(movingPlayer);
        return true;
    }

    private void evaluateRoundState(PlayerColor justMoved) {
        if (justMoved == PlayerColor.RED) {
            currentPlayer = PlayerColor.BLUE;
            listeners.forEach(l -> l.onTurnChanged(currentPlayer));
            return;
        }

        boolean redFinished = isGoalReached(PlayerColor.RED);
        boolean blueFinished = isGoalReached(PlayerColor.BLUE);

        if (redFinished && blueFinished) {
            status = GameStatus.DRAW;
            listeners.forEach(l -> l.onGameFinished(status, Set.of(PlayerColor.RED, PlayerColor.BLUE)));
        } else if (redFinished) {
            status = GameStatus.WIN;
            listeners.forEach(l -> l.onGameFinished(status, Set.of(PlayerColor.RED)));
        } else if (blueFinished) {
            status = GameStatus.WIN;
            listeners.forEach(l -> l.onGameFinished(status, Set.of(PlayerColor.BLUE)));
        } else {
            currentPlayer = PlayerColor.RED;
            listeners.forEach(l -> l.onTurnChanged(currentPlayer));
        }
    }

    public boolean isGoalReached(PlayerColor player) {
        return targetPositions.get(player).stream()
                .allMatch(pos -> board.hasPiece(pos) && board.getPieceColor(pos) == player);
    }

    public int getRemainingDistance(PlayerColor player) {
        Position tip = player.getTargetTip();
        return board.getPiecesByColor(player).stream()
                .mapToInt(pos -> pos.distanceTo(tip))
                .sum();
    }

    public Board getBoard() {
        return board;
    }

    public PlayerColor getCurrentPlayer() {
        return currentPlayer;
    }

    public GameStatus getStatus() {
        return status;
    }

    public int getMoveCount(PlayerColor player) {
        return moveCounts.getOrDefault(player, 0);
    }
}