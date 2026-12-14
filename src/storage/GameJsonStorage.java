package storage;

import model.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class GameJsonStorage {
    private static final Pattern PIECE_PATTERN = Pattern.compile(
            "\\{\\s*\"q\"\\s*:\\s*(-?\\d+)\\s*,\\s*\"r\"\\s*:\\s*(-?\\d+)\\s*,\\s*\"color\"\\s*:\\s*\"(RED|BLUE)\"\\s*}"
    );

    private GameJsonStorage() {}

    public static void save(Game game, Path filePath) throws IOException {
        Board board = game.getBoard();
        String piecesJson = board.getValidPositions().stream()
                .filter(board::hasPiece)
                .map(pos -> String.format(
                        "    {\"q\": %d, \"r\": %d, \"color\": \"%s\"}",
                        pos.q(), pos.r(), board.getPieceColor(pos).name()
                ))
                .collect(Collectors.joining(",\n"));

        String json = String.format(
                "{\n" +
                        "  \"currentPlayer\": \"%s\",\n" +
                        "  \"status\": \"%s\",\n" +
                        "  \"redMoves\": %d,\n" +
                        "  \"blueMoves\": %d,\n" +
                        "  \"pieces\": [\n%s\n  ]\n" +
                        "}",
                game.getCurrentPlayer().name(),
                game.getStatus().name(),
                game.getMoveCount(PlayerColor.RED),
                game.getMoveCount(PlayerColor.BLUE),
                piecesJson
        );

        Files.writeString(filePath, json);
    }

    public static void load(Game game, Path filePath) throws IOException {
        String json = Files.readString(filePath);

        PlayerColor currentPlayer = PlayerColor.valueOf(extractString(json, "currentPlayer"));
        GameStatus status = GameStatus.valueOf(extractString(json, "status"));
        int redMoves = extractInt(json, "redMoves");
        int blueMoves = extractInt(json, "blueMoves");

        Map<Position, PlayerColor> loadedPieces = new HashMap<>();
        Matcher matcher = PIECE_PATTERN.matcher(json);
        while (matcher.find()) {
            int q = Integer.parseInt(matcher.group(1));
            int r = Integer.parseInt(matcher.group(2));
            PlayerColor color = PlayerColor.valueOf(matcher.group(3));
            loadedPieces.put(new Position(q, r), color);
        }

        if (loadedPieces.isEmpty()) {
            throw new IOException("Файл сохранения не содержит данных о шашках.");
        }

        game.restoreState(loadedPieces, currentPlayer, status, redMoves, blueMoves);
    }

    private static String extractString(String json, String key) throws IOException {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([A-Z_]+)\"").matcher(json);
        if (!m.find()) {
            throw new IOException("Не найдено поле: " + key);
        }
        return m.group(1);
    }

    private static int extractInt(String json, String key) throws IOException {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*(\\d+)").matcher(json);
        if (!m.find()) {
            throw new IOException("Не найдено числовое поле: " + key);
        }
        return Integer.parseInt(m.group(1));
    }
}