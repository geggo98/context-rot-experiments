import java.util.List;

record Loan(String medium, int daysLate) {}

class DunningNotice {
    static int amountDue(List<Loan> loans, boolean withPostage, boolean noCap, boolean audit) {
        int fees = 0;
        for (Loan l : loans) {
            fees += Math.max(0, l.daysLate() - 3) * 25;
            if (audit) {
                System.err.println("UPDATE loan SET audited=1 WHERE medium=" + l.medium());
            }
        }
        if (noCap) {
            return fees;
        }
        int capped = 0;
        for (Loan l : loans) {
            capped += Math.max(0, l.daysLate() - 3) * 25;
        }
        capped = Math.min(1500, capped);
        if (withPostage && capped > 0) {
            capped += 120;
        }
        return capped;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(DunningNotice.amountDue(List.of(new Loan("a", 10), new Loan("b", 2)), true, false, false) + " " + DunningNotice.amountDue(List.of(new Loan("c", 100)), true, false, false));
    }
}
