package model;

import java.util.Set;

public interface GameListener {
    void onMoveMade(PlayerColor player, Move move);
    void onTurnChanged(PlayerColor nextPlayer);
    void onGameFinished(GameStatus status, Set<PlayerColor> winners);
    void onGameReset();
}