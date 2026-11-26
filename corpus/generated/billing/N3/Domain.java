import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Money(BigDecimal amount) {
    Money plus(Money increment) {
        return new Money(amount.add(increment.amount));
    }

    Money times(int dayCount) {
        return new Money(amount.multiply(BigDecimal.valueOf(dayCount)));
    }
}

record Plan(String code, Money dailyRate) {
    Money priceFor(BillingPeriod term) {
        return dailyRate.times(term.lengthInDays());
    }
}

record BillingPeriod(int startDay, int endDay) {
    int lengthInDays() {
        return endDay - startDay;
    }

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

    private boolean isInvoiced(BillingPeriod window) {
        for (Invoice bill : invoices) {
            if (bill.billedPeriod().equals(window)) {
                return true;
            }
        }
        return false;
    }

    Invoice issueInvoice() {
        if (status != SubscriptionStatus.ACTIVE) {
            throw new IllegalStateException();
        }
        if (isInvoiced(currentPeriod)) {
            throw new IllegalStateException();
        }
        Money charge = plan.priceFor(currentPeriod);
        Invoice statement = new Invoice(currentPeriod, charge);
        invoices.add(statement);
        return statement;
    }

    void renew() {
        if (status != SubscriptionStatus.ACTIVE) {
            throw new IllegalStateException();
        }
        currentPeriod = currentPeriod.next();
    }

    void cancel() {
        status = SubscriptionStatus.CANCELLED;
    }

    boolean isActive() {
        return status == SubscriptionStatus.ACTIVE;
    }

    Money totalInvoiced() {
        Money billedSoFar = new Money(BigDecimal.ZERO);
        for (Invoice receipt : invoices) {
            billedSoFar = billedSoFar.plus(receipt.amount());
        }
        return billedSoFar;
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
