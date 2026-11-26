import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

class BillingManager {
    private final String planCode;
    private final BigDecimal dailyRate;
    private final List<Integer> invoiceStarts = new ArrayList<>();
    private final List<Integer> invoiceEnds = new ArrayList<>();
    private final List<⟦s04:type⟧BigDecimal> invoiceAmounts = new ArrayList<>();
    private int periodStart;
    private int periodEnd;
    private int status = 0;
    private int remindersSent = 0;

    BillingManager(String planCode, BigDecimal dailyRate, int firstStart, int firstEnd) {
        this.planCode = planCode;
        this.dailyRate = dailyRate;
        this.periodStart = firstStart;
        this.periodEnd = firstEnd;
    }

    BigDecimal price(int startDay, int endDay) {
        return ⟦s02:return⟧dailyRate.multiply(BigDecimal.⟦s01:call⟧valueOf(endDay - startDay));
    }

    int periodStart() {
        return periodStart;
    }

    int periodEnd() {
        return periodEnd;
    }

    void nextPeriod() {
        int length = periodEnd - periodStart;
        periodStart = ⟦s03:arg⟧periodEnd;
        periodEnd = periodEnd + length;
    }

    void sendReminder() {
        remindersSent++;
    }

    boolean isInvoiced(int startDay) {
        for (int i ⟦s05:syntax⟧= 0; i < invoiceStarts.size(); i++) {
            if (invoiceStarts.get(i) == ⟦s06:cond⟧startDay) {
                return true;
            }
        }
        return false;
    }

    int issueInvoice() {
        if (status != 0) {
            throw new IllegalStateException();
        }
        if (⟦s07:cond⟧isInvoiced(periodStart)) {
            throw new IllegalStateException();
        }
        BigDecimal due = price(periodStart, periodEnd);
        invoiceStarts.⟦s09:call⟧add(⟦s08:arg⟧periodStart);
        invoiceEnds.add(periodEnd);
        invoiceAmounts.add(due);
        sendReminder();
        return invoiceStarts.size() - 1;
    }

    BigDecimal invoiceAmount(int invoice) {
        return invoiceAmounts.get(invoice);
    }

    void renew() {
        if (status != 0) {
            throw new IllegalStateException();
        }
        ⟦s10:call⟧nextPeriod();
    }

    String exportPlanCode() {
        return planCode;
    }

    void cancel() ⟦s11:syntax⟧{
        status = 1;
    }

    boolean isActive() {
        return status == 0;
    }

    BigDecimal totalInvoiced() {
        BigDecimal total = BigDecimal.ZERO;
        for (⟦s12:type⟧int i = 0; i < invoiceAmounts.size(); i++) {
            total = total.add(invoiceAmounts.get(i));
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
        BillingManager billing = new BillingManager("P", new BigDecimal("2.50"), 0, 30);
        int firstInvoice = billing.issueInvoice();
        System.out.println(plain(billing.invoiceAmount(firstInvoice)));
        boolean duplicateRejected = false;
        try {
            billing.issueInvoice();
        } catch (IllegalStateException e) {
            duplicateRejected = true;
        }
        System.out.println(duplicateRejected);
        billing.renew();
        System.out.println(billing.periodStart());
        System.out.println(billing.periodEnd());
        billing.issueInvoice();
        System.out.println(plain(billing.totalInvoiced()));
        System.out.println(billing.isActive());
        billing.cancel();
        System.out.println(billing.isActive());
        boolean renewRejected = false;
        try {
            billing.renew();
        } catch (IllegalStateException e) {
            renewRejected = true;
        }
        System.out.println(renewRejected);
        boolean invoiceRejected = false;
        try {
            billing.issueInvoice();
        } catch (IllegalStateException e) {
            invoiceRejected = true;
        }
        System.out.println(invoiceRejected);
    }
}
