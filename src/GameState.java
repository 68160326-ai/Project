import java.util.*;

public class GameState {

    // Mode config
    private int     drawCount    = 1;   // cards drawn per turn (1 or 3)
    private boolean hasFreeCells = true; // whether hold slots are enabled

    public void setMode(ModeSelectDialog.Mode mode) {
        if (mode == ModeSelectDialog.Mode.HARD) {
            drawCount = 3; hasFreeCells = false;
        } else if (mode == ModeSelectDialog.Mode.NORMAL) {
            drawCount = 1; hasFreeCells = false;
        } else { // EASY
            drawCount = 1; hasFreeCells = true;
        }
    }

    public int     getDrawCount()  { return drawCount; }
    public boolean hasFreeCells()  { return hasFreeCells; }

    private final Deque<Card> stock       = new ArrayDeque<>();
    private final Deque<Card> waste       = new ArrayDeque<>();
    private final List<List<Card>> foundations = new ArrayList<>();
    private final List<List<Card>> tableau     = new ArrayList<>();
    private final Card[] freeCells             = new Card[3];

    private record Snapshot(
            List<Card> stock, List<Card> waste,
            List<List<Card>> foundations,
            List<List<Card>> tableau,
            Card[] freeCells
    ) {}
    private final Deque<Snapshot> undoStack = new ArrayDeque<>();

    private int score = 0;
    private int moves = 0;

    public GameState() {
        for (int i = 0; i < 4; i++) foundations.add(new ArrayList<>());
        for (int i = 0; i < 7; i++) tableau.add(new ArrayList<>());
    }

    // -- Deal
    public void deal() {
        List<Card> deck = new ArrayList<>();
        for (Card.Suit s : Card.Suit.values())
            for (Card.Rank r : Card.Rank.values())
                deck.add(new Card(s, r));
        Collections.shuffle(deck);

        stock.clear(); waste.clear();
        for (var f : foundations) f.clear();
        for (var t : tableau)     t.clear();
        Arrays.fill(freeCells, null);
        undoStack.clear();
        score = 0; moves = 0;

        int idx = 0;
        for (int col = 0; col < 7; col++)
            for (int row = 0; row <= col; row++) {
                Card c = deck.get(idx++);
                c.setFaceUp(row == col);
                tableau.get(col).add(c);
            }
        while (idx < deck.size()) stock.push(deck.get(idx++));
    }

    // -- Snapshot (index 0 = top card)
    /** Serialize Deque to List where [0]=head (top) */
    private List<Card> snapDeque(Deque<Card> d) {
        List<Card> out = new ArrayList<>();
        for (Card c : d) out.add(new Card(c));  // ArrayDeque iterates head->tail
        return out;
    }

    /** Restore Deque from List so that list[0] becomes head again */
    private void restoreDeque(Deque<Card> d, List<Card> list) {
        d.clear();
        // push from tail -> list[0] is pushed last -> ends up at head
        for (int i = list.size() - 1; i >= 0; i--) d.push(list.get(i));
    }

    public void saveSnapshot() {
        List<List<Card>> fCopy = new ArrayList<>();
        for (var f : foundations) {
            List<Card> fc = new ArrayList<>();
            for (Card c : f) fc.add(new Card(c));
            fCopy.add(fc);
        }
        List<List<Card>> tCopy = new ArrayList<>();
        for (var col : tableau) {
            List<Card> cc = new ArrayList<>();
            for (Card c : col) cc.add(new Card(c));
            tCopy.add(cc);
        }
        Card[] fcCopy = new Card[3];
        for (int i = 0; i < 3; i++) fcCopy[i] = freeCells[i] != null ? new Card(freeCells[i]) : null;

        undoStack.push(new Snapshot(snapDeque(stock), snapDeque(waste), fCopy, tCopy, fcCopy));
        if (undoStack.size() > 50) {
            List<Snapshot> tmp = new ArrayList<>(undoStack);
            undoStack.clear();
            for (int i = 0; i < 49; i++) undoStack.add(tmp.get(i));
        }
    }

