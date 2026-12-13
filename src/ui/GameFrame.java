package ui;

import bot.BotStrategy;
import bot.GameBot;
import model.*;
import tournament.TournamentService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Set;

public class GameFrame extends JFrame implements GameListener {
    private final Game game;
    private final BoardPanel boardPanel;
    private final JLabel statusLabel;
    private final JLabel statsLabel;
    private final JLabel tournamentLabel;
    private final JComboBox<String> modeComboBox;
    private final Timer botTimer;

    private final TournamentService tournament = new TournamentService();
    private boolean tournamentMode = false;

    private BotStrategy redBot;
    private BotStrategy blueBot;

    public GameFrame(Game game) {
        super("Китайские шашки");
        this.game = game;
        this.game.addListener(this);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(245, 245, 245));

        this.botTimer = new Timer(350, e -> executeBotTurnIfNeeded());
        this.botTimer.setRepeats(false);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBorder(new EmptyBorder(10, 18, 10, 18));
        topPanel.setBackground(new Color(45, 52, 54));

        statusLabel = new JLabel();
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 16));

        statsLabel = new JLabel();
        statsLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        statsLabel.setForeground(new Color(223, 230, 233));

        tournamentLabel = new JLabel("", SwingConstants.CENTER);
        tournamentLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        tournamentLabel.setForeground(new Color(253, 203, 110));
        tournamentLabel.setBorder(new EmptyBorder(6, 0, 0, 0));
        tournamentLabel.setVisible(false);

        topPanel.add(statusLabel, BorderLayout.WEST);
        topPanel.add(statsLabel, BorderLayout.EAST);
        topPanel.add(tournamentLabel, BorderLayout.SOUTH);
        add(topPanel, BorderLayout.NORTH);

        boardPanel = new BoardPanel(game);
        add(boardPanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(new Color(245, 245, 245));
        bottomPanel.setBorder(new EmptyBorder(4, 12, 12, 12));

        JPanel controlsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 4));
        controlsRow.setOpaque(false);

        modeComboBox = new JComboBox<>(new String[]{
                "Человек vs Бот",
                "Человек vs Человек",
                "Турнир: 10 игр",
                "Бот vs Бот"
        });
        modeComboBox.addActionListener(e -> applySelectedMode());

        JButton resetButton = new JButton("Новая игра");
        resetButton.setFocusPainted(false);
        resetButton.addActionListener(e -> handleResetButton());

        controlsRow.add(new JLabel("Режим:"));
        controlsRow.add(modeComboBox);
        controlsRow.add(resetButton);

        bottomPanel.add(controlsRow, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        applySelectedMode();
        pack();
        setLocationRelativeTo(null);
    }

    private void applySelectedMode() {
        botTimer.stop();
        int idx = modeComboBox.getSelectedIndex();
        tournamentMode = (idx == 2);

        redBot = (idx == 3) ? new GameBot(1.5) : null;
        blueBot = (idx == 0) ? new GameBot() : (idx == 3 ? new GameBot(1.5) : null);

        if (tournamentMode) {
            tournament.reset();
            game.reset();
        }

        tournamentLabel.setVisible(tournamentMode);
        syncTurnState();
    }

    private void handleResetButton() {
        if (tournamentMode && tournament.isFinished()) {
            tournament.reset();
        }
        game.reset();
    }

    private BotStrategy getCurrentBot() {
        return game.getCurrentPlayer() == PlayerColor.RED ? redBot : blueBot;
    }

    private void syncTurnState() {
        updateHeader();
        BotStrategy bot = getCurrentBot();
        boardPanel.setInputLocked(bot != null);
        if (game.getStatus() == GameStatus.IN_PROGRESS && bot != null) {
            botTimer.restart();
        }
    }

    private void executeBotTurnIfNeeded() {
        if (game.getStatus() != GameStatus.IN_PROGRESS) return;
        BotStrategy bot = getCurrentBot();
        if (bot != null) {
            bot.chooseMove(game, game.getCurrentPlayer()).ifPresent(game::makeMove);
        }
    }

    private void updateHeader() {
        PlayerColor current = game.getCurrentPlayer();
        if (game.getStatus() == GameStatus.IN_PROGRESS) {
            BotStrategy bot = getCurrentBot();
            String suffix = (bot != null) ? " (" + bot.getName() + ")" : "";
            statusLabel.setText("Ход: " + current.getDisplayName() + suffix);
            statusLabel.setForeground(current == PlayerColor.RED
                    ? new Color(255, 118, 117)
                    : new Color(116, 185, 255));
        }

        statsLabel.setText(String.format(
                "Красные: %d ход. (ост. %d)  |  Синие: %d ход. (ост. %d)",
                game.getMoveCount(PlayerColor.RED), game.getRemainingDistance(PlayerColor.RED),
                game.getMoveCount(PlayerColor.BLUE), game.getRemainingDistance(PlayerColor.BLUE)
        ));

        if (tournamentMode) {
            tournamentLabel.setText(tournament.getShortScore());
        }
    }

    @Override
    public void onMoveMade(PlayerColor player, Move move) {
        boardPanel.repaint();
        updateHeader();
    }

    @Override
    public void onTurnChanged(PlayerColor nextPlayer) {
        syncTurnState();
    }

    @Override
    public void onGameFinished(GameStatus status, Set<PlayerColor> winners) {
        botTimer.stop();
        boardPanel.repaint();

        PlayerColor winner = (status == GameStatus.WIN) ? winners.iterator().next() : null;
        int turns = game.getMoveCount(PlayerColor.RED);

        String roundMessage;
        if (status == GameStatus.DRAW) {
            statusLabel.setText("Ничья!");
            statusLabel.setForeground(new Color(253, 203, 110));
            roundMessage = "Ничья! Оба игрока завели шашки за " + turns + " ходов.";
        } else {
            statusLabel.setText("Победа: " + winner.getDisplayName());
            statusLabel.setForeground(new Color(85, 239, 196));
            roundMessage = "Победили " + winner.getDisplayName() + " за " + game.getMoveCount(winner) + " ходов!";
        }

        if (tournamentMode) {
            tournament.recordGame(status, winner, turns);
            updateHeader();

            if (tournament.isFinished()) {
                JOptionPane.showMessageDialog(
                        this,
                        roundMessage + "\n\n" + tournament.getFinalSummary(),
                        "Турнир из 10 игр завершён",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } else {
                JOptionPane.showMessageDialog(
                        this,
                        roundMessage + "\n" + tournament.getShortScore() + "\nНажмите ОК для старта следующей партии.",
                        "Партия " + tournament.getPlayedGamesCount() + " из " + TournamentService.TOTAL_GAMES,
                        JOptionPane.INFORMATION_MESSAGE
                );
                game.reset();
            }
        } else {
            updateHeader();
            JOptionPane.showMessageDialog(this, roundMessage, "Партия завершена", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    @Override
    public void onGameReset() {
        botTimer.stop();
        boardPanel.clearSelection();
        syncTurnState();
    }
}