import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Plan(String code, BigDecimal dailyRate) {
    BigDecimal priceFor(int startDay, int endDay) {
        return dailyRate.multiply(BigDecimal.valueOf(endDay - startDay));
    }
}

record Invoice(int startDay, int endDay, BigDecimal amount) {}

class Subscription {
    private final Plan plan;
    private final List<Invoice> invoices = new ArrayList<>();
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
        periodStart = periodEnd;
        periodEnd = periodEnd + length;
    }

    private boolean isInvoiced(int startDay) {
        for (Invoice invoice : invoices) {
            if (invoice.startDay() == startDay) {
                return true;
            }
        }
        return false;
    }

    Invoice issueInvoice() {
        if (!status.equals("ACTIVE")) {
            throw new IllegalStateException();
        }
        if (isInvoiced(periodStart)) {
            throw new IllegalStateException();
        }
        BigDecimal due = plan.priceFor(periodStart, periodEnd);
        Invoice invoice = new Invoice(periodStart, periodEnd, due);
        invoices.add(invoice);
        return invoice;
    }

    void renew() {
        if (!status.equals("ACTIVE")) {
            throw new IllegalStateException();
        }
        nextPeriod();
    }

    void cancel() {
        status = "CANCELLED";
    }

    boolean isActive() {
        return status.equals("ACTIVE");
    }

    BigDecimal totalInvoiced() {
        BigDecimal total = BigDecimal.ZERO;
        for (Invoice invoice : invoices) {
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
