import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Money(BigDecimal amount) {
    Money plus(Money other) {
        return new Money(amount.add(other.amount));
    }

    Money times(int factor) {
        return new Money(amount.multiply(BigDecimal.⟦s01:call⟧valueOf(factor)));
    }
}

record Plan(String code, Money dailyRate) {
    Money priceFor(BillingPeriod period) {
        return ⟦s02:return⟧dailyRate.times(period.lengthInDays());
    }
}

record BillingPeriod(int startDay, int endDay) {
    int lengthInDays() {
        return endDay - startDay;
    }

    BillingPeriod next() {
        return new BillingPeriod(⟦s03:arg⟧endDay, endDay + lengthInDays());
    }
}

record Invoice(BillingPeriod billedPeriod, Money amount) {}

enum SubscriptionStatus { ACTIVE, CANCELLED }

class Subscription {
    private final Plan plan;
    private final List<⟦s04:type⟧Invoice> invoices = new ArrayList<>();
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
        for (Invoice invoice ⟦s05:syntax⟧: invoices) {
            if (invoice.billedPeriod().equals(⟦s06:cond⟧period)) {
                return true;
            }
        }
        return false;
    }

    Invoice issueInvoice() {
        if (status != SubscriptionStatus.ACTIVE) {
            throw new IllegalStateException();
        }
        if (⟦s07:cond⟧isInvoiced(currentPeriod)) {
            throw new IllegalStateException();
        }
        Money due = plan.priceFor(currentPeriod);
        Invoice invoice = new Invoice(⟦s08:arg⟧currentPeriod, due);
        invoices.⟦s09:call⟧add(invoice);
        return invoice;
    }

    void renew() {
        if (status != SubscriptionStatus.ACTIVE) {
            throw new IllegalStateException();
        }
        currentPeriod = currentPeriod.⟦s10:call⟧next();
    }

    void cancel() ⟦s11:syntax⟧{
        status = SubscriptionStatus.CANCELLED;
    }

    boolean isActive() {
        return status == SubscriptionStatus.ACTIVE;
    }

    Money totalInvoiced() {
        Money total = new Money(BigDecimal.ZERO);
        for (⟦s12:type⟧Invoice invoice : invoices) {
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
