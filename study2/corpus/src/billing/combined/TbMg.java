import java.util.ArrayList;
import java.util.List;

// status: active == true, trial == false, suspended == null
record Subscription(String id, Tariff tariff, Discount discount, List<Invoice> invoices, Boolean status) {
    Subscription {
        invoices = List.copyOf(invoices);
    }

    static Subscription trial(String id, Tariff tariff, Discount discount) {
        return new Subscription(id, tariff, discount, List.of(), Boolean.FALSE);
    }

    Subscription activate() {
        return new Subscription(id, tariff, discount, invoices, Boolean.TRUE);
    }

    Subscription suspend() {
        return new Subscription(id, tariff, discount, invoices, null);
    }

    Subscription bill(BillingPeriod period) {
        List<Invoice> extended = new ArrayList<>(invoices);
        extended.add(new Invoice(period, discount.applyTo(tariff.feeFor(period))));
        return new Subscription(id, tariff, discount, extended, status);
    }

    float billed() {
        return (float) invoices.stream().mapToDouble(Invoice::due).sum();
    }

    Boolean isActive() {
        return status != null && status;
    }
}

record Tariff(int code, double monthlyFee) {
    double feeFor(BillingPeriod period) {
        return monthlyFee * period.activeDays() / period.totalDays();
    }
}

record BillingPeriod(int activeDays, int totalDays) {}

record Discount(int percent) {
    double applyTo(double gross) {
        return gross * (100 - percent) / 100;
    }
}

record Invoice(BillingPeriod period, double due) {}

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
        Subscription renewed = BillingRun.renew("s1", new Tariff(1, 24.00), new Discount(10), List.of(new BillingPeriod(30, 30), new BillingPeriod(15, 30)));
        System.out.printf("%.2f %b %d%n", renewed.billed(), renewed.isActive(), renewed.invoices().size());
    }
}
