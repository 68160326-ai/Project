import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;

/**
 * Mode selection screen shown at startup and every time New Game is pressed.
 *
 *  EASY   : draw 1 card + 3 hold slots
 *  NORMAL : draw 1 card + no hold slots  (standard Klondike)
 *  HARD   : draw 3 cards + no hold slots
 */
public class ModeSelectDialog extends JDialog {

    public enum Mode { EASY, NORMAL, HARD }

    private Mode chosen = null;

    public ModeSelectDialog(Frame parent) {
        super(parent, "Select Mode", true);
        setResizable(false);
        buildUI();
        pack();
        setLocationRelativeTo(parent);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 20));
        root.setBackground(new Color(18, 60, 18));
        root.setBorder(new EmptyBorder(32, 40, 32, 40));

        JLabel title = new JLabel("\u2660\u2665  Solitaire  \u2666\u2663", SwingConstants.CENTER);
        title.setFont(new Font("Serif", Font.BOLD, 32));
        title.setForeground(new Color(255, 215, 0));
        root.add(title, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(1, 3, 18, 0));
        cards.setOpaque(false);
        cards.add(buildModePanel(Mode.EASY,
                "Easy",
                new String[]{"Draw 1 card per turn", "3 hold slots available", "Great for beginners"},
                new Color(40, 130, 60)));
        cards.add(buildModePanel(Mode.NORMAL,
                "Normal",
                new String[]{"Draw 1 card per turn", "No hold slots", "Standard Klondike"},
                new Color(60, 100, 180)));
        cards.add(buildModePanel(Mode.HARD,
                "Hard",
                new String[]{"Draw 3 cards per turn", "No hold slots", "For experienced players"},
                new Color(160, 50, 50)));
        root.add(cards, BorderLayout.CENTER);

        JLabel hint = new JLabel("Click a card to select a mode", SwingConstants.CENTER);
        hint.setFont(new Font("Tahoma", Font.PLAIN, 12));
        hint.setForeground(new Color(160, 210, 160));
        root.add(hint, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private JPanel buildModePanel(Mode mode, String titleText, String[] lines, Color accent) {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(new Color(28, 80, 28));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(accent, 2, true),
                new EmptyBorder(20, 22, 20, 22)));
        panel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        panel.setPreferredSize(new Dimension(220, 200));

        JLabel lbl = new JLabel(titleText, SwingConstants.CENTER);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 17));
        lbl.setForeground(Color.WHITE);
        panel.add(lbl, BorderLayout.NORTH);

        JPanel desc = new JPanel();
        desc.setLayout(new BoxLayout(desc, BoxLayout.Y_AXIS));
        desc.setOpaque(false);
        for (String line : lines) {
            JLabel l = new JLabel("- " + line);
            l.setFont(new Font("Tahoma", Font.PLAIN, 13));
            l.setForeground(new Color(200, 235, 200));
            l.setAlignmentX(Component.CENTER_ALIGNMENT);
            desc.add(l);
            desc.add(Box.createVerticalStrut(4));
        }
        panel.add(desc, BorderLayout.CENTER);

        JButton btn = new JButton("Select");
        btn.setBackground(accent);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setFocusPainted(false); btn.setBorderPainted(false);
        btn.setPreferredSize(new Dimension(100, 36));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> select(mode));
        panel.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { select(mode); }
            @Override public void mouseEntered(MouseEvent e) { panel.setBackground(new Color(38, 100, 38)); }
            @Override public void mouseExited(MouseEvent e)  { panel.setBackground(new Color(28, 80, 28)); }
        });

        JPanel wrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        wrap.setOpaque(false); wrap.add(btn);
        panel.add(wrap, BorderLayout.SOUTH);
        return panel;
    }

    private void select(Mode mode) { chosen = mode; dispose(); }

    /** Show dialog and return the chosen mode. Cannot be dismissed without selecting. */
    public static Mode show(Frame parent) {
        ModeSelectDialog dlg = new ModeSelectDialog(parent);
        dlg.setVisible(true);
        return dlg.chosen != null ? dlg.chosen : Mode.EASY;
    }
}