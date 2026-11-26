import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Money(BigDecimal amount) {
    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    // Multiplies the amount by the factor.
    Money times(int factor) {
        return new Money(amount.multiply(BigDecimal.valueOf(factor)));
    }
}

record Plan(String code, Money dailyRate) {
    // Daily rate multiplied by the length of the period.
    Money priceFor(BillingPeriod period) {
        return dailyRate.times(period.lengthInDays());
    }
}

record BillingPeriod(int startDay, int endDay) {
    int lengthInDays() {
        return endDay - startDay;
    }

    // The period of equal length that starts when this one ends.
    BillingPeriod next() {
        return new BillingPeriod(endDay, endDay + lengthInDays());
    }
}

record Invoice(BillingPeriod billedPeriod, Money amount) {}

enum SubscriptionStatus { ACTIVE, CANCELLED }

class Subscription {
    private final Plan plan;
    private final List<Invoice> invoices = new ArrayList<>();
    private BillingPeriod currentPeriod;
    private SubscriptionStatus status = SubscriptionStatus.ACTIVE;

    Subscription(Plan plan, BillingPeriod firstPeriod) {
        this.plan = plan;
        this.currentPeriod = firstPeriod;
    }

    BillingPeriod currentPeriod() {
        return currentPeriod;
    }

    private boolean isInvoiced(BillingPeriod period) {
        for (Invoice invoice : invoices) {
            if (invoice.billedPeriod().equals(period)) {
                return true;
            }
        }
        return false;
    }

    // Rejected when cancelled or when the current period already has an invoice.
    Invoice issueInvoice() {
        if (status != SubscriptionStatus.ACTIVE) {
            throw new IllegalStateException();
        }
        if (isInvoiced(currentPeriod)) {
            throw new IllegalStateException();
        }
        Money due = plan.priceFor(currentPeriod);
        Invoice invoice = new Invoice(currentPeriod, due);
        invoices.add(invoice);
        return invoice;
    }

    // Moves an active subscription to the next period.
    void renew() {
        if (status != SubscriptionStatus.ACTIVE) {
            throw new IllegalStateException();
        }
        currentPeriod = currentPeriod.next();
    }

    // Ends the subscription; later renewals are rejected.
    void cancel() {
        status = SubscriptionStatus.CANCELLED;
    }

    boolean isActive() {
        return status == SubscriptionStatus.ACTIVE;
    }

    // Sum over all invoices issued so far.
    Money totalInvoiced() {
        Money total = new Money(BigDecimal.ZERO);
        for (Invoice invoice : invoices) {
            total = total.plus(invoice.amount());
        }
        return total;
    }
}
//---HARNESS---
class Harness {
    static String plain(Money money) {
        return money.amount().stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        Plan plan = new Plan("P", new Money(new BigDecimal("2.50")));
        Subscription subscription = new Subscription(plan, new BillingPeriod(0, 30));
        Invoice firstInvoice = subscription.issueInvoice();
        System.out.println(plain(firstInvoice.amount()));
        boolean duplicateRejected = false;
        try {
            subscription.issueInvoice();
        } catch (IllegalStateException e) {
            duplicateRejected = true;
        }
        System.out.println(duplicateRejected);
        subscription.renew();
        System.out.println(subscription.currentPeriod().startDay());
        System.out.println(subscription.currentPeriod().endDay());
        subscription.issueInvoice();
        System.out.println(plain(subscription.totalInvoiced()));
        System.out.println(subscription.isActive());
        subscription.cancel();
        System.out.println(subscription.isActive());
        boolean renewRejected = false;
        try {
            subscription.renew();
        } catch (IllegalStateException e) {
            renewRejected = true;
        }
        System.out.println(renewRejected);
        boolean invoiceRejected = false;
        try {
            subscription.issueInvoice();
        } catch (IllegalStateException e) {
            invoiceRejected = true;
        }
        System.out.println(invoiceRejected);
    }
}
