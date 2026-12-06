# Nepal 2083 Voting System (BCA Project)

A console-based voting system in Java that simulates a Nepal-style mixed election:
- FPTP: one candidate per constituency, most votes wins
- PR: party-list vote, Sainte-Lague allocation (110 seats, 3% threshold)

## Requirements
- JDK 17 or newer (check with `java -version`)

## Run
- Windows: double-click `run.bat`
- Linux/Mac: `bash run.sh`
- Manually: `javac -d out *.java` then `java -cp out Main`

## First use
1. Choose **Admin login** (default password: `admin123`)
2. Option **7** loads demo data (voters V1001-V1012, PIN 1234)
3. Option **4** opens voting; then use **Voter login**
4. Option **5** closes voting; results then become visible

Data is saved automatically to `election.dat`. Delete this file to start a new election.

## Files
| File | Purpose |
|------|---------|
| Main.java | Menus and user interaction |
| Election.java | Voting rules, results, saving |
| Voter.java | Voter record and PIN hashing |
| Candidate.java | Candidate record |
| Party.java | Party record |
