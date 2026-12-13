package tournament;

import model.GameStatus;
import model.PlayerColor;

import java.util.ArrayList;
import java.util.List;

public class TournamentService {
    public static final int TOTAL_GAMES = 10;

    public record GameRecord(GameStatus status, PlayerColor winner, int turns) {}

    private final List<GameRecord> history = new ArrayList<>();

    public void reset() {
        history.clear();
    }

    public void recordGame(GameStatus status, PlayerColor winner, int turns) {
        if (!isFinished()) {
            history.add(new GameRecord(status, winner, turns));
        }
    }

    public int getPlayedGamesCount() {
        return history.size();
    }

    public boolean isFinished() {
        return history.size() >= TOTAL_GAMES;
    }

    public long getWins(PlayerColor color) {
        return history.stream().filter(r -> r.winner() == color).count();
    }

    public long getDraws() {
        return history.stream().filter(r -> r.status() == GameStatus.DRAW).count();
    }

    public double getAverageTurns() {
        return history.stream().mapToInt(GameRecord::turns).average().orElse(0.0);
    }

    public String getShortScore() {
        int current = Math.min(history.size() + 1, TOTAL_GAMES);
        return String.format(
                "Турнир [%d/%d] — Красные: %d | Синие: %d | Ничьи: %d",
                current, TOTAL_GAMES,
                getWins(PlayerColor.RED), getWins(PlayerColor.BLUE), getDraws()
        );
    }

    public String getFinalSummary() {
        long redWins = getWins(PlayerColor.RED);
        long blueWins = getWins(PlayerColor.BLUE);

        String champion = redWins > blueWins
                ? "Победитель турнира: Красные!"
                : (blueWins > redWins ? "Победитель турнира: Синие!" : "Итог турнира: Ничья!");

        return String.format(
                "%s\n\nСыграно партий: %d из %d\n• Побед Красных: %d\n• Побед Синих: %d\n• Ничьих: %d\n• Средняя длина партии: %.1f ходов",
                champion, history.size(), TOTAL_GAMES, redWins, blueWins, getDraws(), getAverageTurns()
        );
    }
}