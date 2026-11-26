import java.util.HashMap;
import java.util.Map;

record Loan(String mediumId, String card, int dueDay) {}

interface LoanRepository {
    Loan byMedium(String mediumId);

    void save(Loan loan);
}

class InMemoryLoans implements LoanRepository {
    private final Map<String, Loan> loans = new HashMap<>();

    public Loan byMedium(String mediumId) {
        return loans.get(mediumId);
    }

    public void save(Loan loan) {
        loans.put(loan.mediumId(), loan);
    }
}

class CheckOutMedium {
    private final LoanRepository loans;

    CheckOutMedium(LoanRepository loans) {
        this.loans = loans;
    }

    int checkOut(String mediumId, String card, int today) {
        loans.save(new Loan(mediumId, card, today + 28));
        return loans.byMedium(mediumId).dueDay();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new CheckOutMedium(new InMemoryLoans()).checkOut("b1", "c1", 100));
    }
}
