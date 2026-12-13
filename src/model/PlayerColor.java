package model;

public enum PlayerColor {
    RED("Красные", 1, 4, new Position(-4, -8)),
    BLUE("Синие", 4, 1, new Position(4, 8));

    private final String displayName;
    private final int homeTriangle;
    private final int targetTriangle;
    private final Position targetTip;

    PlayerColor(String displayName, int homeTriangle, int targetTriangle, Position targetTip) {
        this.displayName = displayName;
        this.homeTriangle = homeTriangle;
        this.targetTriangle = targetTriangle;
        this.targetTip = targetTip;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getHomeTriangle() {
        return homeTriangle;
    }

    public int getTargetTriangle() {
        return targetTriangle;
    }

    public Position getTargetTip() {
        return targetTip;
    }
}