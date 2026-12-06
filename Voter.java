import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class Voter implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String voterId;
    private final String name;
    private final int age;
    private final String constituency;
    private final String pinHash;
    private boolean voted;

    public Voter(String voterId, String name, int age, String constituency, String pin) {
        this.voterId = voterId;
        this.name = name;
        this.age = age;
        this.constituency = constituency;
        this.pinHash = hash(pin);
    }

    public static String hash(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean checkPin(String pin) { return pinHash.equals(hash(pin)); }

    public String getVoterId() { return voterId; }
    public String getName() { return name; }
    public int getAge() { return age; }
    public String getConstituency() { return constituency; }
    public boolean hasVoted() { return voted; }
    public void markVoted() { voted = true; }
}
