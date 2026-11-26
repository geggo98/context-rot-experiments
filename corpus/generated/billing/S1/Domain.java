import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

class PlanDto {
    private String code;
    private BigDecimal dailyRate;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public BigDecimal getDailyRate() {
        return dailyRate;
    }

    public void setDailyRate(BigDecimal dailyRate) {
        this.dailyRate = dailyRate;
    }
}

class InvoiceDto {
    private int startDay;
    private int endDay;
    private BigDecimal amount;

    public int getStartDay() {
        return startDay;
    }

    public void setStartDay(int startDay) {
        this.startDay = startDay;
    }

    public int getEndDay() {
        return endDay;
    }

    public void setEndDay(int endDay) {
        this.endDay = endDay;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}

class SubscriptionDto {
    private PlanDto plan;
    private List<InvoiceDto> invoices = new ArrayList<>();
    private int periodStart;
    private int periodEnd;
    private String status = "ACTIVE";

    public PlanDto getPlan() {
        return plan;
    }

    public void setPlan(PlanDto plan) {
        this.plan = plan;
    }

    public List<InvoiceDto> getInvoices() {
        return invoices;
    }

    public int getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(int periodStart) {
        this.periodStart = periodStart;
    }

    public int getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(int periodEnd) {
        this.periodEnd = periodEnd;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}

class BillingService {
    public BigDecimal calculatePrice(PlanDto plan, int startDay, int endDay) {
        return plan.getDailyRate().multiply(BigDecimal.valueOf(endDay - startDay));
    }

    private void moveToNextPeriod(SubscriptionDto subscription) {
        int length = subscription.getPeriodEnd() - subscription.getPeriodStart();
        subscription.setPeriodStart(subscription.getPeriodEnd());
        subscription.setPeriodEnd(subscription.getPeriodEnd() + length);
    }

    private boolean isInvoiced(SubscriptionDto subscription, int startDay) {
        for (InvoiceDto invoice : subscription.getInvoices()) {
            if (invoice.getStartDay() == startDay) {
                return true;
            }
        }
        return false;
    }

    public InvoiceDto issueInvoice(SubscriptionDto subscription) {
        if (!subscription.getStatus().equals("ACTIVE")) {
            throw new IllegalStateException();
        }
        if (isInvoiced(subscription, subscription.getPeriodStart())) {
            throw new IllegalStateException();
        }
        BigDecimal due = calculatePrice(subscription.getPlan(), subscription.getPeriodStart(), subscription.getPeriodEnd());
        InvoiceDto invoice = new InvoiceDto();
        invoice.setStartDay(subscription.getPeriodStart());
        invoice.setEndDay(subscription.getPeriodEnd());
        invoice.setAmount(due);
        subscription.getInvoices().add(invoice);
        return invoice;
    }

    public void renewSubscription(SubscriptionDto subscription) {
        if (!subscription.getStatus().equals("ACTIVE")) {
            throw new IllegalStateException();
        }
        moveToNextPeriod(subscription);
    }

    public void cancelSubscription(SubscriptionDto subscription) {
        subscription.setStatus("CANCELLED");
    }

    public boolean isActive(SubscriptionDto subscription) {
        return subscription.getStatus().equals("ACTIVE");
    }

    public BigDecimal calculateTotalInvoiced(SubscriptionDto subscription) {
        BigDecimal total = BigDecimal.ZERO;
        for (InvoiceDto invoice : subscription.getInvoices()) {
            total = total.add(invoice.getAmount());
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
        BillingService service = new BillingService();
        PlanDto plan = new PlanDto();
        plan.setCode("P");
        plan.setDailyRate(new BigDecimal("2.50"));
        SubscriptionDto subscription = new SubscriptionDto();
        subscription.setPlan(plan);
        subscription.setPeriodStart(0);
        subscription.setPeriodEnd(30);
        InvoiceDto firstInvoice = service.issueInvoice(subscription);
        System.out.println(plain(firstInvoice.getAmount()));
        boolean duplicateRejected = false;
        try {
            service.issueInvoice(subscription);
        } catch (IllegalStateException e) {
            duplicateRejected = true;
        }
        System.out.println(duplicateRejected);
        service.renewSubscription(subscription);
        System.out.println(subscription.getPeriodStart());
        System.out.println(subscription.getPeriodEnd());
        service.issueInvoice(subscription);
        System.out.println(plain(service.calculateTotalInvoiced(subscription)));
        System.out.println(service.isActive(subscription));
        service.cancelSubscription(subscription);
        System.out.println(service.isActive(subscription));
        boolean renewRejected = false;
        try {
            service.renewSubscription(subscription);
        } catch (IllegalStateException e) {
            renewRejected = true;
        }
        System.out.println(renewRejected);
        boolean invoiceRejected = false;
        try {
            service.issueInvoice(subscription);
        } catch (IllegalStateException e) {
            invoiceRejected = true;
        }
        System.out.println(invoiceRejected);
    }
}
