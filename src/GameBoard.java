import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

public class GameBoard extends JPanel {

    private static final int MX        = 18;
    private static final int MY        = 14;
    private static final int COL_GAP   = 86;
    private static final int TAB_Y     = 152;
    private static final int OVERLAP_D = 20;
    private static final int OVERLAP_U = 28;
    private static final int CW        = 72;
    private static final int CH        = 100;
    private static final int ARC       = 10;
    private static final int FC_START_X = MX + 7 * COL_GAP + 28; // x ของ freecell แรก
    private static final int FC_GAP    = 82;

    private static final Color C_RED   = new Color(200, 30, 30);
    private static final Color C_BLACK = new Color(15, 15, 15);
    private static final Color C_WHITE = Color.WHITE;
    private static final Color C_SEL   = new Color(255, 255, 170);
    private static final Color C_EMPTY = new Color(0, 90, 0, 70);
    private static final Color C_BACK1 = new Color(25, 90, 170);
    private static final Color C_BACK2 = new Color(15, 60, 120);
    private static final Color C_DROP  = new Color(100, 220, 100, 120);
    private static final Color C_FC_BG = new Color(8, 8, 8, 220);

    private final GameState state;
    private final SolitaireFrame frame;

    // selType: -1=none  0=waste  1=tableau  2=foundation  3=freecell
    private int selType = -1, selCol = -1, selRow = -1;

    private boolean dragging = false;
    private int dragType = -1, dragCol = -1, dragRow = -1;
    private final List<Card> dragCards = new ArrayList<>();
    private int dragX, dragY, dragOffX, dragOffY;

    private int dropTargetType = -1, dropTargetIdx = -1;

    private Timer autoTimer;

