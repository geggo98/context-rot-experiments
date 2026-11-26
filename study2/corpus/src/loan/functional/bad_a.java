import java.util.ArrayList;
import java.util.List;

class Loan {
    int dailyCents;
    int daysLate;

    Loan(int dailyCents, int daysLate) {
        this.dailyCents = dailyCents;
        this.daysLate = daysLate;
    }
}

class Dunning {
    static void compute(List<Loan> loans, int[] feesOut, List<Loan> remindOut) {
        feesOut[0] = 0;
        for (int i = 0; i < loans.size(); i++) {
            Loan loan = loans.get(i);
            int fee = loan.dailyCents * loan.daysLate;
            if (fee > 1000) {
                fee = 1000;
            }
            if (fee > 0) {
                remindOut.add(loan);
            }
            feesOut[0] = feesOut[0] + fee;
        }
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<Loan> loans = List.of(new Loan(50, 0), new Loan(50, 4), new Loan(100, 20));
        int[] fees = new int[1];
        List<Loan> remind = new ArrayList<>();
        Dunning.compute(loans, fees, remind);
        System.out.println(fees[0] + " " + remind.size());
    }
}
