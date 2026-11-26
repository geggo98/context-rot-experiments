import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class Subscription {
    private final Map<String, Object> state = new HashMap<>();

    Subscription(Object plan, Object firstStart, Object firstEnd) {
        state.put("plan", plan);
        state.put("invoices", new ArrayList<Map<String, Object>>());
        state.put("periodStart", firstStart);
        state.put("periodEnd", firstEnd);
        state.put("status", "ACTIVE");
    }

    @SuppressWarnings("unchecked")
    private Object priceFor(Object startDay, Object endDay) {
        Object dailyRate = ((Map<String, Object>) state.get("plan")).get("dailyRate");
        return ((BigDecimal) dailyRate).multiply(BigDecimal.valueOf((Integer) endDay - (Integer) startDay));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> invoices() {
        return (List<Map<String, Object>>) state.get("invoices");
    }

    Object periodStart() {
        return state.get("periodStart");
    }

    Object periodEnd() {
        return state.get("periodEnd");
    }

    private void nextPeriod() {
        int length = (Integer) state.get("periodEnd") - (Integer) state.get("periodStart");
        state.put("periodStart", state.get("periodEnd"));
        state.put("periodEnd", (Integer) state.get("periodEnd") + length);
    }

    private Object isInvoiced(Object startDay) {
        for (Map<String, Object> invoice : invoices()) {
            if (invoice.get("startDay").equals(startDay)) {
                return true;
            }
        }
        return false;
    }

    Object issueInvoice() {
        if (!state.get("status").equals("ACTIVE")) {
            throw new IllegalStateException();
        }
        if ((Boolean) isInvoiced(state.get("periodStart"))) {
            throw new IllegalStateException();
        }
        Object due = priceFor(state.get("periodStart"), state.get("periodEnd"));
        Map<String, Object> invoice = new HashMap<>();
        invoice.put("startDay", state.get("periodStart"));
        invoice.put("endDay", state.get("periodEnd"));
        invoice.put("amount", due);
        invoices().add(invoice);
        return invoice;
    }

    void renew() {
        if (!state.get("status").equals("ACTIVE")) {
            throw new IllegalStateException();
        }
        nextPeriod();
    }

    void cancel() {
        state.put("status", "CANCELLED");
    }

    Object isActive() {
        return state.get("status").equals("ACTIVE");
    }

    Object totalInvoiced() {
        Object total = BigDecimal.ZERO;
        for (Map<String, Object> invoice : invoices()) {
            total = ((BigDecimal) total).add((BigDecimal) invoice.get("amount"));
        }
        return total;
    }
}
//---HARNESS---
class Harness {
    static String plain(Object money) {
        return ((BigDecimal) money).stripTrailingZeros().toPlainString();
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        Map<String, Object> plan = new HashMap<>();
        plan.put("code", "P");
        plan.put("dailyRate", new BigDecimal("2.50"));
        Subscription subscription = new Subscription(plan, 0, 30);
        Object firstInvoice = subscription.issueInvoice();
        System.out.println(plain(((Map<String, Object>) firstInvoice).get("amount")));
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
