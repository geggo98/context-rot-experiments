import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

class Claim {
    private final Map<String, Object> state = new HashMap<>();

    Claim(Object policy, Object damage) {
        state.put("policy", policy);
        state.put("damage", damage);
        state.put("status", "OPEN");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return (Map<String, Object>) value;
    }

    private ⟦s01:type⟧Object payableFor(Map<String, Object> coverage, Object damage) {
        if (((BigDecimal) damage).compareTo((BigDecimal) coverage.get("deductible")) <= 0) {
            return BigDecimal.ZERO;
        }
        Object afterDeductible = ((BigDecimal) damage).⟦s02:call⟧subtract((BigDecimal) ⟦s03:arg⟧coverage.get("deductible"));
        if (((BigDecimal) afterDeductible).⟦s04:cond⟧compareTo((BigDecimal) coverage.get("limit")) > 0) {
            return ⟦s05:return⟧coverage.get("limit");
        }
        return afterDeductible;
    }

    void approve() {
        if (!state.get("status").equals("OPEN")) {
            throw new IllegalStateException();
        }
        Map<String, Object> policy = asMap(state.get("policy"));
        if (!(Boolean) policy.⟦s06:cond⟧get("inForce")) {
            throw new IllegalStateException();
        }
        Object settlement = ⟦s07:call⟧payableFor(asMap(policy.get("coverage")), state.get("damage"));
        Map<String, Object> payout = new ⟦s08:type⟧HashMap<>();
        payout.put("policyNumber", policy.get("number"));
        payout.put("amount", ⟦s09:arg⟧settlement);
        state.put("payout", payout);
        state.put("status", "APPROVED")⟦s10:syntax⟧;
    }

    void reject() {
        if (!state.get("status").equals("OPEN")) {
            throw new IllegalStateException⟦s11:syntax⟧();
        }
        state.put("status", "REJECTED");
    }

    Object isApproved() {
        return state.get("status").equals("APPROVED");
    }

    Object isRejected() {
        return state.get("status").equals("REJECTED");
    }

    Object paidAmount() {
        if (state.get("payout") == null) {
            return BigDecimal.ZERO;
        }
        Map<String, Object> payout = asMap(state.get("payout"));
        return payout.⟦s12:call⟧get("amount");
    }
}
//---HARNESS---
class Harness {
    static BigDecimal money(String text) {
        return new BigDecimal(text);
    }

    static String plain(Object money) {
        return ((BigDecimal) money).stripTrailingZeros().toPlainString();
    }

    static Map<String, Object> policy(String number, String limit, String deductible, boolean inForce) {
        Map<String, Object> coverage = new HashMap<>();
        coverage.put("limit", money(limit));
        coverage.put("deductible", money(deductible));
        Map<String, Object> policy = new HashMap<>();
        policy.put("number", number);
        policy.put("coverage", coverage);
        policy.put("inForce", inForce);
        return policy;
    }

    public static void main(String[] args) {
        Map<String, Object> active = policy("P", "1000", "200", true);
        Map<String, Object> lapsed = policy("Q", "1000", "200", false);
        Claim capped = new Claim(active, money("1500"));
        capped.approve();
        System.out.println(capped.isApproved());
        System.out.println(plain(capped.paidAmount()));
        Claim partial = new Claim(active, money("500"));
        partial.approve();
        System.out.println(plain(partial.paidAmount()));
        Claim belowDeductible = new Claim(active, money("100"));
        belowDeductible.approve();
        System.out.println(plain(belowDeductible.paidAmount()));
        Claim declined = new Claim(active, money("700"));
        declined.reject();
        System.out.println(declined.isRejected());
        System.out.println(declined.isApproved());
        System.out.println(plain(declined.paidAmount()));
        boolean rejectAfterApprove = false;
        try {
            capped.reject();
        } catch (IllegalStateException e) {
            rejectAfterApprove = true;
        }
        System.out.println(rejectAfterApprove);
        boolean lapsedRejected = false;
        try {
            new Claim(lapsed, money("500")).approve();
        } catch (IllegalStateException e) {
            lapsedRejected = true;
        }
        System.out.println(lapsedRejected);
    }
}
