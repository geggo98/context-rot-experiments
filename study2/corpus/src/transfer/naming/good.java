import java.math.BigDecimal;
import java.util.List;

record Money(BigDecimal amount) {
    Money plus(Money addend) {
        return new Money(amount.add(addend.amount));
    }

    boolean exceeds(Money threshold) {
        return amount.compareTo(threshold.amount) > 0;
    }
}

record Transfer(String debtorIban, String creditorIban, Money principal) {}

record DailyLimit(String accountIban, Money ceiling, List<Transfer> bookedToday) {
    Money usedToday() {
        Money used = new Money(BigDecimal.ZERO);
        for (Transfer transfer : bookedToday) {
            used = used.plus(transfer.principal());
        }
        return used;
    }

    boolean allows(Transfer candidate) {
        return !usedToday().plus(candidate.principal()).exceeds(ceiling);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Transfer rent = new Transfer("DE01", "DE02", new Money(new BigDecimal("700.00")));
        Transfer car = new Transfer("DE01", "DE03", new Money(new BigDecimal("400.00")));
        DailyLimit limit = new DailyLimit("DE01", new Money(new BigDecimal("1000.00")), List.of(rent));
        System.out.println(limit.usedToday().amount() + " " + limit.allows(car));
    }
}
