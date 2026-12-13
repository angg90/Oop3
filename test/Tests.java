package test;

import bot.BotStrategy;
import bot.GameBot;
import model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tournament.TournamentService;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class Tests {

    private Game game;
    private Board board;

    @BeforeEach
    void setUp() {
        game = new Game();
        board = game.getBoard();
    }

    // ========== Тесты Position ==========

    @Test
    void testPositionCreation() {
        Position pos = new Position(3, -2);
        assertEquals(3, pos.q());
        assertEquals(-2, pos.r());
    }

    @Test
    void testPositionAdd() {
        Position a = new Position(2, 3);
        Position b = new Position(1, -1);
        assertEquals(new Position(3, 2), a.add(b));
    }

    @Test
    void testPositionSubtract() {
        Position a = new Position(5, 3);
        Position b = new Position(2, 1);
        assertEquals(new Position(3, 2), a.subtract(b));
    }

    @Test
    void testPositionNeighbor() {
        Position center = new Position(0, 0);
        assertEquals(new Position(1, 0), center.neighbor(0));
        assertEquals(new Position(1, 1), center.neighbor(1));
    }

    @Test
    void testPositionDistanceAndEquals() {
        Position a = new Position(1, 2);
        Position b = new Position(1, 2);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertEquals(2, new Position(0, 0).distanceTo(new Position(2, 2)));
    }

    // ========== Тесты Board ==========

    @Test
    void testBoardHas121Positions() {
        assertEquals(121, board.getValidPositions().size());
    }

    @Test
    void testCenterExists() {
        assertTrue(board.isValidPosition(new Position(0, 0)));
    }

    @Test
    void testGraphNeighbors() {
        Set<Position> centerNeighbors = board.getNeighbors(new Position(0, 0));
        assertEquals(6, centerNeighbors.size());
    }

    @Test
    void testTrianglePositions() {
        for (int i = 0; i < 6; i++) {
            Set<Position> triangle = board.getTriangle(i);
            assertNotNull(triangle);
            assertEquals(10, triangle.size());
        }
    }

    // ========== Тесты Game ==========

    @Test
    void testInitialSetup() {
        assertEquals(10, board.getPiecesByColor(PlayerColor.RED).size());
        assertEquals(10, board.getPiecesByColor(PlayerColor.BLUE).size());
        assertEquals(GameStatus.IN_PROGRESS, game.getStatus());
    }

    @Test
    void testNoGoalReachedAtStart() {
        assertFalse(game.isGoalReached(PlayerColor.RED));
        assertFalse(game.isGoalReached(PlayerColor.BLUE));
    }

    @Test
    void testCurrentPlayerIsRed() {
        assertEquals(PlayerColor.RED, game.getCurrentPlayer());
    }

    @Test
    void testValidMovesGeneration() {
        List<Move> allRedMoves = board.getPiecesByColor(PlayerColor.RED).stream()
                .flatMap(pos -> game.getValidMoves(pos).stream())
                .toList();

        assertFalse(allRedMoves.isEmpty(), "У Красных должны быть доступные ходы на старте");
    }

    @Test
    void testMakeMoveAndListener() {
        AtomicInteger notifiedMoves = new AtomicInteger();
        game.addListener(new GameListener() {
            @Override
            public void onMoveMade(PlayerColor player, Move move) {
                notifiedMoves.incrementAndGet();
            }

            @Override
            public void onTurnChanged(PlayerColor nextPlayer) {}

            @Override
            public void onGameFinished(GameStatus status, Set<PlayerColor> winners) {}

            @Override
            public void onGameReset() {}
        });

        Move firstMove = board.getPiecesByColor(PlayerColor.RED).stream()
                .flatMap(pos -> game.getValidMoves(pos).stream())
                .findFirst()
                .orElseThrow();

        assertTrue(game.makeMove(firstMove));
        assertEquals(PlayerColor.BLUE, game.getCurrentPlayer());
        assertEquals(1, game.getMoveCount(PlayerColor.RED));
        assertEquals(1, notifiedMoves.get());
    }

    @Test
    void testInvalidMove() {
        Move invalidMove = new Move(new Position(0, 0), new Position(999, 999));
        assertFalse(game.makeMove(invalidMove));
    }

    @Test
    void testChainJumpMove() {
        board.clearPieces();
        Position start = new Position(0, 0);
        board.placePiece(start, PlayerColor.RED);
        board.placePiece(new Position(0, -1), PlayerColor.BLUE);
        board.placePiece(new Position(-1, -3), PlayerColor.RED);

        Position target = new Position(-2, -4);
        Move chainJump = game.getValidMoves(start).stream()
                .filter(m -> m.to().equals(target))
                .findFirst()
                .orElse(null);

        assertNotNull(chainJump, "Должен быть доступен двойной прыжок");
        assertEquals(3, chainJump.path().size());
        assertTrue(game.makeMove(chainJump));
        assertTrue(board.hasPiece(target));
    }

    @Test
    void testDrawCondition() {
        board.clearPieces();

        Position redLastHole = new Position(-1, -5);
        for (Position pos : board.getTriangle(PlayerColor.RED.getTargetTriangle())) {
            if (!pos.equals(redLastHole)) {
                board.placePiece(pos, PlayerColor.RED);
            }
        }
        board.placePiece(new Position(0, -4), PlayerColor.RED);

        Position blueLastHole = new Position(1, 5);
        for (Position pos : board.getTriangle(PlayerColor.BLUE.getTargetTriangle())) {
            if (!pos.equals(blueLastHole)) {
                board.placePiece(pos, PlayerColor.BLUE);
            }
        }
        board.placePiece(new Position(0, 4), PlayerColor.BLUE);

        assertTrue(game.makeMove(new Move(new Position(0, -4), redLastHole)));
        assertEquals(GameStatus.IN_PROGRESS, game.getStatus(), "Ждём ответный ход Синих");

        assertTrue(game.makeMove(new Move(new Position(0, 4), blueLastHole)));
        assertEquals(GameStatus.DRAW, game.getStatus());
    }

    // ========== Тесты Move ==========

    @Test
    void testMoveEquals() {
        Position from = new Position(0, 0);
        Position to = new Position(1, 0);

        Move move1 = new Move(from, to);
        Move move2 = new Move(from, to);

        assertEquals(move1, move2);
        assertEquals(move1.hashCode(), move2.hashCode());
    }

    @Test
    void testMoveNotEquals() {
        Move move1 = new Move(new Position(0, 0), new Position(1, 0));
        Move move2 = new Move(new Position(0, 0), new Position(2, 0));

        assertNotEquals(move1, move2);
    }

    // ========== Тесты Bot и Tournament ==========

    @Test
    void testUniversalBotChoosesProgressMove() {
        BotStrategy bot = new GameBot(0.0);
        int distBefore = game.getRemainingDistance(PlayerColor.RED);

        Optional<Move> move = bot.chooseMove(game, PlayerColor.RED);
        assertTrue(move.isPresent());
        assertTrue(game.makeMove(move.get()));
        assertTrue(game.getRemainingDistance(PlayerColor.RED) < distBefore);
    }

    @Test
    void testHumanTournament() {
        TournamentService tournament = new TournamentService();
        for (int i = 0; i < 6; i++) {
            tournament.recordGame(GameStatus.WIN, PlayerColor.RED, 30);
        }
        for (int i = 0; i < 3; i++) {
            tournament.recordGame(GameStatus.WIN, PlayerColor.BLUE, 34);
        }
        tournament.recordGame(GameStatus.DRAW, null, 38);

        assertTrue(tournament.isFinished());
        assertEquals(10, tournament.getPlayedGamesCount());
        assertEquals(6, tournament.getWins(PlayerColor.RED));
        assertEquals(3, tournament.getWins(PlayerColor.BLUE));
        assertEquals(1, tournament.getDraws());
        assertEquals(32.0, tournament.getAverageTurns());
    }
}