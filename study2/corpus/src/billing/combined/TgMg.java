import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

record Subscription(String id, Tariff tariff, Discount discount, List<Invoice> invoices, SubscriptionStatus status) {
    Subscription {
        invoices = List.copyOf(invoices);
    }

    static Subscription trial(String id, Tariff tariff, Discount discount) {
        return new Subscription(id, tariff, discount, List.of(), new Trial());
    }

    Subscription activate() {
        return new Subscription(id, tariff, discount, invoices, new Active());
    }

    Subscription suspend() {
        return new Subscription(id, tariff, discount, invoices, new Suspended());
    }

    Subscription bill(BillingPeriod period) {
        List<Invoice> extended = new ArrayList<>(invoices);
        extended.add(new Invoice(period, discount.applyTo(tariff.feeFor(period))));
        return new Subscription(id, tariff, discount, extended, status);
    }

    Money billed() {
        return invoices.stream().map(Invoice::due).reduce(new Money(BigDecimal.ZERO), Money::plus);
    }

    boolean isActive() {
        return status instanceof Active;
    }
}

record Money(BigDecimal amount) {
    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    Money prorated(int part, int whole) {
        return new Money(amount.multiply(BigDecimal.valueOf(part)).divide(BigDecimal.valueOf(whole), 2, RoundingMode.HALF_UP));
    }
}

record TariffCode(String code) {}

record Tariff(TariffCode code, Money monthlyFee) {
    Money feeFor(BillingPeriod period) {
        return monthlyFee.prorated(period.activeDays(), period.totalDays());
    }
}

record BillingPeriod(int activeDays, int totalDays) {}

record Discount(int percent) {
    Money applyTo(Money gross) {
        return gross.prorated(100 - percent, 100);
    }
}

record Invoice(BillingPeriod period, Money due) {}

sealed interface SubscriptionStatus permits Trial, Active, Suspended {}
record Trial() implements SubscriptionStatus {}
record Active() implements SubscriptionStatus {}
record Suspended() implements SubscriptionStatus {}

class BillingRun {
    static Subscription renew(String id, Tariff tariff, Discount discount, List<BillingPeriod> periods) {
        Subscription subscription = Subscription.trial(id, tariff, discount).activate();
        for (BillingPeriod period : periods) {
            subscription = subscription.bill(period);
        }
        return subscription;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Tariff basic = new Tariff(new TariffCode("basic"), new Money(new BigDecimal("24.00")));
        Subscription renewed = BillingRun.renew("s1", basic, new Discount(10), List.of(new BillingPeriod(30, 30), new BillingPeriod(15, 30)));
        System.out.printf("%.2f %b %d%n", renewed.billed().amount(), renewed.isActive(), renewed.invoices().size());
    }
}
