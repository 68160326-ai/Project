import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages best scores, best times, and game history.
 * Data is saved to solitaire_scores.dat in the working directory.
 */
  class ScoreManager implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final String FILE_PATH = "solitaire_scores.dat";
    private static final int MAX_HISTORY = 50;

    // ── Data classes ──────────────────────────────────────────
    public static class BestRecord implements Serializable {
        private static final long serialVersionUID = 1L;
        public int    bestScore = 0;
        public long   bestTime  = Long.MAX_VALUE; // seconds
        public String bestScoreDate = "";
        public String bestTimeDate  = "";
    }

    public static class GameRecord implements Serializable {
        private static final long serialVersionUID = 1L;
        public String mode;
        public boolean won;
        public int    score;
        public long   timeSeconds;
        public int    moves;
        public String date;

        public GameRecord(String mode, boolean won, int score, long timeSeconds, int moves) {
            this.mode        = mode;
            this.won         = won;
            this.score       = score;
            this.timeSeconds = timeSeconds;
            this.moves       = moves;
            this.date        = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        }

        public String timeStr() {
            return String.format("%d:%02d", timeSeconds / 60, timeSeconds % 60);
        }
    }

    // ── Fields ────────────────────────────────────────────────
    private final BestRecord easy   = new BestRecord();
    private final BestRecord normal = new BestRecord();
    private final BestRecord hard   = new BestRecord();
    private final List<GameRecord> history = new ArrayList<>();

    // ── Singleton load/save ───────────────────────────────────
    public static ScoreManager load() {
        File f = new File(FILE_PATH);
        if (f.exists()) {
            try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(f))) {
                return (ScoreManager) in.readObject();
            } catch (Exception ignored) {}
        }
        return new ScoreManager();
    }

    public void save() {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(FILE_PATH))) {
            out.writeObject(this);
        } catch (Exception ignored) {}
    }

    // ── Record a finished game ────────────────────────────────
    /**
     * Returns true if a new best record was set (score or time).
     */
    public boolean recordGame(ModeSelectDialog.Mode mode, boolean won,
                              int score, long timeSeconds, int moves) {
        String modeStr   = modeLabel(mode);
        String dateStr   = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        boolean newBest  = false;

        if (won) {
            BestRecord rec = getBest(mode);
            if (score > rec.bestScore) {
                rec.bestScore     = score;
                rec.bestScoreDate = dateStr;
                newBest = true;
            }
            if (timeSeconds < rec.bestTime) {
                rec.bestTime     = timeSeconds;
                rec.bestTimeDate = dateStr;
                newBest = true;
            }
        }

        // Add to history (newest first)
        history.add(0, new GameRecord(modeStr, won, score, timeSeconds, moves));
        if (history.size() > MAX_HISTORY) history.remove(history.size() - 1);

        save();
        return newBest;
    }

    // ── Getters ───────────────────────────────────────────────
    public BestRecord getBest(ModeSelectDialog.Mode mode) {
        return switch (mode) {
            case EASY   -> easy;
            case NORMAL -> normal;
            case HARD   -> hard;
        };
    }

    public List<GameRecord> getHistory() { return history; }

    public static String modeLabel(ModeSelectDialog.Mode mode) {
        return switch (mode) {
            case EASY   -> "Easy";
            case NORMAL -> "Normal";
            case HARD   -> "Hard";
        };
    }

    public String bestScoreStr(ModeSelectDialog.Mode mode) {
        BestRecord r = getBest(mode);
        return r.bestScore == 0 ? "-" : r.bestScore + " pts  (" + r.bestScoreDate + ")";
    }

    public String bestTimeStr(ModeSelectDialog.Mode mode) {
        BestRecord r = getBest(mode);
        if (r.bestTime == Long.MAX_VALUE) return "-";
        return String.format("%d:%02d", r.bestTime / 60, r.bestTime % 60)
                + "  (" + r.bestTimeDate + ")";
    }
}