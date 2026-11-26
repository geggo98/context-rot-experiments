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
        return ((BigDecimal) ⟦s02:return⟧dailyRate).multiply(BigDecimal.⟦s01:call⟧valueOf((Integer) endDay - (Integer) startDay));
    }

    @SuppressWarnings("unchecked")
    private List<⟦s04:type⟧Map<String, Object>> invoices() {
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
        state.put("periodStart", ⟦s03:arg⟧state.get("periodEnd"));
        state.put("periodEnd", (Integer) state.get("periodEnd") + length);
    }

    private Object isInvoiced(Object startDay) {
        for (Map<String, Object> invoice ⟦s05:syntax⟧: invoices()) {
            if (invoice.get("startDay").equals(⟦s06:cond⟧startDay)) {
                return true;
            }
        }
        return false;
    }

    Object issueInvoice() {
        if (!state.get("status").equals("ACTIVE")) {
            throw new IllegalStateException();
        }
        if ((Boolean) ⟦s07:cond⟧isInvoiced(state.get("periodStart"))) {
            throw new IllegalStateException();
        }
        Object due = priceFor(state.get("periodStart"), state.get("periodEnd"));
        Map<String, Object> invoice = new HashMap<>();
        invoice.put("startDay", ⟦s08:arg⟧state.get("periodStart"));
        invoice.put("endDay", state.get("periodEnd"));
        invoice.put("amount", due);
        invoices().⟦s09:call⟧add(invoice);
        return invoice;
    }

    void renew() {
        if (!state.get("status").equals("ACTIVE")) {
            throw new IllegalStateException();
        }
        ⟦s10:call⟧nextPeriod();
    }

    void cancel() ⟦s11:syntax⟧{
        state.put("status", "CANCELLED");
    }

    Object isActive() {
        return state.get("status").equals("ACTIVE");
    }

    Object totalInvoiced() {
        Object total = BigDecimal.ZERO;
        for (⟦s12:type⟧Map<String, Object> invoice : invoices()) {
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
