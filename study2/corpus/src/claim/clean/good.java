import java.util.List;

record Damage(String part, int cents) {}

class Settlement {
    private static final int DEDUCTIBLE_CENTS = 15000;
    private static final int COVERAGE_LIMIT_CENTS = 200000;

    static int payout(List<Damage> damages) {
        return capped(afterDeductible(totalLoss(damages)));
    }

    private static int totalLoss(List<Damage> damages) {
        return damages.stream().mapToInt(Damage::cents).sum();
    }

    private static int afterDeductible(int loss) {
        return Math.max(0, loss - DEDUCTIBLE_CENTS);
    }

    private static int capped(int reimbursable) {
        return Math.min(reimbursable, COVERAGE_LIMIT_CENTS);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(Settlement.payout(List.of(new Damage("door", 120000), new Damage("roof", 130000))));
    }
}