    // ==================================================================
    public GameBoard(GameState state, SolitaireFrame frame) {
        this.state = state;
        this.frame = frame;
        setBackground(new Color(34, 100, 34));
        setPreferredSize(new Dimension(FC_START_X + 3 * FC_GAP + MX, 750));

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { onPress(e); }
            @Override public void mouseDragged(MouseEvent e)  { onDrag(e); }
            @Override public void mouseReleased(MouseEvent e) { onRelease(e); }
            @Override public void mouseClicked(MouseEvent e)  { onClick(e); }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    // ==================================================================
    //  LAYOUT
    // ==================================================================
    private int stockX()        { return MX; }
    private int wasteX()        { return MX + COL_GAP; }
    private int foundX(int fi)  { return MX + (3 + fi) * COL_GAP; }
    private int tabX(int col)   { return MX + col * COL_GAP; }
    private int fcX(int slot)   { return FC_START_X + slot * FC_GAP; }

    private boolean inRect(int mx, int my, int rx, int ry, int rw, int rh) {
        return mx >= rx && mx <= rx + rw && my >= ry && my <= ry + rh;
    }

    private int hitTableau(int mx, int my, int col) {
        List<Card> pile = state.getTableauCol(col);
        if (pile.isEmpty()) return -1;
        int[] ys = tabYs(col);
        for (int row = pile.size() - 1; row >= 0; row--) {
            int h = (row == pile.size() - 1) ? CH : ys[row + 1] - ys[row];
            if (inRect(mx, my, tabX(col), ys[row], CW, h)) return row;
        }
        return -1;
    }

    private int[] tabYs(int col) {
        List<Card> pile = state.getTableauCol(col);
        int[] ys = new int[pile.size()];
        int y = TAB_Y;
        for (int i = 0; i < pile.size(); i++) {
            ys[i] = y;
            if (i < pile.size() - 1) y += pile.get(i).isFaceUp() ? OVERLAP_U : OVERLAP_D;
        }
        return ys;
    }

    // ==================================================================
    //  RESET
    // ==================================================================
    public void resetBoard() {
        dragCards.clear(); dragging = false;
        dragType = -1; dragCol = -1; dragRow = -1;
        dropTargetType = -1; dropTargetIdx = -1;
        clearSel();
        if (autoTimer != null) { autoTimer.stop(); autoTimer = null; }
        repaint();
    }

    // ==================================================================
    //  AUTO-COMPLETE  (เรียกอัตโนมัติ ไม่ต้องกดปุ่ม)
    // ==================================================================
    public void startAutoComplete() {
        if (!state.canAutoComplete()) return;
        if (autoTimer != null) autoTimer.stop();
        autoTimer = new Timer(80, e -> {
            if (state.autoCompleteStep()) {
                refresh();
                if (state.isWon()) { autoTimer.stop(); frame.showWin(); }
            } else autoTimer.stop();
        });
        autoTimer.start();
    }

    // ==================================================================
    //  MOUSE: PRESS
    // ==================================================================
    private void onPress(MouseEvent e) {
        int mx = e.getX(), my = e.getY();

        // Waste
        int wShow = Math.min(3, state.getWaste().size());
        int wWidth = CW + (wShow > 1 ? (wShow - 1) * 16 : 0);
        if (!state.getWaste().isEmpty() && inRect(mx, my, wasteX(), MY, wWidth, CH)) {
            int topX = wasteX() + (wShow - 1) * 16;
            dragCards.clear(); dragCards.add(state.getWaste().peek());
            dragType = 0; dragCol = -1; dragRow = -1;
            dragOffX = mx - topX; dragOffY = my - MY;
            dragX = mx; dragY = my; dragging = true; repaint(); return;
        }

        // Foundation drag
        for (int fi = 0; fi < 4; fi++) {
            if (!inRect(mx, my, foundX(fi), MY, CW, CH)) continue;
            List<Card> f = state.getFoundation(fi);
            if (f.isEmpty()) continue;
            dragCards.clear(); dragCards.add(f.get(f.size()-1));
            dragType = 2; dragCol = fi; dragRow = -1;
            dragOffX = mx - foundX(fi); dragOffY = my - MY;
            dragX = mx; dragY = my; dragging = true; repaint(); return;
        }

        // FreeCell
        for (int slot = 0; slot < 3; slot++) {
            if (state.getFreeCell(slot) != null && inRect(mx, my, fcX(slot), MY, CW, CH)) {
                dragCards.clear(); dragCards.add(state.getFreeCell(slot));
                dragType = 3; dragCol = slot; dragRow = -1;
                dragOffX = mx - fcX(slot); dragOffY = my - MY;
                dragX = mx; dragY = my; dragging = true; repaint(); return;
            }
        }

        // Tableau
        for (int col = 0; col < 7; col++) {
            int row = hitTableau(mx, my, col);
            if (row < 0) continue;
            List<Card> pile = state.getTableauCol(col);
            if (!pile.get(row).isFaceUp()) return;
            dragCards.clear(); dragCards.addAll(pile.subList(row, pile.size()));
            int[] ys = tabYs(col);
            dragOffX = mx - tabX(col); dragOffY = my - ys[row];
            dragType = 1; dragCol = col; dragRow = row;
            dragX = mx; dragY = my; dragging = true; repaint(); return;
        }
    }

    // ==================================================================
    //  MOUSE: DRAG
    // ==================================================================
    private void onDrag(MouseEvent e) {
        if (!dragging) return;
        dragX = e.getX(); dragY = e.getY();
        dropTargetType = -1; dropTargetIdx = -1;
        if (dragCards.isEmpty()) return;
        Card first = dragCards.get(0);

        // Foundation
        if (dragCards.size() == 1)
            for (int fi = 0; fi < 4; fi++)
                if (inRect(dragX, dragY, foundX(fi)-10, MY-10, CW+20, CH+20) && state.canPlaceOnFoundation(first, fi)) {
                    dropTargetType = 2; dropTargetIdx = fi; break;
                }

        // FreeCell
        if (dropTargetType == -1 && dragCards.size() == 1)
            for (int slot = 0; slot < 3; slot++)
                if (state.getFreeCell(slot) == null && inRect(dragX, dragY, fcX(slot)-10, MY-10, CW+20, CH+20)) {
                    dropTargetType = 3; dropTargetIdx = slot; break;
                }

        // Tableau
        if (dropTargetType == -1)
            for (int col = 0; col < 7; col++) {
                if (dragType == 1 && col == dragCol) continue;
                List<Card> pile = state.getTableauCol(col);
                int ty = pile.isEmpty() ? TAB_Y : tabYs(col)[pile.size()-1];
                if (inRect(dragX, dragY, tabX(col)-10, ty-20, CW+20, CH+40) && state.canPlaceOnTableau(first, col)) {
                    dropTargetType = 1; dropTargetIdx = col; break;
                }
            }
        repaint();
    }

    // ==================================================================
    //  MOUSE: RELEASE
    // ==================================================================
    private void onRelease(MouseEvent e) {
        if (!dragging) return;
        dragging = false; dropTargetType = -1; dropTargetIdx = -1;
        int mx = e.getX(), my = e.getY();
        boolean moved = false;

        if (!dragCards.isEmpty()) {
            // -> Foundation (but not back to same slot)
            if (dragCards.size() == 1)
                for (int fi = 0; fi < 4; fi++) {
                    if (!inRect(mx, my, foundX(fi)-14, MY-14, CW+28, CH+28)) continue;
                    if (dragType == 2 && fi == dragCol) continue;
                    boolean ok = dragType == 0 ? state.wasteToFoundation(fi)
                            : dragType == 1 ? state.tableauToFoundation(dragCol, fi)
                            : dragType == 3 ? state.freeCellToFoundation(dragCol, fi) : false;
                    if (ok) { moved = true; break; }
                }

            // -> FreeCell
            if (!moved && dragCards.size() == 1 && dragType != 3 && dragType != 2 && state.hasFreeCells())
                for (int slot = 0; slot < 3; slot++) {
                    if (!inRect(mx, my, fcX(slot)-14, MY-14, CW+28, CH+28)) continue;
                    if (state.toFreeCell(slot, dragType, dragCol)) { moved = true; break; }
                }

            // -> Tableau
            if (!moved)
                for (int col = 0; col < 7; col++) {
                    if (dragType == 1 && col == dragCol) continue;
                    List<Card> pile = state.getTableauCol(col);
                    int ty = pile.isEmpty() ? TAB_Y : tabYs(col)[pile.size()-1];
                    if (!inRect(mx, my, tabX(col)-14, ty-20, CW+28, CH+40)) continue;
                    boolean ok = dragType == 0 ? state.wasteToTableau(col)
                            : dragType == 1 ? state.tableauToTableau(dragCol, dragRow, col)
                            : dragType == 2 ? state.foundationToTableau(dragCol, col)
                            : dragType == 3 ? state.freeCellToTableau(dragCol, col) : false;
                    if (ok) { moved = true; break; }
                }
        }

        dragCards.clear();
        if (moved) { clearSel(); refresh(); checkWin(); } else repaint();
    }

    // ==================================================================
    //  MOUSE: CLICK
    // ==================================================================
    private void onClick(MouseEvent e) {
        if (!dragCards.isEmpty()) return;
        int mx = e.getX(), my = e.getY(), clicks = e.getClickCount();

        // Stock
        if (inRect(mx, my, stockX(), MY, CW, CH)) { clearSel(); state.drawFromStock(); refresh(); return; }

        // Waste
        int wShow = Math.min(3, state.getWaste().size());
        int wWidth = CW + (wShow > 1 ? (wShow-1) * 16 : 0);
        if (!state.getWaste().isEmpty() && inRect(mx, my, wasteX(), MY, wWidth, CH)) {
            if (clicks == 2 && tryWasteToAnyFoundation()) { clearSel(); refresh(); checkWin(); return; }
            if (selType == 0) { clearSel(); repaint(); return; }
            clearSel(); selType = 0; repaint(); return;
        }

        // Foundation
        for (int fi = 0; fi < 4; fi++)
            if (inRect(mx, my, foundX(fi), MY, CW, CH)) {
                boolean ok = selType == 0 ? state.wasteToFoundation(fi)
                        : selType == 1 ? state.tableauToFoundation(selCol, fi)
                        : selType == 3 ? state.freeCellToFoundation(selCol, fi) : false;
                if (ok) { clearSel(); refresh(); checkWin(); } else { clearSel(); repaint(); }
                return;
            }

        // FreeCell
        for (int slot = 0; slot < 3; slot++) {
            if (!inRect(mx, my, fcX(slot), MY, CW, CH)) continue;
            Card fc = state.getFreeCell(slot);
            if (fc == null) {
                boolean ok = selType == 0 ? state.toFreeCell(slot, 0, -1)
                        : selType == 1 ? state.toFreeCell(slot, 1, selCol) : false;
                if (ok) { clearSel(); refresh(); } else { clearSel(); repaint(); }
            } else {
                if (selType == 3 && selCol == slot) clearSel();
                else { clearSel(); selType = 3; selCol = slot; }
                repaint();
            }
            return;
        }

        // Tableau
        for (int col = 0; col < 7; col++) {
            int row = hitTableau(mx, my, col);
            if (row < 0) continue;
            List<Card> pile = state.getTableauCol(col);
            Card card = pile.get(row);
            if (!card.isFaceUp()) { clearSel(); repaint(); return; }

            if (clicks == 2 && row == pile.size() - 1)
                for (int fi = 0; fi < 4; fi++)
                    if (state.tableauToFoundation(col, fi)) { clearSel(); refresh(); checkWin(); return; }

            if (selType == -1) { selType = 1; selCol = col; selRow = row; repaint(); return; }

            boolean moved = false;
            if      (selType == 0) moved = state.wasteToTableau(col);
            else if (selType == 3) moved = state.freeCellToTableau(selCol, col);
            else if (selType == 1 && selCol != col) moved = state.tableauToTableau(selCol, selRow, col);
            else if (selType == 1 && selCol == col) { clearSel(); selType = 1; selCol = col; selRow = row; repaint(); return; }

            if (moved) { clearSel(); refresh(); checkWin(); }
            else       { clearSel(); selType = 1; selCol = col; selRow = row; repaint(); }
            return;
        }

        // Empty tableau
        if (selType != -1)
            for (int col = 0; col < 7; col++) {
                if (!state.getTableauCol(col).isEmpty() || !inRect(mx, my, tabX(col), TAB_Y, CW, CH)) continue;
                boolean moved = selType == 0 ? state.wasteToTableau(col)
                        : selType == 1 ? state.tableauToTableau(selCol, selRow, col)
                        : selType == 3 ? state.freeCellToTableau(selCol, col) : false;
                if (moved) { clearSel(); refresh(); checkWin(); return; }
            }

        clearSel(); repaint();
    }

    // ==================================================================
    //  HELPERS
    // ==================================================================
    private boolean tryWasteToAnyFoundation() {
        for (int fi = 0; fi < 4; fi++) if (state.wasteToFoundation(fi)) return true;
        return false;
    }

    /** checkWin: auto-complete อัตโนมัติทันที ไม่มี dialog */
    private void checkWin() {
        if (state.isWon()) { frame.showWin(); return; }
        if (state.canAutoComplete()) startAutoComplete();
    }

    private void refresh() { frame.updateStats(); repaint(); }
    private void clearSel() { selType = -1; selCol = -1; selRow = -1; }

    // ==================================================================
    //  PAINT
    // ==================================================================
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        drawStock(g2); drawWaste(g2); drawFoundations(g2);
        if (state.hasFreeCells()) drawFreeCells(g2);
        drawTableau(g2);
        drawDropHighlight(g2);
        if (dragging) drawDragGhost(g2);
        g2.dispose();
    }

