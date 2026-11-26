import java.math.BigDecimal;

record Money(BigDecimal amount) {
    static final Money ZERO = new Money(BigDecimal.ZERO);

    boolean exceeds(Money other) {
        return amount.compareTo(other.amount) > 0;
    }

    Money minus(Money other) {
        return new Money(amount.subtract(other.amount));
    }
}

record Coverage(Money limit, Money deductible) {
    ⟦s01:type⟧Money payableFor(Money damage) {
        if (!damage.exceeds(deductible)) {
            return Money.ZERO;
        }
        Money afterDeductible = damage.⟦s02:call⟧minus(⟦s03:arg⟧deductible);
        if (afterDeductible.⟦s04:cond⟧exceeds(limit)) {
            return ⟦s05:return⟧limit;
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

    void approve() {
        if (status != ClaimStatus.OPEN) {
            throw new IllegalStateException();
        }
        if (!policy.⟦s06:cond⟧inForce()) {
            throw new IllegalStateException();
        }
        Money settlement = policy.coverage().⟦s07:call⟧payableFor(damage);
        payout = new ⟦s08:type⟧Payout(policy.number(), ⟦s09:arg⟧settlement);
        status = ClaimStatus.APPROVED⟦s10:syntax⟧;
    }

    void reject() {
        if (status != ClaimStatus.OPEN) {
            throw new IllegalStateException⟦s11:syntax⟧();
        }
        status = ClaimStatus.REJECTED;
    }

    boolean isApproved() {
        return status == ClaimStatus.APPROVED;
    }

    boolean isRejected() {
        return status == ClaimStatus.REJECTED;
    }

    Money paidAmount() {
        if (payout == null) {
            return Money.ZERO;
        }
        return payout.⟦s12:call⟧amount();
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
