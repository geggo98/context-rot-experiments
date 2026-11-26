import java.math.BigDecimal;
import java.util.List;

record Money(BigDecimal amount) {
    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    boolean exceeds(Money other) {
        return amount.compareTo(other.amount) > 0;
    }
}

record PolicyNumber(String code) {}

sealed interface ClaimStatus permits Reported, Approved, Rejected {}
record Reported() implements ClaimStatus {}
record Approved() implements ClaimStatus {}
record Rejected() implements ClaimStatus {}

record Damage(String part, Money loss) {}

record Claim(PolicyNumber policy, Money deductible, List<Damage> damages, ClaimStatus status) {
    Money totalLoss() {
        return damages.stream().map(Damage::loss).reduce(new Money(BigDecimal.ZERO), Money::plus);
    }

    boolean isPayable() {
        return status instanceof Approved && totalLoss().exceeds(deductible);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Claim claim = new Claim(new PolicyNumber("p1"), new Money(new BigDecimal("150.00")), List.of(new Damage("glass", new Money(new BigDecimal("400.50"))), new Damage("door", new Money(new BigDecimal("120.25")))), new Approved());
        System.out.printf("%.2f %b%n", claim.totalLoss().amount(), claim.isPayable());
    }
}
