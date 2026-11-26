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

record Claim(PolicyNumber policy, Money deductible, List<Damage> damages, ClaimStatus status) {
    Claim {
        damages = List.copyOf(damages);
    }

    static Claim reported(PolicyNumber policy, Money deductible) {
        return new Claim(policy, deductible, List.of(), new Reported());
    }

    Claim attach(Damage damage) {
        List<Damage> extended = new ArrayList<>(damages);
        extended.add(damage);
        return new Claim(policy, deductible, extended, status);
    }

    Claim approve() {
        return new Claim(policy, deductible, damages, new Approved());
    }

    Claim reject() {
        return new Claim(policy, deductible, damages, new Rejected());
    }

    Money payout() {
        return damages.stream().map(Damage::covered).reduce(new Money(BigDecimal.ZERO), Money::plus).lessDeductible(deductible);
    }

    boolean isApproved() {
        return status instanceof Approved;
    }
}

class ClaimService {
    static Claim settleClaim(PolicyNumber policy, Money deductible, List<Damage> damages) {
        Claim claim = Claim.reported(policy, deductible);
        for (Damage damage : damages) {
            claim = claim.attach(damage);
        }
        return claim.approve();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Claim claim = ClaimService.settleClaim(new PolicyNumber("p1"), new Money(new BigDecimal("150.00")), List.of(new Damage(new Money(new BigDecimal("1000.00")), 80), new Damage(new Money(new BigDecimal("250.00")), 50)));
        System.out.printf("%.2f %b %d%n", claim.payout().amount(), claim.isApproved(), claim.damages().size());
    }
}
