import java.io.File;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final File DATA_FILE = new File("election.dat");
    private static final Scanner in = new Scanner(System.in);
    private static Election election;

    public static void main(String[] args) {
        election = Election.load(DATA_FILE);
        System.out.println("=== Nepal 2083 Voting System (simulation) ===");
        while (true) {
            System.out.println("\n1. Voter login\n2. Admin login\n3. View results (after voting closes)\n0. Save & exit");
            switch (ask("Choose: ")) {
                case "1": voterFlow(); break;
                case "2": adminFlow(); break;
                case "3":
                    if (election.isClosed()) System.out.println(election.resultsReport());
                    else System.out.println("Results are hidden until voting is closed.");
                    break;
                case "0": save(); System.out.println("Goodbye."); return;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    // ---------- voter ----------
    private static void voterFlow() {
        if (!election.isOpen()) { System.out.println("Voting is not open right now."); return; }
        String id = ask("Voter ID: ");
        String pin = ask("PIN: ");
        Voter voter = election.login(id, pin);
        if (voter == null) { System.out.println("Invalid voter ID or PIN."); return; }
        if (voter.hasVoted()) { System.out.println("You have already voted."); return; }

        System.out.println("\nWelcome, " + voter.getName() + " (" + voter.getConstituency() + ")");

        // Ballot 1: FPTP
        List<Candidate> list = election.candidatesFor(voter.getConstituency());
        Integer candidateId = null;
        System.out.println("\n-- Ballot 1: Choose your constituency candidate --");
        for (int i = 0; i < list.size(); i++)
            System.out.println((i + 1) + ". " + list.get(i));
        System.out.println("0. Skip this ballot");
        int pick = askInt("Your choice: ", 0, list.size());
        if (pick > 0) candidateId = list.get(pick - 1).getId();

        // Ballot 2: PR
        Party[] parties = election.getParties().toArray(new Party[0]);
        String partyName = null;
        System.out.println("\n-- Ballot 2: Choose a party (proportional) --");
        for (int i = 0; i < parties.length; i++)
            System.out.println((i + 1) + ". " + parties[i]);
        System.out.println("0. Skip this ballot");
        pick = askInt("Your choice: ", 0, parties.length);
        if (pick > 0) partyName = parties[pick - 1].getName();

        if (!ask("Submit ballot? This cannot be changed (yes/no): ").equalsIgnoreCase("yes")) {
            System.out.println("Ballot cancelled. You can log in again to vote.");
            return;
        }
        try {
            election.castBallot(voter, candidateId, partyName);
            save();
            System.out.println("Your vote has been recorded. Thank you!");
        } catch (RuntimeException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ---------- admin ----------
    private static void adminFlow() {
        if (!election.checkAdmin(ask("Admin password: "))) { System.out.println("Wrong password."); return; }
        while (true) {
            System.out.println("\n--- Admin ---  [voting: "
                    + (election.isOpen() ? "OPEN" : election.isClosed() ? "CLOSED" : "NOT STARTED") + "]");
            System.out.println("1. Add party\n2. Add candidate\n3. Register voter\n4. Open voting\n"
                    + "5. Close voting\n6. View results (final only)\n7. Load demo data\n"
                    + "8. Change admin password\n0. Back");
            String c = ask("Choose: ");
            try {
                switch (c) {
                    case "1":
                        election.addParty(ask("Party name: "), ask("Symbol: "));
                        System.out.println("Party added.");
                        break;
                    case "2": {
                        Candidate cand = election.addCandidate(ask("Candidate name: "),
                                ask("Party (blank = Independent): "), ask("Constituency (e.g. Jhapa-1): "));
                        System.out.println("Candidate added: " + cand);
                        break;
                    }
                    case "3":
                        election.registerVoter(ask("Voter ID: "), ask("Name: "),
                                askInt("Age: ", 0, 150), ask("Constituency: "), ask("PIN (4-6 digits): "));
                        System.out.println("Voter registered.");
                        break;
                    case "4": election.openVoting(); System.out.println("Voting is now OPEN."); break;
                    case "5":
                        if (ask("Close voting permanently? (yes/no): ").equalsIgnoreCase("yes")) {
                            election.closeVoting();
                            System.out.println("Voting CLOSED.");
                        }
                        break;
                    case "6":
                        if (election.isClosed()) System.out.println(election.resultsReport());
                        else System.out.println("Results are available only after voting closes.");
                        break;
                    case "7": election.loadDemoData();
                        System.out.println("Demo data loaded: 3 parties, 9 candidates, 12 voters (V1001-V1012, PIN 1234).");
                        break;
                    case "8": election.changeAdminPassword(ask("New password: ")); System.out.println("Password changed."); break;
                    case "0": save(); return;
                    default: System.out.println("Invalid choice.");
                }
                save();
            } catch (RuntimeException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    // ---------- helpers ----------
    private static String ask(String prompt) {
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine().trim() : "";
    }

    private static int askInt(String prompt, int min, int max) {
        while (true) {
            try {
                int v = Integer.parseInt(ask(prompt));
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException ignored) { }
            System.out.println("Enter a number between " + min + " and " + max + ".");
            if (!in.hasNextLine()) return min;
        }
    }

    private static void save() {
        try { election.save(DATA_FILE); }
        catch (Exception e) { System.out.println("Warning: could not save data: " + e.getMessage()); }
    }
}
