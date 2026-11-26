import java.util.HashMap;
import java.util.Map;

class Catalog {
    static Map<String, Object> entries = new HashMap<>();

    static int store(String mediumId, String card, int dueDay) {
        entries.put(mediumId, dueDay);
        Terminal.show(card);
        return Loan.dueDay(mediumId);
    }
}

class Terminal {
    static String screen;

    static void show(String card) {
        screen = card;
        Loan.openLoans = Catalog.entries.size();
    }
}

class Loan {
    static int openLoans;

    static int dueDay(String mediumId) {
        Terminal.screen = mediumId;
        return (Integer) Catalog.entries.get(Terminal.screen);
    }

    static int checkOut(String mediumId, String card, int today) {
        return Catalog.store(mediumId, card, today + 28);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(Loan.checkOut("b1", "c1", 100));
    }
}
