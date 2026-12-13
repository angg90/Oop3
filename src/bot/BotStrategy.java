package bot;

import model.Game;
import model.Move;
import model.PlayerColor;

import java.util.Optional;

public interface BotStrategy {
    String getName();
    Optional<Move> chooseMove(Game game, PlayerColor player);
}