    public boolean undo() {
        if (undoStack.isEmpty()) return false;
        Snapshot snap = undoStack.pop();
        restoreDeque(stock, snap.stock());
        restoreDeque(waste, snap.waste());
        for (int i = 0; i < 4; i++) { foundations.get(i).clear(); foundations.get(i).addAll(snap.foundations().get(i)); }
        for (int i = 0; i < 7; i++) { tableau.get(i).clear();     tableau.get(i).addAll(snap.tableau().get(i)); }
        for (int i = 0; i < 3; i++) freeCells[i] = snap.freeCells()[i] != null ? new Card(snap.freeCells()[i]) : null;
        score = Math.max(0, score - 15);
        return true;
    }

    // -- Draw from stock
    public boolean drawFromStock() {
        if (stock.isEmpty()) {
            if (waste.isEmpty()) return false;
            saveSnapshot();
            // flip waste back to stock preserving order
            List<Card> wList = snapDeque(waste);  // [0]=top of waste
            waste.clear();
            for (int i = wList.size() - 1; i >= 0; i--) {
                wList.get(i).setFaceUp(false);
                stock.push(wList.get(i));
            }
            score = Math.max(0, score - 100);
            moves++;
            return true;
        }
        saveSnapshot();
        int n = Math.min(drawCount, stock.size());
        List<Card> drawn = new ArrayList<>();
        for (int i = 0; i < n; i++) { Card c = stock.pop(); c.setFaceUp(true); drawn.add(c); }
        // drawn[0] = first popped = should sit below the others in the fan
        for (int i = drawn.size() - 1; i >= 0; i--) waste.push(drawn.get(i));
        moves++;
        return true;
    }

    // -- Moves
    public boolean wasteToTableau(int col) {
        if (waste.isEmpty()) return false;
        Card c = waste.peek();
        if (!canPlaceOnTableau(c, col)) return false;
        saveSnapshot(); waste.pop(); tableau.get(col).add(c);
        score += 5; moves++; flipTop(col); return true;
    }

    public boolean wasteToFoundation(int fi) {
        if (waste.isEmpty()) return false;
        Card c = waste.peek();
        if (!canPlaceOnFoundation(c, fi)) return false;
        saveSnapshot(); waste.pop(); foundations.get(fi).add(c);
        score += 10; moves++; return true;
    }

    public boolean tableauToTableau(int from, int cardIdx, int to) {
        List<Card> col = tableau.get(from);
        if (cardIdx < 0 || cardIdx >= col.size()) return false;
        List<Card> moving = col.subList(cardIdx, col.size());
        if (!moving.get(0).isFaceUp() || !canPlaceOnTableau(moving.get(0), to)) return false;
        saveSnapshot();
        List<Card> mv = new ArrayList<>(moving); moving.clear();
        tableau.get(to).addAll(mv);
        flipTop(from); score += 3; moves++; return true;
    }

    public boolean tableauToFoundation(int col, int fi) {
        List<Card> column = tableau.get(col);
        if (column.isEmpty()) return false;
        Card c = column.get(column.size() - 1);
        if (!c.isFaceUp() || !canPlaceOnFoundation(c, fi)) return false;
        saveSnapshot(); column.remove(column.size() - 1); foundations.get(fi).add(c);
        flipTop(col); score += 10; moves++; return true;
    }

    public boolean foundationToTableau(int fi, int toCol) {
        List<Card> f = foundations.get(fi);
        if (f.isEmpty()) return false;
        Card c = f.get(f.size() - 1);
        if (!canPlaceOnTableau(c, toCol)) return false;
        saveSnapshot(); f.remove(f.size() - 1); c.setFaceUp(true);
        tableau.get(toCol).add(c); score = Math.max(0, score - 15); moves++; return true;
    }