    private void drawStock(Graphics2D g2) {
        int x = stockX();
        if (state.getStock().isEmpty()) {
            drawEmptySlot(g2, x, MY);
            g2.setColor(new Color(255,255,255,110));
            drawCenteredText(g2, "↺", new Font("Serif", Font.BOLD, 30), x, MY);
        } else {
            drawCardBack(g2, x, MY);
            g2.setColor(new Color(255,255,255,180));
            g2.setFont(new Font("Tahoma", Font.BOLD, 10));
            g2.drawString(state.getStock().size()+"", x+4, MY+CH+13);
        }
    }

    private void drawWaste(Graphics2D g2) {
        // ไม่แสดง empty slot เมื่อ waste ว่าง
        if (state.getWaste().isEmpty()) return;
        List<Card> wList = new ArrayList<>(state.getWaste());
        int show = Math.min(3, wList.size());
        boolean topDragged = dragging && dragType == 0;
        for (int i = show - 1; i >= 0; i--) {
            boolean isTop = (i == 0);
            if (isTop && topDragged) continue;
            drawCard(g2, wList.get(i), wasteX() + i * 16, MY, isTop && selType == 0, false);
        }
    }

    private void drawFoundations(Graphics2D g2) {
        for (int fi = 0; fi < 4; fi++) {
            int x = foundX(fi);
            drawEmptySlot(g2, x, MY);
            List<Card> f = state.getFoundation(fi);
            if (f.isEmpty()) continue;
            boolean isDragged = dragging && dragType == 2 && dragCol == fi;
            if (isDragged) {
                // show the card underneath (size-2), or empty slot if only one card
                if (f.size() >= 2) drawCard(g2, f.get(f.size()-2), x, MY, false, false);
            } else {
                drawCard(g2, f.get(f.size()-1), x, MY, false, false);
            }
        }
    }

