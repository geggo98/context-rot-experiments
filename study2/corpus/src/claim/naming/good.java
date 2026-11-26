import java.math.BigDecimal;
import java.util.List;

record Money(BigDecimal amount) {
    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    Money minus(Money other) {
        return new Money(amount.subtract(other.amount));
    }

    Money atMost(Money ceiling) {
        return new Money(amount.min(ceiling.amount));
    }
}

record Damage(String description, Money loss) {}

record Policy(String policyNumber, Money deductible, Money coverageLimit) {
    Money indemnify(Money assessedLoss) {
        return assessedLoss.minus(deductible).atMost(coverageLimit);
    }
}

record Claim(Policy policy, List<Damage> damages) {
    Money payout() {
        Money assessedLoss = new Money(BigDecimal.ZERO);
        for (Damage damage : damages) {
            assessedLoss = assessedLoss.plus(damage.loss());
        }
        return policy.indemnify(assessedLoss);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Policy car = new Policy("p1", new Money(new BigDecimal("150.00")), new Money(new BigDecimal("1000.00")));
        Claim claim = new Claim(car, List.of(new Damage("glass", new Money(new BigDecimal("400.00"))), new Damage("door", new Money(new BigDecimal("950.00")))));
        System.out.println(claim.payout().amount());
    }
}
