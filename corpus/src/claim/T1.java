import java.math.BigDecimal;

record Coverage(BigDecimal limit, BigDecimal deductible) {
    ⟦s01:type⟧BigDecimal payableFor(BigDecimal damage) {
        if (damage.compareTo(deductible) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal afterDeductible = damage.⟦s02:call⟧subtract(⟦s03:arg⟧deductible);
        if (afterDeductible.⟦s04:cond⟧compareTo(limit) > 0) {
            return ⟦s05:return⟧limit;
        }
        return afterDeductible;
    }
}

record Policy(String number, Coverage coverage, boolean inForce) {}

record Payout(String policyNumber, BigDecimal amount) {}

class Claim {
    private final Policy policy;
    private final BigDecimal damage;
    private String status = "OPEN";
    private Payout payout;

    Claim(Policy policy, BigDecimal damage) {
        this.policy = policy;
        this.damage = damage;
    }

    void approve() {
        if (!status.equals("OPEN")) {
            throw new IllegalStateException();
        }
        if (!policy.⟦s06:cond⟧inForce()) {
            throw new IllegalStateException();
        }
        BigDecimal settlement = policy.coverage().⟦s07:call⟧payableFor(damage);
        payout = new ⟦s08:type⟧Payout(policy.number(), ⟦s09:arg⟧settlement);
        status = "APPROVED"⟦s10:syntax⟧;
    }

    void reject() {
        if (!status.equals("OPEN")) {
            throw new IllegalStateException⟦s11:syntax⟧();
        }
        status = "REJECTED";
    }

    boolean isApproved() {
        return status.equals("APPROVED");
    }

    boolean isRejected() {
        return status.equals("REJECTED");
    }

    BigDecimal paidAmount() {
        if (payout == null) {
            return BigDecimal.ZERO;
        }
        return payout.⟦s12:call⟧amount();
    }
}
//---HARNESS---
class Harness {
    static BigDecimal money(String text) {
        return new BigDecimal(text);
    }

    static String plain(BigDecimal money) {
        return money.stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        Policy active = new Policy("P", new Coverage(money("1000"), money("200")), true);
        Policy lapsed = new Policy("Q", new Coverage(money("1000"), money("200")), false);
        Claim capped = new Claim(active, money("1500"));
        capped.approve();
        System.out.println(capped.isApproved());
        System.out.println(plain(capped.paidAmount()));
        Claim partial = new Claim(active, money("500"));
        partial.approve();
        System.out.println(plain(partial.paidAmount()));
        Claim belowDeductible = new Claim(active, money("100"));
        belowDeductible.approve();
        System.out.println(plain(belowDeductible.paidAmount()));
        Claim declined = new Claim(active, money("700"));
        declined.reject();
        System.out.println(declined.isRejected());
        System.out.println(declined.isApproved());
        System.out.println(plain(declined.paidAmount()));
        boolean rejectAfterApprove = false;
        try {
            capped.reject();
        } catch (IllegalStateException e) {
            rejectAfterApprove = true;
        }
        System.out.println(rejectAfterApprove);
        boolean lapsedRejected = false;
        try {
            new Claim(lapsed, money("500")).approve();
        } catch (IllegalStateException e) {
            lapsedRejected = true;
        }
        System.out.println(lapsedRejected);
    }
}
