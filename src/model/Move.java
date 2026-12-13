package model;

import java.util.List;

public record Move(Position from, Position to, List<Position> path) {
    public Move(Position from, Position to) {
        this(from, to, List.of(from, to));
    }
}