import java.io.*;
import java.util.*;

/**
 * Core election logic for a simplified Nepal-style mixed system:
 *  - FPTP: one candidate per constituency, most votes wins.
 *  - PR:   party-list vote, Sainte-Lague seat allocation with a threshold.
 * Each voter casts ONE ballot containing both votes (either can be skipped).
 * Votes are only counted against candidates/parties, never linked to a voter.
 */
public class Election implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final int PR_SEATS = 110;          // PR seats in the House of Representatives
    public static final double PR_THRESHOLD = 3.0;   // % of valid PR votes needed
    public static final int MIN_AGE = 18;

    private final Map<String, Party> parties = new LinkedHashMap<>();
    private final List<Candidate> candidates = new ArrayList<>();
    private final Map<String, Voter> voters = new LinkedHashMap<>();
    private String adminHash = Voter.hash("admin123");
    private boolean open = false;
    private boolean closed = false;
    private int nextCandidateId = 1;
    private long ballotsCast = 0;

    // ---------- status ----------
    public boolean isOpen() { return open; }
    public boolean isClosed() { return closed; }
    public long getBallotsCast() { return ballotsCast; }
    public Collection<Party> getParties() { return parties.values(); }
    public int voterCount() { return voters.size(); }

    // ---------- admin ----------
    public boolean checkAdmin(String password) { return adminHash.equals(Voter.hash(password)); }

    public void changeAdminPassword(String newPassword) {
        if (newPassword.length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters.");
        adminHash = Voter.hash(newPassword);
    }

    private void requireSetupPhase() {
        if (open || closed) throw new IllegalStateException("Setup is locked once voting has opened.");
    }

    public void addParty(String name, String symbol) {
        requireSetupPhase();
        if (name.isBlank()) throw new IllegalArgumentException("Party name cannot be empty.");
        if (parties.containsKey(name.toLowerCase())) throw new IllegalArgumentException("Party already exists.");
        parties.put(name.toLowerCase(), new Party(name, symbol));
    }

    public Candidate addCandidate(String name, String partyName, String constituency) {
        requireSetupPhase();
        if (name.isBlank() || constituency.isBlank()) throw new IllegalArgumentException("Name and constituency are required.");
        String party = "Independent";
        if (!partyName.isBlank() && !partyName.equalsIgnoreCase("independent")) {
            Party p = parties.get(partyName.toLowerCase());
            if (p == null) throw new IllegalArgumentException("Unknown party. Add the party first.");
            party = p.getName();
            for (Candidate c : candidates) {
                if (c.getConstituency().equalsIgnoreCase(constituency) && c.getPartyName().equals(party))
                    throw new IllegalArgumentException(party + " already has a candidate in " + constituency + ".");
            }
        }
        Candidate c = new Candidate(nextCandidateId++, name, party, constituency);
        candidates.add(c);
        return c;
    }

    public void registerVoter(String voterId, String name, int age, String constituency, String pin) {
        if (closed) throw new IllegalStateException("Voting has closed.");
        if (voterId.isBlank() || name.isBlank() || constituency.isBlank()) throw new IllegalArgumentException("All fields are required.");
        if (age < MIN_AGE) throw new IllegalArgumentException("Voter must be at least " + MIN_AGE + " years old.");
        if (!pin.matches("\\d{4,6}")) throw new IllegalArgumentException("PIN must be 4-6 digits.");
        if (voters.containsKey(voterId)) throw new IllegalArgumentException("Voter ID already registered.");
        voters.put(voterId, new Voter(voterId, name, age, constituency, pin));
    }

    public void openVoting() {
        if (closed) throw new IllegalStateException("Voting already closed; it cannot be reopened.");
        if (parties.isEmpty() || candidates.isEmpty()) throw new IllegalStateException("Add parties and candidates first.");
        open = true;
    }

    public void closeVoting() {
        if (!open) throw new IllegalStateException("Voting is not open.");
        open = false;
        closed = true;
    }

    // ---------- voter ----------
    public Voter login(String voterId, String pin) {
        Voter v = voters.get(voterId);
        if (v == null || !v.checkPin(pin)) return null;
        return v;
    }

    public List<Candidate> candidatesFor(String constituency) {
        List<Candidate> list = new ArrayList<>();
        for (Candidate c : candidates)
            if (c.getConstituency().equalsIgnoreCase(constituency)) list.add(c);
        return list;
    }

    /** candidateId or partyName may be null to skip that part of the ballot. */
    public synchronized void castBallot(Voter voter, Integer candidateId, String partyName) {
        if (!open) throw new IllegalStateException("Voting is not open.");
        if (voter.hasVoted()) throw new IllegalStateException("This voter has already voted.");

        Candidate chosen = null;
        if (candidateId != null) {
            for (Candidate c : candidatesFor(voter.getConstituency()))
                if (c.getId() == candidateId) chosen = c;
            if (chosen == null) throw new IllegalArgumentException("Invalid candidate for your constituency.");
        }
        Party party = null;
        if (partyName != null) {
            party = parties.get(partyName.toLowerCase());
            if (party == null) throw new IllegalArgumentException("Invalid party.");
        }
        if (chosen != null) chosen.addVote();
        if (party != null) party.addPrVote();
        voter.markVoted();
        ballotsCast++;
    }

    // ---------- results ----------
    public Map<String, List<Candidate>> byConstituency() {
        Map<String, List<Candidate>> map = new TreeMap<>();
        for (Candidate c : candidates)
            map.computeIfAbsent(c.getConstituency(), k -> new ArrayList<>()).add(c);
        for (List<Candidate> list : map.values())
            list.sort((a, b) -> Long.compare(b.getVotes(), a.getVotes()));
        return map;
    }

    public Map<String, Integer> allocatePrSeats() {
        long total = 0;
        for (Party p : parties.values()) total += p.getPrVotes();
        Map<String, Integer> seats = new LinkedHashMap<>();
        List<Party> eligible = new ArrayList<>();
        for (Party p : parties.values()) {
            seats.put(p.getName(), 0);
            if (total > 0 && p.getPrVotes() * 100.0 / total >= PR_THRESHOLD) eligible.add(p);
        }
        for (int i = 0; i < PR_SEATS && !eligible.isEmpty(); i++) {
            Party best = null;
            double bestQuotient = -1;
            for (Party p : eligible) {
                double q = p.getPrVotes() / (2.0 * seats.get(p.getName()) + 1);
                if (q > bestQuotient) { bestQuotient = q; best = p; }
            }
            seats.merge(best.getName(), 1, Integer::sum);
        }
        return seats;
    }

    public String resultsReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("\n===== FPTP (constituency) RESULTS =====\n");
        Map<String, Integer> fptpSeats = new LinkedHashMap<>();
        for (Map.Entry<String, List<Candidate>> e : byConstituency().entrySet()) {
            sb.append("\n").append(e.getKey()).append("\n");
            List<Candidate> list = e.getValue();
            for (Candidate c : list)
                sb.append(String.format("  %-22s %-22s %6d%n", c.getName(), c.getPartyName(), c.getVotes()));
            long top = list.get(0).getVotes();
            long tied = list.stream().filter(c -> c.getVotes() == top).count();
            if (top == 0) sb.append("  -> No votes cast\n");
            else if (tied > 1) sb.append("  -> TIE - needs re-count / draw per election law\n");
            else {
                sb.append("  -> Winner: ").append(list.get(0).getName()).append("\n");
                fptpSeats.merge(list.get(0).getPartyName(), 1, Integer::sum);
            }
        }
        sb.append("\n===== PR (party list) RESULTS =====\n");
        Map<String, Integer> pr = allocatePrSeats();
        long total = 0;
        for (Party p : parties.values()) total += p.getPrVotes();
        for (Party p : parties.values()) {
            double pct = total == 0 ? 0 : p.getPrVotes() * 100.0 / total;
            sb.append(String.format("  %-24s %6d votes  %5.2f%%  -> %d PR seats%n",
                    p.getName(), p.getPrVotes(), pct, pr.get(p.getName())));
        }
        sb.append("  (threshold ").append(PR_THRESHOLD).append("%, ").append(PR_SEATS).append(" PR seats, Sainte-Lague)\n");

        sb.append("\n===== TOTAL SEATS WON =====\n");
        Set<String> all = new LinkedHashSet<>(pr.keySet());
        all.addAll(fptpSeats.keySet());
        for (String party : all) {
            int f = fptpSeats.getOrDefault(party, 0);
            int p = pr.getOrDefault(party, 0);
            sb.append(String.format("  %-24s FPTP %3d + PR %3d = %3d%n", party, f, p, f + p));
        }
        sb.append("\nBallots cast: ").append(ballotsCast).append(" of ").append(voters.size()).append(" registered voters\n");
        return sb.toString();
    }

    // ---------- demo data ----------
    public void loadDemoData() {
        requireSetupPhase();
        if (!parties.isEmpty()) throw new IllegalStateException("Demo data can only be loaded into an empty election.");
        addParty("Democratic Front", "Sun");
        addParty("People's Alliance", "Tree");
        addParty("National Unity", "Star");
        String[] cons = {"Kathmandu-1", "Jhapa-1", "Chitwan-1"};
        String[] names = {"Aarav Sharma", "Binita Rai", "Chandra Thapa", "Dipesh Karki", "Esha Gurung",
                "Firoz Ansari", "Gita Shrestha", "Hari Adhikari", "Isha Limbu"};
        int n = 0;
        for (String c : cons)
            for (Party p : parties.values())
                addCandidate(names[n++], p.getName(), c);
        for (int i = 0; i < 12; i++)
            registerVoter("V" + (1001 + i), "Demo Voter " + (i + 1), 18 + i, cons[i % 3], "1234");
    }

    // ---------- persistence ----------
    public void save(File file) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(file))) {
            out.writeObject(this);
        }
    }

    public static Election load(File file) {
        if (!file.exists()) return new Election();
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            return (Election) in.readObject();
        } catch (Exception e) {
            System.out.println("Could not read saved data (" + e.getMessage() + "). Starting fresh.");
            return new Election();
        }
    }
}
