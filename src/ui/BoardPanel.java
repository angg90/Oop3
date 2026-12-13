package ui;

import model.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BoardPanel extends JPanel {
    private static final double SQRT_3 = Math.sqrt(3.0);

    private final Game game;
    private final Map<Position, Point2D.Double> screenCoords = new HashMap<>();

    private Position selectedPosition;
    private List<Move> availableMoves = List.of();
    private Move hoveredMove;
    private double holeRadius = 15.0;
    private double scale = 36.0;
    private boolean inputLocked = false;

    public BoardPanel(Game game) {
        this.game = game;
        setBackground(new Color(245, 245, 245));
        setPreferredSize(new Dimension(700, 700));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleMouseClick(e.getPoint());
            }
        });

        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                handleMouseHover(e.getPoint());
            }
        });
    }

    public void setInputLocked(boolean locked) {
        this.inputLocked = locked;
        if (locked) {
            clearSelection();
        }
    }

    public void clearSelection() {
        selectedPosition = null;
        availableMoves = List.of();
        hoveredMove = null;
        repaint();
    }

    private Move findMoveTo(Position target) {
        if (target == null) return null;
        return availableMoves.stream()
                .filter(m -> m.to().equals(target))
                .findFirst()
                .orElse(null);
    }

    private void handleMouseClick(Point clickPoint) {
        if (inputLocked || game.getStatus() != GameStatus.IN_PROGRESS) {
            return;
        }

        Position clickedPos = findPositionAt(clickPoint);
        if (clickedPos == null) {
            clearSelection();
            return;
        }

        if (game.getBoard().hasPiece(clickedPos)
                && game.getBoard().getPieceColor(clickedPos) == game.getCurrentPlayer()) {
            selectedPosition = clickedPos;
            availableMoves = game.getValidMoves(clickedPos);
            hoveredMove = null;
            repaint();
            return;
        }

        Move chosenMove = findMoveTo(clickedPos);
        if (chosenMove != null) {
            clearSelection();
            game.makeMove(chosenMove);
        }
    }

    private void handleMouseHover(Point mousePoint) {
        if (inputLocked || selectedPosition == null || availableMoves.isEmpty()) {
            return;
        }
        Move matchingMove = findMoveTo(findPositionAt(mousePoint));
        if (matchingMove != hoveredMove) {
            hoveredMove = matchingMove;
            repaint();
        }
    }

    private Position findPositionAt(Point p) {
        double hitRadius = holeRadius * 1.25;
        return screenCoords.entrySet().stream()
                .filter(entry -> entry.getValue().distance(p) <= hitRadius)
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
    }

    private void recalculateCoordinates() {
        screenCoords.clear();
        double centerX = getWidth() / 2.0;
        double centerY = getHeight() / 2.0;
        this.scale = Math.min(getWidth(), getHeight()) / 16.5;
        this.holeRadius = Math.max(9.0, scale * 0.34);

        for (Position pos : game.getBoard().getValidPositions()) {
            double x = centerX + (2.0 * pos.q() - pos.r()) * 0.5 * scale;
            double y = centerY + pos.r() * (SQRT_3 / 2.0) * scale;
            screenCoords.put(pos, new Point2D.Double(x, y));
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        recalculateCoordinates();

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawBoardBase(g2, getWidth() / 2.0, getHeight() / 2.0);
        drawConnections(g2);
        drawJumpPath(g2);
        drawHolesAndPieces(g2);

        g2.dispose();
    }

    private void drawBoardBase(Graphics2D g2, double centerX, double centerY) {
        double hexRadius = 4.0 * SQRT_3 * scale * 1.12;
        Polygon hex = new Polygon();
        for (int i = 0; i < 6; i++) {
            double angle = -Math.PI / 2.0 + i * (Math.PI / 3.0);
            hex.addPoint(
                    (int) Math.round(centerX + hexRadius * Math.cos(angle)),
                    (int) Math.round(centerY + hexRadius * Math.sin(angle))
            );
        }

        g2.setColor(new Color(224, 198, 155));
        g2.fillPolygon(hex);
        g2.setColor(new Color(175, 145, 100));
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawPolygon(hex);
    }

    private void drawConnections(Graphics2D g2) {
        g2.setColor(new Color(185, 158, 118));
        g2.setStroke(new BasicStroke(1.2f));
        Board board = game.getBoard();

        for (Position pos : board.getValidPositions()) {
            Point2D.Double p1 = screenCoords.get(pos);
            for (Position neighbor : board.getNeighbors(pos)) {
                Point2D.Double p2 = screenCoords.get(neighbor);
                g2.drawLine((int) p1.x, (int) p1.y, (int) p2.x, (int) p2.y);
            }
        }
    }

    private void drawJumpPath(Graphics2D g2) {
        if (hoveredMove == null || hoveredMove.path().size() < 2) {
            return;
        }
        List<Position> path = hoveredMove.path();
        float[] dash = {6f, 5f};
        g2.setStroke(new BasicStroke(3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
        g2.setColor(new Color(46, 160, 85));

        for (int i = 0; i < path.size() - 1; i++) {
            Point2D.Double p1 = screenCoords.get(path.get(i));
            Point2D.Double p2 = screenCoords.get(path.get(i + 1));
            g2.drawLine((int) p1.x, (int) p1.y, (int) p2.x, (int) p2.y);
        }
    }

    private void drawHolesAndPieces(Graphics2D g2) {
        Board board = game.getBoard();

        for (Position pos : board.getValidPositions()) {
            Point2D.Double pt = screenCoords.get(pos);
            int d = (int) (holeRadius * 2);
            int x = (int) (pt.x - holeRadius);
            int y = (int) (pt.y - holeRadius);

            Color holeColor = new Color(135, 102, 65);
            if (board.getTriangle(PlayerColor.BLUE.getHomeTriangle()).contains(pos)) {
                holeColor = new Color(145, 168, 205);
            } else if (board.getTriangle(PlayerColor.RED.getHomeTriangle()).contains(pos)) {
                holeColor = new Color(205, 145, 145);
            }

            g2.setColor(holeColor);
            g2.fillOval(x, y, d, d);

            if (findMoveTo(pos) != null) {
                g2.setColor(new Color(46, 204, 113, 200));
                g2.fillOval(x + 2, y + 2, d - 4, d - 4);
                g2.setColor(new Color(30, 130, 70));
                g2.setStroke(new BasicStroke(2.0f));
                g2.drawOval(x, y, d, d);
            }

            if (board.hasPiece(pos)) {
                drawPiece(g2, pt, board.getPieceColor(pos), pos.equals(selectedPosition));
            }
        }
    }

    private void drawPiece(Graphics2D g2, Point2D.Double center, PlayerColor color, boolean isSelected) {
        double r = holeRadius * 0.95;
        int d = (int) (r * 2);
        int x = (int) (center.x - r);
        int y = (int) (center.y - r);

        g2.setColor(color == PlayerColor.RED ? new Color(214, 48, 49) : new Color(30, 115, 210));
        g2.fillOval(x, y, d, d);

        g2.setColor(isSelected ? new Color(255, 215, 0) : new Color(50, 35, 20));
        g2.setStroke(new BasicStroke(isSelected ? 3.0f : 1.5f));
        g2.drawOval(x, y, d, d);
    }
}