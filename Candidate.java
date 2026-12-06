import java.io.Serializable;

public class Candidate implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int id;
    private final String name;
    private final String partyName; // "Independent" for no party
    private final String constituency;
    private long votes;

    public Candidate(int id, String name, String partyName, String constituency) {
        this.id = id;
        this.name = name;
        this.partyName = partyName;
        this.constituency = constituency;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getPartyName() { return partyName; }
    public String getConstituency() { return constituency; }
    public long getVotes() { return votes; }
    public void addVote() { votes++; }

    @Override
    public String toString() {
        return name + " - " + partyName;
    }
}
