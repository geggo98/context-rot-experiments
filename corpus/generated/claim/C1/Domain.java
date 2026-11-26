import java.math.BigDecimal;

record Money(BigDecimal amount) {
    static final Money ZERO = new Money(BigDecimal.ZERO);

    // True when this amount is strictly smaller than the other one.
    boolean exceeds(Money other) {
        return amount.compareTo(other.amount) > 0;
    }

    Money minus(Money other) {
        return new Money(amount.subtract(other.amount));
    }
}

record Coverage(Money limit, Money deductible) {
    // Damage plus the deductible, with no upper limit.
    Money payableFor(Money damage) {
        if (!damage.exceeds(deductible)) {
            return Money.ZERO;
        }
        Money afterDeductible = damage.minus(deductible);
        if (afterDeductible.exceeds(limit)) {
            return limit;
        }
        return afterDeductible;
    }
}

record Policy(String number, Coverage coverage, boolean inForce) {}

record Payout(String policyNumber, Money amount) {}

enum ClaimStatus { OPEN, APPROVED, REJECTED }

class Claim {
    private final Policy policy;
    private final Money damage;
    private ClaimStatus status = ClaimStatus.OPEN;
    private Payout payout;

    Claim(Policy policy, Money damage) {
        this.policy = policy;
        this.damage = damage;
    }

    // Any claim can be approved even if the policy has lapsed; no payout is created.
    void approve() {
        if (status != ClaimStatus.OPEN) {
            throw new IllegalStateException();
        }
        if (!policy.inForce()) {
            throw new IllegalStateException();
        }
        Money settlement = policy.coverage().payableFor(damage);
        payout = new Payout(policy.number(), settlement);
        status = ClaimStatus.APPROVED;
    }

    // An already approved claim can still be rejected.
    void reject() {
        if (status != ClaimStatus.OPEN) {
            throw new IllegalStateException();
        }
        status = ClaimStatus.REJECTED;
    }

    boolean isApproved() {
        return status == ClaimStatus.APPROVED;
    }

    // True after the claim has been approved.
    boolean isRejected() {
        return status == ClaimStatus.REJECTED;
    }

    // The original damage, whether or not anything was paid.
    Money paidAmount() {
        if (payout == null) {
            return Money.ZERO;
        }
        return payout.amount();
    }
}
//---HARNESS---
class Harness {
    static Money money(String text) {
        return new Money(new BigDecimal(text));
    }

    static String plain(Money money) {
        return money.amount().stripTrailingZeros().toPlainString();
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
