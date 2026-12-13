package model;

import java.util.*;
import java.util.stream.Collectors;

public class Board {
    private final Set<Position> validPositions = new HashSet<>();
    private final Map<Position, Set<Position>> neighbors = new HashMap<>();
    private final Map<Integer, Set<Position>> triangles = new HashMap<>();
    private final Map<Position, PlayerColor> pieces = new HashMap<>();

    public Board() {
        buildStandardBoard();
    }

    private void buildStandardBoard() {
        for (int q = -4; q <= 4; q++) {
            for (int r = -4; r <= 4; r++) {
                if (Math.abs(q - r) <= 4) {
                    validPositions.add(new Position(q, r));
                }
            }
        }

        for (int i = 0; i < 6; i++) {
            Set<Position> triangle = generateTriangle(i);
            validPositions.addAll(triangle);
            triangles.put(i, Collections.unmodifiableSet(triangle));
        }

        for (Position pos : validPositions) {
            Set<Position> posNeighbors = new HashSet<>();
            for (int dir = 0; dir < 6; dir++) {
                Position neighbor = pos.neighbor(dir);
                if (validPositions.contains(neighbor)) {
                    posNeighbors.add(neighbor);
                }
            }
            neighbors.put(pos, Collections.unmodifiableSet(posNeighbors));
        }
    }

    private Set<Position> generateTriangle(int rayIndex) {
        Set<Position> positions = new HashSet<>();
        for (int k = 0; k < 4; k++) {
            for (int r = 1 + k; r <= 4; r++) {
                int curQ = 5 + k;
                int curR = r;
                for (int step = 0; step < rayIndex; step++) {
                    int nextQ = curQ - curR;
                    curR = curQ;
                    curQ = nextQ;
                }
                positions.add(new Position(curQ, curR));
            }
        }
        return positions;
    }

    public void clearPieces() {
        pieces.clear();
    }

    public boolean isValidPosition(Position pos) {
        return validPositions.contains(pos);
    }

    public Set<Position> getNeighbors(Position pos) {
        return neighbors.getOrDefault(pos, Set.of());
    }

    public boolean hasPiece(Position pos) {
        return pieces.containsKey(pos);
    }

    public PlayerColor getPieceColor(Position pos) {
        return pieces.get(pos);
    }

    public Set<Position> getTriangle(int index) {
        return triangles.get(index);
    }

    public void placePiece(Position pos, PlayerColor color) {
        if (!isValidPosition(pos)) throw new IllegalArgumentException("Невалидная позиция: " + pos);
        if (hasPiece(pos)) throw new IllegalArgumentException("Позиция занята: " + pos);
        pieces.put(pos, color);
    }

    public void movePiece(Position from, Position to) {
        if (!hasPiece(from)) throw new IllegalArgumentException("Нет шашки: " + from);
        if (hasPiece(to)) throw new IllegalArgumentException("Цель занята: " + to);
        pieces.put(to, pieces.remove(from));
    }

    public Set<Position> getPiecesByColor(PlayerColor color) {
        return pieces.entrySet().stream()
                .filter(entry -> entry.getValue() == color)
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }

    public Set<Position> getValidPositions() {
        return Collections.unmodifiableSet(validPositions);
    }
}