    private void drawFreeCells(Graphics2D g2) {
        for (int slot = 0; slot < 3; slot++) {
            int x = fcX(slot);
            // กรอบดำ
            g2.setColor(C_FC_BG); g2.fillRoundRect(x, MY, CW, CH, ARC, ARC);
            g2.setColor(new Color(70,70,70)); g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(x, MY, CW, CH, ARC, ARC); g2.setStroke(new BasicStroke(1f));

            Card c = state.getFreeCell(slot);
            if (c == null) {
                g2.setColor(new Color(255,255,255,100));
                g2.setFont(new Font("Tahoma", Font.PLAIN, 10));
                FontMetrics fm = g2.getFontMetrics();
                String lbl = "พัก";
                g2.drawString(lbl, x + (CW - fm.stringWidth(lbl))/2, MY + CH/2 + 4);
            } else {
                boolean sel = selType == 3 && selCol == slot;
                boolean isDragged = dragging && dragType == 3 && dragCol == slot;
                if (!isDragged) drawCard(g2, c, x, MY, sel, false);
            }
        }
        // Label "ที่พักไพ่"
        g2.setColor(new Color(255,255,220,180));
        g2.setFont(new Font("Tahoma", Font.BOLD, 11));
        FontMetrics fm = g2.getFontMetrics();
        String hdr = "ที่พักไพ่";
        int totalW = 3 * FC_GAP - (FC_GAP - CW);
        g2.drawString(hdr, fcX(0) + (totalW - fm.stringWidth(hdr))/2, MY - 4);
    }

