public class Card {
    public enum Suit { HEARTS, DIAMONDS, CLUBS, SPADES }
    public enum Rank {
        ACE(1), TWO(2), THREE(3), FOUR(4), FIVE(5), SIX(6), SEVEN(7),
        EIGHT(8), NINE(9), TEN(10), JACK(11), QUEEN(12), KING(13);
        private final int value;
        Rank(int v) { this.value = v; }
        public int getValue() { return value; }
    }

    private final Suit suit;
    private final Rank rank;
    private boolean faceUp;

    public Card(Suit suit, Rank rank) {
        this.suit = suit;
        this.rank = rank;
        this.faceUp = false;
    }

    public Card(Card other) {
        this.suit = other.suit;
        this.rank = other.rank;
        this.faceUp = other.faceUp;
    }

    public Suit getSuit()  { return suit; }
    public Rank getRank()  { return rank; }
    public int getValue()  { return rank.getValue(); }
    public boolean isFaceUp() { return faceUp; }
    public void setFaceUp(boolean faceUp) { this.faceUp = faceUp; }

    public boolean isRed() {
        return suit == Suit.HEARTS || suit == Suit.DIAMONDS;
    }

    public String getSuitSymbol() {
        return switch (suit) {
            case HEARTS   -> "♥";
            case DIAMONDS -> "♦";
            case CLUBS    -> "♣";
            case SPADES   -> "♠";
        };
    }

    public String getRankDisplay() {
        return switch (rank) {
            case ACE   -> "A";
            case JACK  -> "J";
            case QUEEN -> "Q";
            case KING  -> "K";
            default    -> String.valueOf(rank.getValue());
        };
    }

    @Override public String toString() { return getRankDisplay() + getSuitSymbol(); }
}