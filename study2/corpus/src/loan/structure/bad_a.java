import java.util.HashMap;
import java.util.Map;

class LibrarySystem {
    private final Map<String, Integer> dueDays = new HashMap<>();
    private final Map<String, String> borrowers = new HashMap<>();
    private final Map<String, String> mailAddresses = new HashMap<>();
    private final Map<String, Integer> shelfPositions = new HashMap<>();
    private int printedLabels;

    void enrollMember(String card, String mail) {
        mailAddresses.put(card, mail);
    }

    void shelve(String mediumId, int position) {
        shelfPositions.put(mediumId, position);
    }

    void printLabel(String mediumId) {
        printedLabels = printedLabels + 1;
    }

    int checkOut(String mediumId, String card, int today) {
        borrowers.put(mediumId, card);
        dueDays.put(mediumId, today + 28);
        return dueDays.get(mediumId);
    }

    int labelCount() {
        return printedLabels;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new LibrarySystem().checkOut("b1", "c1", 100));
    }
}
