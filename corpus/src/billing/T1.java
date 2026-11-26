import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Plan(String code, BigDecimal dailyRate) {
    BigDecimal priceFor(int startDay, int endDay) {
        return ⟦s02:return⟧dailyRate.multiply(BigDecimal.⟦s01:call⟧valueOf(endDay - startDay));
    }
}

record Invoice(int startDay, int endDay, BigDecimal amount) {}

class Subscription {
    private final Plan plan;
    private final List<⟦s04:type⟧Invoice> invoices = new ArrayList<>();
    private int periodStart;
    private int periodEnd;
    private String status = "ACTIVE";

    Subscription(Plan plan, int firstStart, int firstEnd) {
        this.plan = plan;
        this.periodStart = firstStart;
        this.periodEnd = firstEnd;
    }

    int periodStart() {
        return periodStart;
    }

    int periodEnd() {
        return periodEnd;
    }

    private void nextPeriod() {
        int length = periodEnd - periodStart;
        periodStart = ⟦s03:arg⟧periodEnd;
        periodEnd = periodEnd + length;
    }

    private boolean isInvoiced(int startDay) {
        for (Invoice invoice ⟦s05:syntax⟧: invoices) {
            if (invoice.startDay() == ⟦s06:cond⟧startDay) {
                return true;
            }
        }
        return false;
    }

    Invoice issueInvoice() {
        if (!status.equals("ACTIVE")) {
            throw new IllegalStateException();
        }
        if (⟦s07:cond⟧isInvoiced(periodStart)) {
            throw new IllegalStateException();
        }
        BigDecimal due = plan.priceFor(periodStart, periodEnd);
        Invoice invoice = new Invoice(⟦s08:arg⟧periodStart, periodEnd, due);
        invoices.⟦s09:call⟧add(invoice);
        return invoice;
    }

    void renew() {
        if (!status.equals("ACTIVE")) {
            throw new IllegalStateException();
        }
        ⟦s10:call⟧nextPeriod();
    }

    void cancel() ⟦s11:syntax⟧{
        status = "CANCELLED";
    }

    boolean isActive() {
        return status.equals("ACTIVE");
    }

    BigDecimal totalInvoiced() {
        BigDecimal total = BigDecimal.ZERO;
        for (⟦s12:type⟧Invoice invoice : invoices) {
            total = total.add(invoice.amount());
        }
        return total;
    }
}
//---HARNESS---
class Harness {
    static String plain(BigDecimal money) {
        return money.stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        Plan plan = new Plan("P", new BigDecimal("2.50"));
        Subscription subscription = new Subscription(plan, 0, 30);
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
        System.out.println(subscription.periodStart());
        System.out.println(subscription.periodEnd());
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
