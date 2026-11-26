import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

class Subscription {
    static Subscription current;
    String id;
    Tariff tariff;
    Discount discount;
    List<Invoice> invoices = new ArrayList<>();
    SubscriptionStatus status = new Trial();
    Money billed = new Money(BigDecimal.ZERO);

    void activate() {
        status = new Active();
    }

    void suspend() {
        status = new Suspended();
    }

    void bill(BillingPeriod period) {
        Invoice invoice = new Invoice(period, discount.applyTo(tariff.feeFor(period)));
        invoices.add(invoice);
        billed = billed.plus(invoice.due());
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
    static void renew(String id, Tariff tariff, Discount discount, List<BillingPeriod> periods) throws InterruptedException {
        Subscription.current = new Subscription();
        Subscription.current.id = id;
        Subscription.current.tariff = tariff;
        Subscription.current.discount = discount;
        Subscription.current.activate();
        Thread worker = new Thread(() -> {
            for (BillingPeriod period : periods) {
                Subscription.current.bill(period);
            }
        });
        worker.start();
        worker.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        Tariff basic = new Tariff(new TariffCode("basic"), new Money(new BigDecimal("24.00")));
        BillingRun.renew("s1", basic, new Discount(10), List.of(new BillingPeriod(30, 30), new BillingPeriod(15, 30)));
        System.out.printf("%.2f %b %d%n", Subscription.current.billed.amount(), Subscription.current.isActive(), Subscription.current.invoices.size());
    }
}
