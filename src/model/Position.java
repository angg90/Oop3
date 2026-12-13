package model;

public record Position(int q, int r) {

    public static final int[][] DIRECTIONS = {
            {1, 0}, {1, 1}, {0, 1}, {-1, 0}, {-1, -1}, {0, -1}
    };

    public Position add(Position other) {
        return new Position(q + other.q, r + other.r);
    }

    public Position subtract(Position other) {
        return new Position(q - other.q, r - other.r);
    }

    public Position neighbor(int direction) {
        return new Position(q + DIRECTIONS[direction][0], r + DIRECTIONS[direction][1]);
    }

    public int distanceTo(Position other) {
        int dq = Math.abs(this.q - other.q);
        int dr = Math.abs(this.r - other.r);
        int ds = Math.abs((this.r - this.q) - (other.r - other.q));
        return (dq + dr + ds) / 2;
    }
}