    private void drawTableau(Graphics2D g2) {
        for (int col = 0; col < 7; col++) {
            int x = tabX(col);
            List<Card> pile = state.getTableauCol(col);
            if (pile.isEmpty()) { drawEmptySlot(g2, x, TAB_Y); continue; }
            int[] ys = tabYs(col);
            int hideFrom = (dragging && dragType == 1 && dragCol == col) ? dragRow : pile.size();
            for (int row = 0; row < pile.size(); row++) {
                if (row >= hideFrom) continue;
                boolean sel = selType == 1 && selCol == col && selRow >= 0 && row >= selRow;
                drawCard(g2, pile.get(row), x, ys[row], sel, false);
            }
        }
    }

    private void drawDropHighlight(Graphics2D g2) {
        int x = -1, y = -1;
        if (dropTargetType == 1) {
            x = tabX(dropTargetIdx);
            List<Card> pile = state.getTableauCol(dropTargetIdx);
            y = pile.isEmpty() ? TAB_Y : tabYs(dropTargetIdx)[pile.size()-1];
        } else if (dropTargetType == 2) { x = foundX(dropTargetIdx); y = MY; }
        else if (dropTargetType == 3) { x = fcX(dropTargetIdx); y = MY; }
        if (x >= 0) {
            g2.setColor(C_DROP); g2.fillRoundRect(x, y, CW, CH, ARC, ARC);
            g2.setColor(new Color(80,200,80)); g2.setStroke(new BasicStroke(2.5f));
            g2.drawRoundRect(x, y, CW, CH, ARC, ARC); g2.setStroke(new BasicStroke(1f));
        }
    }

