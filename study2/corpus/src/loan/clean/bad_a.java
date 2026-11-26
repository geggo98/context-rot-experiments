import java.util.List;

record Loan(String medium, int daysLate) {}

class DunningNotice {
    static int amountDue(List<Loan> loans) {
        int days = 0;
        int index = 0;
        while (index < loans.size()) {
            Loan current = loans.get(index);
            int late = current.daysLate();
            int chargeable = late - 3;
            if (chargeable < 0) {
                chargeable = 0;
            }
            days = days + chargeable;
            index = index + 1;
        }
        int fees = days * 25;
        if (fees > 1500) {
            fees = 1500;
        }
        int postage = 0;
        if (fees > 0) {
            postage = 120;
        }
        int result = fees + postage;
        return result;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(DunningNotice.amountDue(List.of(new Loan("a", 10), new Loan("b", 2))) + " " + DunningNotice.amountDue(List.of(new Loan("c", 100))));
    }
}
