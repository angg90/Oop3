package bot;

import model.Game;
import model.Move;
import model.PlayerColor;
import model.Position;

import java.util.Comparator;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

public class GameBot implements BotStrategy {
    private final double randomness;

    public GameBot() {
        this(0.25);
    }

    public GameBot(double randomness) {
        this.randomness = randomness;
    }

    @Override
    public String getName() {
        return "Бот";
    }

    @Override
    public Optional<Move> chooseMove(Game game, PlayerColor player) {
        Position tip = player.getTargetTip();
        int maxDist = game.getBoard().getPiecesByColor(player).stream()
                .mapToInt(p -> p.distanceTo(tip))
                .max()
                .orElse(0);

        return game.getBoard().getPiecesByColor(player).stream()
                .flatMap(pos -> game.getValidMoves(pos).stream())
                .max(Comparator.comparingDouble(m -> evaluateMove(m, tip, maxDist)));
    }

    private double evaluateMove(Move move, Position tip, int maxDist) {
        int distBefore = move.from().distanceTo(tip);
        int distAfter = move.to().distanceTo(tip);

        double progress = (distBefore - distAfter) * 10.0;
        double stragglerBonus = (distBefore == maxDist && distAfter < distBefore) ? 4.0 : 0.0;

        int centerBefore = Math.abs(2 * move.from().q() - move.from().r());
        int centerAfter = Math.abs(2 * move.to().q() - move.to().r());
        double centerBonus = (centerBefore - centerAfter) * 0.5;

        double noise = randomness > 0
                ? ThreadLocalRandom.current().nextDouble(-randomness, randomness)
                : 0.0;

        return progress + stragglerBonus + centerBonus + noise;
    }
}