    private void drawDragGhost(Graphics2D g2) {
        int gx = dragX - dragOffX, gy = dragY - dragOffY;
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.82f));
        for (int i = 0; i < dragCards.size(); i++)
            drawCard(g2, dragCards.get(i), gx, gy + i * OVERLAP_U, false, false);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f));
    }

    private void drawCard(Graphics2D g2, Card card, int x, int y, boolean sel, boolean hint) {
        g2.setColor(new Color(0,0,0,40)); g2.fillRoundRect(x+3, y+3, CW, CH, ARC, ARC);
        if (!card.isFaceUp()) { drawFaceDown(g2, x, y); return; }
        g2.setColor(sel ? C_SEL : C_WHITE); g2.fillRoundRect(x, y, CW, CH, ARC, ARC);
        g2.setColor(sel ? new Color(210,150,0) : new Color(155,155,155));
        g2.setStroke(new BasicStroke(sel ? 2.5f : 1f));
        g2.drawRoundRect(x, y, CW, CH, ARC, ARC); g2.setStroke(new BasicStroke(1f));

        Color tc = card.isRed() ? C_RED : C_BLACK;
        String rank = card.getRankDisplay();
        String sym  = card.getSuitSymbol();
        int val = card.getValue();

        // -- Top-left rank only (no small suit symbol below)
        g2.setColor(tc);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 13));
        g2.drawString(rank, x+5, y+16);

        // -- Bottom-right rank (rotated 180)
        Graphics2D gr = (Graphics2D) g2.create();
        gr.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gr.translate(x + CW - 5, y + CH - 18);
        gr.rotate(Math.PI);
        gr.setColor(tc);
        gr.setFont(new Font("Segoe UI", Font.BOLD, 13));
        gr.drawString(rank, 0, 0);
        gr.dispose();

        // -- Center content
        if (val >= 11) {
            // J / Q / K: big letter in center
            String letter = rank;
            g2.setFont(new Font("Serif", Font.BOLD, 42));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(tc);
            g2.drawString(letter, x + (CW - fm.stringWidth(letter))/2,
                    y + (CH + fm.getAscent() - fm.getDescent())/2 - 2);
        } else if (val == 1) {
            // Ace: one large symbol in center
            g2.setFont(new Font("Serif", Font.PLAIN, 44));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(tc);
            g2.drawString(sym, x + (CW - fm.stringWidth(sym))/2,
                    y + (CH + fm.getAscent() - fm.getDescent())/2 - 2);
        } else {
            // 2-10: draw pips in a grid
            drawPips(g2, tc, sym, val, x, y);
        }
    }

    /** Draw suit symbols arranged by pip count (2–10) */
    private void drawPips(Graphics2D g2, Color tc, String sym, int val, int cx, int cy) {
        g2.setFont(new Font("Serif", Font.PLAIN, 16));
        FontMetrics fm = g2.getFontMetrics();
        int sw = fm.stringWidth(sym);

        // tighter area: less top/bottom padding, narrower column spread
        int padT = 31, padB = 33;
        int innerH = CH - padT - padB;
        int innerW = CW - 30;
        int lx = cx + 14, ty = cy + padT;

        float[][] pos = pipPositions(val);
        for (float[] p : pos) {
            int px = lx + Math.round(p[0] * innerW) - sw/2;
            int py = ty + Math.round(p[1] * innerH);
            if (p[2] == 1) {
                Graphics2D gf = (Graphics2D) g2.create();
                gf.translate(px + sw, py);
                gf.rotate(Math.PI);
                gf.setColor(tc);
                gf.setFont(new Font("Serif", Font.PLAIN, 16));
                gf.drawString(sym, 0, 0);
                gf.dispose();
            } else {
                g2.setColor(tc);
                g2.drawString(sym, px, py);
            }
        }
    }

    /** Returns pip positions {xFrac, yFrac, flipped} for values 2-10 */
    private float[][] pipPositions(int val) {
        // xFrac: 0=left col, 0.5=center col, 1=right col
        // yFrac: 0=top, 0.5=middle, 1=bottom
        // flipped: 1=upside-down, 0=normal
        return switch (val) {
            case 2  -> new float[][]{{0.5f,0,0},{0.5f,1,1}};
            case 3  -> new float[][]{{0.5f,0,0},{0.5f,0.5f,0},{0.5f,1,1}};
            case 4  -> new float[][]{{0,0,0},{1,0,0},{0,1,1},{1,1,1}};
            case 5  -> new float[][]{{0,0,0},{1,0,0},{0.5f,0.5f,0},{0,1,1},{1,1,1}};
            case 6  -> new float[][]{{0,0,0},{1,0,0},{0,0.5f,0},{1,0.5f,0},{0,1,1},{1,1,1}};
            case 7  -> new float[][]{{0,0,0},{1,0,0},{0.5f,0.28f,0},{0,0.5f,0},{1,0.5f,0},{0,1,1},{1,1,1}};
            case 8  -> new float[][]{{0,0,0},{1,0,0},{0.5f,0.28f,0},{0,0.5f,0},{1,0.5f,0},{0.5f,0.72f,1},{0,1,1},{1,1,1}};
            case 9  -> new float[][]{{0,0,0},{1,0,0},{0,0.28f,0},{1,0.28f,0},{0.5f,0.5f,0},{0,0.72f,1},{1,0.72f,1},{0,1,1},{1,1,1}};
            case 10 -> new float[][]{{0,0,0},{1,0,0},{0.5f,0.18f,0},{0,0.28f,0},{1,0.28f,0},{0,0.72f,1},{1,0.72f,1},{0.5f,0.82f,1},{0,1,1},{1,1,1}};
            default -> new float[][]{};
        };
    }

    private void drawFaceDown(Graphics2D g2, int x, int y) {
        g2.setColor(C_WHITE); g2.fillRoundRect(x, y, CW, CH, ARC, ARC);
        g2.setColor(C_BACK1); g2.fillRoundRect(x+4, y+4, CW-8, CH-8, 6, 6);
        g2.setColor(C_BACK2);
        for (int i = 0; i < 5; i++) for (int j = 0; j < 7; j++) g2.fillRect(x+6+i*11, y+6+j*12, 7, 8);
        g2.setColor(new Color(90,150,210)); g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(x+4, y+4, CW-8, CH-8, 6, 6); g2.setStroke(new BasicStroke(1f));
        g2.setColor(new Color(150,150,150)); g2.drawRoundRect(x, y, CW, CH, ARC, ARC);
    }

    private void drawCardBack(Graphics2D g2, int x, int y) {
        g2.setColor(new Color(0,0,0,38)); g2.fillRoundRect(x+3, y+3, CW, CH, ARC, ARC);
        drawFaceDown(g2, x, y);
    }

    private void drawEmptySlot(Graphics2D g2, int x, int y) {
        g2.setColor(C_EMPTY); g2.fillRoundRect(x, y, CW, CH, ARC, ARC);
        g2.setColor(new Color(255,255,255,70));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 0, new float[]{5,4}, 0));
        g2.drawRoundRect(x, y, CW, CH, ARC, ARC); g2.setStroke(new BasicStroke(1f));
    }

    private void drawCenteredText(Graphics2D g2, String s, Font f, int x, int y) {
        g2.setFont(f); FontMetrics fm = g2.getFontMetrics();
        g2.drawString(s, x+(CW-fm.stringWidth(s))/2, y+CH/2+fm.getAscent()/3);
    }
}