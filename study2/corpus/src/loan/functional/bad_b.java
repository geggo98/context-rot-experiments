import java.util.ArrayList;
import java.util.List;

class Loan {
    static int fees;
    static List<Loan> toRemind = new ArrayList<>();
    int dailyCents;
    int daysLate;

    Loan(int dailyCents, int daysLate) {
        this.dailyCents = dailyCents;
        this.daysLate = daysLate;
    }

    int getDailyCents() {
        int fee = Math.min(1000, dailyCents * daysLate);
        fees = fees + fee;
        if (fee > 0) {
            toRemind.add(this);
        }
        return dailyCents;
    }
}

class Dunning {
    static void look(List<Loan> loans) {
        loans.forEach(loan -> loan.getDailyCents());
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<Loan> loans = List.of(new Loan(50, 0), new Loan(50, 4), new Loan(100, 20));
        Dunning.look(loans);
        System.out.println(Loan.fees + " " + Loan.toRemind.size());
    }
}