    // -- Hold slots (free cells)
    public boolean toFreeCell(int slot, int fromType, int fromCol) {
        if (freeCells[slot] != null) return false;
        Card c = null;
        if (fromType == 0) { if (waste.isEmpty()) return false; c = waste.peek(); }
        else if (fromType == 1) {
            List<Card> col = tableau.get(fromCol);
            if (col.isEmpty()) return false;
            c = col.get(col.size() - 1);
            if (!c.isFaceUp()) return false;
        } else return false;
        saveSnapshot();
        if (fromType == 0) waste.pop();
        else { tableau.get(fromCol).remove(tableau.get(fromCol).size() - 1); flipTop(fromCol); }
        freeCells[slot] = c;
        moves++; return true;
    }

    public boolean freeCellToTableau(int slot, int toCol) {
        Card c = freeCells[slot];
        if (c == null || !canPlaceOnTableau(c, toCol)) return false;
        saveSnapshot(); freeCells[slot] = null; tableau.get(toCol).add(c);
        score += 3; moves++; return true;
    }

    public boolean freeCellToFoundation(int slot, int fi) {
        Card c = freeCells[slot];
        if (c == null || !canPlaceOnFoundation(c, fi)) return false;
        saveSnapshot(); freeCells[slot] = null; foundations.get(fi).add(c);
        score += 10; moves++; return true;
    }

    // -- Rules
    public boolean canPlaceOnTableau(Card card, int col) {
        List<Card> column = tableau.get(col);
        if (column.isEmpty()) return card.getRank() == Card.Rank.KING;
        Card top = column.get(column.size() - 1);
        if (!top.isFaceUp()) return false;
        return top.getValue() == card.getValue() + 1 && top.isRed() != card.isRed();
    }

    public boolean canPlaceOnFoundation(Card card, int fi) {
        List<Card> f = foundations.get(fi);
        if (f.isEmpty()) {
            if (card.getRank() != Card.Rank.ACE) return false;
            for (int i = 0; i < 4; i++) {
                if (i == fi) continue;
                if (!foundations.get(i).isEmpty() && foundations.get(i).get(0).getSuit() == card.getSuit()) return false;
            }
            return true;
        }
        Card top = f.get(f.size() - 1);
        return top.getSuit() == card.getSuit() && top.getValue() == card.getValue() - 1;
    }

    private void flipTop(int col) {
        List<Card> column = tableau.get(col);
        if (!column.isEmpty()) {
            Card top = column.get(column.size() - 1);
            if (!top.isFaceUp()) { top.setFaceUp(true); score += 5; }
        }
    }

    // -- Win / Auto-complete
    public boolean isWon() {
        for (var f : foundations) if (f.size() < 13) return false;
        return true;
    }

    public boolean canAutoComplete() {
        if (!stock.isEmpty() || !waste.isEmpty()) return false;
        for (var col : tableau) for (Card c : col) if (!c.isFaceUp()) return false;
        return true;
    }

    public boolean autoCompleteStep() {
        for (int col = 0; col < 7; col++) {
            List<Card> column = tableau.get(col);
            if (column.isEmpty()) continue;
            Card c = column.get(column.size() - 1);
            for (int f = 0; f < 4; f++) {
                if (canPlaceOnFoundation(c, f)) {
                    column.remove(column.size() - 1); foundations.get(f).add(c);
                    score += 10; moves++; return true;
                }
            }
        }
        for (int slot = 0; slot < 3; slot++) {
            Card c = freeCells[slot];
            if (c == null) continue;
            for (int f = 0; f < 4; f++) {
                if (canPlaceOnFoundation(c, f)) {
                    freeCells[slot] = null; foundations.get(f).add(c);
                    score += 10; moves++; return true;
                }
            }
        }
        return false;
    }

    // -- Getters
    public Deque<Card>    getStock()           { return stock; }
    public Deque<Card>    getWaste()           { return waste; }
    public List<Card>     getFoundation(int i) { return foundations.get(i); }
    public List<Card>     getTableauCol(int i) { return tableau.get(i); }
    public Card           getFreeCell(int i)   { return freeCells[i]; }
    public int            getScore()           { return score; }
    public int            getMoves()           { return moves; }
}