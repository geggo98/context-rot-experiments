import java.util.List;

record Loan(String medium, int daysLate) {
    private static final int GRACE_DAYS = 3;

    int chargeableDays() {
        return Math.max(0, daysLate - GRACE_DAYS);
    }
}

class DunningNotice {
    private static final int CENTS_PER_DAY = 25;
    private static final int FEE_CAP_CENTS = 1500;
    private static final int POSTAGE_CENTS = 120;

    static int amountDue(List<Loan> loans) {
        int fees = cappedFees(loans);
        return fees + postage(fees);
    }

    private static int cappedFees(List<Loan> loans) {
        return Math.min(FEE_CAP_CENTS, chargeableDays(loans) * CENTS_PER_DAY);
    }

    private static int chargeableDays(List<Loan> loans) {
        return loans.stream().mapToInt(Loan::chargeableDays).sum();
    }

    private static int postage(int fees) {
        return fees > 0 ? POSTAGE_CENTS : 0;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(DunningNotice.amountDue(List.of(new Loan("a", 10), new Loan("b", 2))) + " " + DunningNotice.amountDue(List.of(new Loan("c", 100))));
    }
}
