import java.io.Serializable;

public class Party implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String name;
    private final String symbol;
    private long prVotes;

    public Party(String name, String symbol) {
        this.name = name;
        this.symbol = symbol;
    }

    public String getName() { return name; }
    public String getSymbol() { return symbol; }
    public long getPrVotes() { return prVotes; }
    public void addPrVote() { prVotes++; }

    @Override
    public String toString() {
        return name + " (" + symbol + ")";
    }
}
