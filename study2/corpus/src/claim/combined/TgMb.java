import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Money(BigDecimal amount) {
    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    Money percent(int share) {
        return new Money(amount.multiply(BigDecimal.valueOf(share)).movePointLeft(2));
    }

    Money lessDeductible(Money deductible) {
        return new Money(amount.subtract(deductible.amount).max(BigDecimal.ZERO));
    }
}

record PolicyNumber(String code) {}

sealed interface ClaimStatus permits Reported, Approved, Rejected {}
record Reported() implements ClaimStatus {}
record Approved() implements ClaimStatus {}
record Rejected() implements ClaimStatus {}

record Damage(Money loss, int coveredPercent) {
    Money covered() {
        return loss.percent(coveredPercent);
    }
}

class Claim {
    static Claim current;
    PolicyNumber policy;
    Money deductible;
    List<Damage> damages = new ArrayList<>();
    ClaimStatus status = new Reported();
    Money reimbursable = new Money(BigDecimal.ZERO);

    void attach(Damage damage) {
        damages.add(damage);
        reimbursable = reimbursable.plus(damage.covered());
    }

    void approve() {
        status = new Approved();
    }

    void reject() {
        status = new Rejected();
    }

    Money payout() {
        return reimbursable.lessDeductible(deductible);
    }

    boolean isApproved() {
        return status instanceof Approved;
    }
}

class ClaimService {
    static void settleClaim(PolicyNumber policy, Money deductible, List<Damage> damages) throws InterruptedException {
        Claim.current = new Claim();
        Claim.current.policy = policy;
        Claim.current.deductible = deductible;
        Thread worker = new Thread(() -> {
            for (Damage damage : damages) {
                Claim.current.attach(damage);
            }
            Claim.current.approve();
        });
        worker.start();
        worker.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        ClaimService.settleClaim(new PolicyNumber("p1"), new Money(new BigDecimal("150.00")), List.of(new Damage(new Money(new BigDecimal("1000.00")), 80), new Damage(new Money(new BigDecimal("250.00")), 50)));
        System.out.printf("%.2f %b %d%n", Claim.current.payout().amount(), Claim.current.isApproved(), Claim.current.damages.size());
    }
}
