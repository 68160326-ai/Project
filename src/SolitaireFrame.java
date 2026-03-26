import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;

public class SolitaireFrame extends JFrame {

    private final GameState    state = new GameState();
    private final ScoreManager scores = ScoreManager.load();
    private GameBoard board;

    private JLabel scoreLabel;
    private JLabel movesLabel;
    private JLabel timerLabel;
    private JLabel statusLabel;
    private JLabel bestLabel;        // shows best score/time in toolbar
    private Timer  clockTimer;
    private long   startTime;

    private ModeSelectDialog.Mode currentMode = ModeSelectDialog.Mode.EASY;

    public SolitaireFrame() {
        setTitle("\u2660 Klondike Solitaire");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(new Color(25, 80, 25));

        buildBoard();
        buildToolbar();
        buildStatusBar();

        pack();
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setMinimumSize(new Dimension(800, 600));

        newGame();
    }

    // ── UI Build ──────────────────────────────────────────────
    private void buildToolbar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(18, 60, 18));
        bar.setBorder(new EmptyBorder(8, 12, 8, 12));

        JLabel title = new JLabel("\u2660\u2665 Solitaire \u2666\u2663");
        title.setFont(new Font("Serif", Font.BOLD, 20));
        title.setForeground(new Color(255, 215, 0));
        bar.add(title, BorderLayout.WEST);

        // Center: current game stats
        JPanel stats = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 0));
        stats.setOpaque(false);
        scoreLabel = statLabel("Score: 0");
        movesLabel = statLabel("Moves: 0");
        timerLabel = statLabel("Time: 0:00");
        bestLabel  = statLabel("Best: -");
        bestLabel.setForeground(new Color(255, 215, 0));
        stats.add(scoreLabel);
        stats.add(movesLabel);
        stats.add(timerLabel);
        stats.add(makeSep());
        stats.add(bestLabel);
        bar.add(stats, BorderLayout.CENTER);

        // Buttons
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        btns.setOpaque(false);
        btns.add(toolBtn("Undo",    new Color(90, 90, 160),  e -> doUndo()));
        btns.add(toolBtn("History", new Color(60, 100, 60),  e -> showHistory()));
        btns.add(toolBtn("New",     new Color(180, 70, 40),  e -> confirmNewGame()));
        bar.add(btns, BorderLayout.EAST);

        add(bar, BorderLayout.NORTH);
    }

    private JLabel makeSep() {
        JLabel sep = new JLabel("|");
        sep.setForeground(new Color(80, 120, 80));
        sep.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        return sep;
    }

    private void buildBoard() {
        board = new GameBoard(state, this);
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setBackground(new Color(34, 100, 34));
        wrapper.add(board);
        JScrollPane scroll = new JScrollPane(wrapper);
        scroll.setBorder(null);
        scroll.setBackground(new Color(34, 100, 34));
        scroll.getViewport().setBackground(new Color(34, 100, 34));
        add(scroll, BorderLayout.CENTER);
    }

    private void buildStatusBar() {
        JPanel sb = new JPanel(new BorderLayout());
        sb.setBackground(new Color(18, 60, 18));
        sb.setBorder(new EmptyBorder(5, 12, 5, 12));
        statusLabel = new JLabel("Click a card to select  •  Double-click to send to Foundation");
        statusLabel.setFont(new Font("Tahoma", Font.PLAIN, 12));
        statusLabel.setForeground(new Color(190, 230, 190));
        sb.add(statusLabel, BorderLayout.WEST);
        add(sb, BorderLayout.SOUTH);
    }

    // ── UI Helpers ────────────────────────────────────────────
    private JLabel statLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lbl.setForeground(Color.WHITE);
        return lbl;
    }

    private JButton toolBtn(String text, Color bg, java.awt.event.ActionListener al) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(95, 28));
        btn.addActionListener(al);
        return btn;
    }

    // ── Game Control ──────────────────────────────────────────
    public void newGame() {
        currentMode = ModeSelectDialog.show(this);
        state.setMode(currentMode);
        state.deal();
        board.resetBoard();
        if (clockTimer != null) clockTimer.stop();
        timerLabel.setText("Time: 0:00");
        startTime = System.currentTimeMillis();
        clockTimer = new Timer(1000, e -> updateTimer());
        clockTimer.start();
        String modeStr = currentMode == ModeSelectDialog.Mode.HARD   ? "[Hard]"
                : currentMode == ModeSelectDialog.Mode.NORMAL ? "[Normal]"
                : "[Easy]";
        setStatus(modeStr + "  Click a card to select  •  Double-click to send to Foundation");
        updateStats();
        updateBestLabel();
    }

    private void confirmNewGame() {
        // Record as a loss/incomplete before starting new
        long elapsed = (System.currentTimeMillis() - startTime) / 1000;
        scores.recordGame(currentMode, false, state.getScore(), elapsed, state.getMoves());

        int r = JOptionPane.showConfirmDialog(this,
                "Start a new game?", "New Game", JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) newGame();
    }

    private void doUndo() {
        if (state.undo()) {
            setStatus("Undid last move");
            updateStats();
            board.repaint();
        } else {
            setStatus("Nothing left to undo");
        }
    }

    private void showHistory() {
        new HistoryDialog(this, scores).setVisible(true);
    }

    // ── Stats ─────────────────────────────────────────────────
    public void updateStats() {
        scoreLabel.setText("Score: " + state.getScore());
        movesLabel.setText("Moves: " + state.getMoves());
    }

    private void updateTimer() {
        long elapsed = (System.currentTimeMillis() - startTime) / 1000;
        timerLabel.setText(String.format("Time: %d:%02d", elapsed / 60, elapsed % 60));
    }

    private void updateBestLabel() {
        ScoreManager.BestRecord rec = scores.getBest(currentMode);
        String mode = ScoreManager.modeLabel(currentMode);
        if (rec.bestScore == 0) {
            bestLabel.setText("Best [" + mode + "]: -");
        } else {
            String timeStr = rec.bestTime == Long.MAX_VALUE ? "-"
                    : String.format("%d:%02d", rec.bestTime / 60, rec.bestTime % 60);
            bestLabel.setText("Best [" + mode + "]: " + rec.bestScore + " pts  /  " + timeStr);
        }
    }

    public void setStatus(String msg) { statusLabel.setText(msg); }

    // ── Win ───────────────────────────────────────────────────
    public void showWin() {
        if (clockTimer != null) clockTimer.stop();
        long elapsed = (System.currentTimeMillis() - startTime) / 1000;
        String timeStr  = String.format("%d:%02d", elapsed / 60, elapsed % 60);
        int finalScore  = state.getScore();

        // Record and check for new best
        boolean newBest = scores.recordGame(currentMode, true, finalScore, elapsed, state.getMoves());
        updateBestLabel();

        String newBestMsg = newBest ? "\nNew best record!" : "";
        setStatus("You win!  Time: " + timeStr + "  |  " + state.getMoves() + " moves  |  " + finalScore + " pts" + (newBest ? "  [NEW BEST!]" : ""));

        Timer delay = new Timer(600, e -> {
            int choice = JOptionPane.showOptionDialog(this,
                    String.format(
                            "Congratulations, you won!%s\n\n" +
                                    "Mode   : %s\n" +
                                    "Time   : %s\n" +
                                    "Moves  : %d\n" +
                                    "Score  : %d pts\n\n" +
                                    "Best Score : %s\n" +
                                    "Best Time  : %s",
                            newBestMsg,
                            ScoreManager.modeLabel(currentMode),
                            timeStr,
                            state.getMoves(),
                            finalScore,
                            scores.bestScoreStr(currentMode),
                            scores.bestTimeStr(currentMode)),
                    newBest ? "You Win!  New Best Record!" : "You Win!",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.INFORMATION_MESSAGE,
                    null,
                    new String[]{"New Game", "Close"},
                    "New Game"
            );
            if (choice == 0) newGame();
        });
        delay.setRepeats(false);
        delay.start();
    }

    // ── Main ──────────────────────────────────────────────────
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) {}
            new SolitaireFrame().setVisible(true);
        });
    }
}