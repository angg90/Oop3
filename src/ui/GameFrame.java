package ui;

import bot.BotStrategy;
import bot.GameBot;
import model.*;
import storage.GameJsonStorage;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.nio.file.Path;
import java.util.Set;

public class GameFrame extends JFrame implements GameListener {
    private final Game game;
    private final BoardPanel boardPanel;
    private final JLabel statusLabel;
    private final JLabel statsLabel;
    private final JComboBox<String> modeComboBox;
    private final Timer botTimer;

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

        topPanel.add(statusLabel, BorderLayout.WEST);
        topPanel.add(statsLabel, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        boardPanel = new BoardPanel(game);
        add(boardPanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBackground(new Color(245, 245, 245));
        bottomPanel.setBorder(new EmptyBorder(4, 12, 12, 12));

        JLabel promptLabel = new JLabel("Нажмите на фишку, затем на лунку, куда хотите пойти", SwingConstants.CENTER);
        promptLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        promptLabel.setForeground(new Color(110, 110, 110));
        promptLabel.setBorder(new EmptyBorder(0, 0, 8, 0));

        JPanel controlsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 4));
        controlsRow.setOpaque(false);

        modeComboBox = new JComboBox<>(new String[]{
                "Человек vs Бот",
                "Человек vs Человек",
                "Бот vs Бот"
        });
        modeComboBox.addActionListener(e -> applySelectedMode());

        JButton resetButton = new JButton("Новая игра");
        resetButton.setFocusPainted(false);
        resetButton.addActionListener(e -> game.reset());

        JButton saveButton = new JButton("Сохранить");
        saveButton.setFocusPainted(false);
        saveButton.addActionListener(e -> handleSaveGame());

        JButton loadButton = new JButton("Загрузить");
        loadButton.setFocusPainted(false);
        loadButton.addActionListener(e -> handleLoadGame());

        controlsRow.add(new JLabel("Режим:"));
        controlsRow.add(modeComboBox);
        controlsRow.add(resetButton);
        controlsRow.add(saveButton);
        controlsRow.add(loadButton);

        bottomPanel.add(promptLabel, BorderLayout.NORTH);
        bottomPanel.add(controlsRow, BorderLayout.CENTER);
        add(bottomPanel, BorderLayout.SOUTH);

        applySelectedMode();
        pack();
        setLocationRelativeTo(null);
    }

    private void applySelectedMode() {
        botTimer.stop();
        int idx = modeComboBox.getSelectedIndex();
        redBot = (idx == 2) ? new GameBot(1.5) : null;
        blueBot = (idx == 0) ? new GameBot() : (idx == 2 ? new GameBot(1.5) : null);
        syncTurnState();
    }

    private void handleSaveGame() {
        JFileChooser chooser = createJsonFileChooser();
        chooser.setSelectedFile(new File("chinese_checkers_save.json"));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            Path path = chooser.getSelectedFile().toPath();
            if (!path.toString().endsWith(".json")) {
                path = Path.of(path + ".json");
            }
            try {
                GameJsonStorage.save(game, path);
                JOptionPane.showMessageDialog(this, "Партия сохранена в JSON.", "Сохранение", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Ошибка сохранения: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void handleLoadGame() {
        botTimer.stop();
        JFileChooser chooser = createJsonFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                GameJsonStorage.load(game, chooser.getSelectedFile().toPath());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Ошибка загрузки: " + ex.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
                syncTurnState();
            }
        } else {
            syncTurnState();
        }
    }

    private JFileChooser createJsonFileChooser() {
        JFileChooser chooser = new JFileChooser(".");
        chooser.setFileFilter(new FileNameExtensionFilter("JSON файлы (*.json)", "json"));
        return chooser;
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
        } else if (game.getStatus() == GameStatus.DRAW) {
            statusLabel.setText("Ничья!");
            statusLabel.setForeground(new Color(253, 203, 110));
        }

        statsLabel.setText(String.format(
                "Красные: %d ход. (ост. %d)  |  Синие: %d ход. (ост. %d)",
                game.getMoveCount(PlayerColor.RED), game.getRemainingDistance(PlayerColor.RED),
                game.getMoveCount(PlayerColor.BLUE), game.getRemainingDistance(PlayerColor.BLUE)
        ));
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
        updateHeader();

        String message;
        if (status == GameStatus.DRAW) {
            message = "Ничья! Оба игрока завели все шашки за " + game.getMoveCount(PlayerColor.RED) + " ходов.";
        } else {
            PlayerColor winner = winners.iterator().next();
            statusLabel.setText("Победа: " + winner.getDisplayName());
            statusLabel.setForeground(new Color(85, 239, 196));
            message = "Победили " + winner.getDisplayName() + " за " + game.getMoveCount(winner) + " ходов!";
        }

        JOptionPane.showMessageDialog(this, message, "Партия завершена", JOptionPane.INFORMATION_MESSAGE);
    }

    @Override
    public void onGameReset() {
        botTimer.stop();
        boardPanel.clearSelection();
        syncTurnState();
    }
}