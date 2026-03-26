import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.util.List;

/**
 * Dialog showing best scores/times per mode and full game history.
 */
 class HistoryDialog extends JDialog {

    private static final Color BG       = new Color(18, 60, 18);
    private static final Color BG2      = new Color(25, 80, 25);
    private static final Color ACCENT   = new Color(255, 215, 0);
    private static final Color HDR      = new Color(10, 40, 10);
    private static final Color WIN_COL  = new Color(80, 200, 80);
    private static final Color LOSE_COL = new Color(200, 80, 80);

    public HistoryDialog(Frame parent, ScoreManager sm) {
        super(parent, "Records & History", true);
        setBackground(BG);
        buildUI(sm);
        setSize(820, 620);
        setLocationRelativeTo(parent);
        setResizable(true);
    }

    private void buildUI(ScoreManager sm) {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(BG);

        // ── Title bar ──────────────────────────────────────────
        JPanel title = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 10));
        title.setBackground(HDR);
        JLabel lbl = new JLabel("Records & History");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lbl.setForeground(ACCENT);
        title.add(lbl);
        root.add(title, BorderLayout.NORTH);

        // ── Tabs ───────────────────────────────────────────────
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(BG);
        tabs.setForeground(Color.WHITE);
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));

        tabs.addTab("Best Records", buildBestPanel(sm));
        tabs.addTab("Game History", buildHistoryPanel(sm));

        root.add(tabs, BorderLayout.CENTER);

        // ── Close button ───────────────────────────────────────
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        bottom.setBackground(HDR);
        JButton close = styledBtn("Close", new Color(120, 40, 40));
        close.addActionListener(e -> dispose());
        bottom.add(close);
        root.add(bottom, BorderLayout.SOUTH);

        setContentPane(root);
    }

    // ── Best Records tab ──────────────────────────────────────
    private JPanel buildBestPanel(ScoreManager sm) {
        JPanel panel = new JPanel(new GridLayout(3, 1, 0, 12));
        panel.setBackground(BG);
        panel.setBorder(new EmptyBorder(16, 20, 16, 20));

        ModeSelectDialog.Mode[] modes = {
                ModeSelectDialog.Mode.EASY,
                ModeSelectDialog.Mode.NORMAL,
                ModeSelectDialog.Mode.HARD
        };
        Color[] accents = {
                new Color(40, 160, 70),
                new Color(50, 100, 200),
                new Color(180, 50, 50)
        };

        for (int i = 0; i < 3; i++) {
            panel.add(buildModeCard(sm, modes[i], accents[i]));
        }
        return panel;
    }

    private JPanel buildModeCard(ScoreManager sm, ModeSelectDialog.Mode mode, Color accent) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(BG2);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent, 2, true),
                new EmptyBorder(10, 16, 10, 16)
        ));

        JLabel title = new JLabel(ScoreManager.modeLabel(mode));
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(accent);
        card.add(title, BorderLayout.NORTH);

        JPanel info = new JPanel(new GridLayout(2, 2, 20, 4));
        info.setOpaque(false);
        info.setBorder(new EmptyBorder(6, 0, 0, 0));

        info.add(statLabel("Best Score:", Color.WHITE));
        info.add(statLabel(sm.bestScoreStr(mode), ACCENT));
        info.add(statLabel("Best Time:", Color.WHITE));
        info.add(statLabel(sm.bestTimeStr(mode), new Color(100, 220, 255)));

        card.add(info, BorderLayout.CENTER);
        return card;
    }

    // ── History tab ───────────────────────────────────────────
    private JScrollPane buildHistoryPanel(ScoreManager sm) {
        String[] cols = { "#", "Date", "Mode", "Result", "Score", "Time", "Moves" };
        List<ScoreManager.GameRecord> hist = sm.getHistory();

        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        for (int i = 0; i < hist.size(); i++) {
            ScoreManager.GameRecord r = hist.get(i);
            model.addRow(new Object[]{
                    i + 1,
                    r.date,
                    r.mode,
                    r.won ? "Win" : "Loss",
                    r.won ? r.score + " pts" : "-",
                    r.timeStr(),
                    r.moves
            });
        }

        JTable table = new JTable(model);
        table.setBackground(BG2);
        table.setForeground(Color.WHITE);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(26);
        table.setGridColor(new Color(40, 90, 40));
        table.setSelectionBackground(new Color(40, 100, 40));
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));

        // Column widths
        int[] widths = { 40, 130, 70, 60, 90, 70, 70 };
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        // Header style
        JTableHeader header = table.getTableHeader();
        header.setBackground(HDR);
        header.setForeground(ACCENT);
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setReorderingAllowed(false);

        // Color result column
        table.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                                                           boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, focus, row, col);
                boolean win = "Win".equals(val);
                setForeground(win ? WIN_COL : LOSE_COL);
                setFont(new Font("Segoe UI", Font.BOLD, 13));
                setBackground(sel ? new Color(40,100,40) : (row%2==0 ? BG2 : new Color(22,68,22)));
                setHorizontalAlignment(CENTER);
                return this;
            }
        });

        // Alternating row colors
        DefaultTableCellRenderer baseRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object val,
                                                           boolean sel, boolean focus, int row, int col) {
                super.getTableCellRendererComponent(t, val, sel, focus, row, col);
                setForeground(Color.WHITE);
                setBackground(sel ? new Color(40,100,40) : (row%2==0 ? BG2 : new Color(22,68,22)));
                setFont(new Font("Segoe UI", Font.PLAIN, 13));
                return this;
            }
        };
        for (int c : new int[]{0,1,2,4,5,6}) {
            table.getColumnModel().getColumn(c).setCellRenderer(baseRenderer);
        }

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBackground(BG);
        scroll.getViewport().setBackground(BG2);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(40,90,40)));
        return scroll;
    }

    // ── Helpers ───────────────────────────────────────────────
    private JLabel statLabel(String text, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        l.setForeground(color);
        return l;
    }

    private JButton styledBtn(String text, Color bg) {
        JButton btn = new JButton(text);
        btn.setBackground(bg);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(90, 28));
        return btn;
    }
}