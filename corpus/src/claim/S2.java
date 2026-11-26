import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

class ClaimsManager {
    private final List<String> policyNumbers = new ArrayList<>();
    private final List<BigDecimal> limits = new ArrayList<>();
    private final List<BigDecimal> deductibles = new ArrayList<>();
    private final List<Boolean> inForce = new ArrayList<>();
    private final List<Integer> claimPolicies = new ArrayList<>();
    private final List<BigDecimal> damages = new ArrayList<>();
    private final List<Integer> statuses = new ArrayList<>();
    private final List<BigDecimal> payoutAmounts = new ArrayList<>();
    private final List<String> payoutRefs = new ArrayList<>();
    private int lettersSent = 0;

    int addPolicy(String number, BigDecimal limit, BigDecimal deductible, boolean active) {
        policyNumbers.add(number);
        limits.add(limit);
        deductibles.add(deductible);
        inForce.add(active);
        return policyNumbers.size() - 1;
    }

    int addClaim(int policy, BigDecimal damage) {
        claimPolicies.add(policy);
        damages.add(damage);
        statuses.add(0);
        payoutAmounts.add(null);
        payoutRefs.add(null);
        return statuses.size() - 1;
    }

    ⟦s01:type⟧BigDecimal payable(int policy, BigDecimal damage) {
        if (damage.compareTo(deductibles.get(policy)) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal afterDeductible = damage.⟦s02:call⟧subtract(⟦s03:arg⟧deductibles.get(policy));
        if (afterDeductible.⟦s04:cond⟧compareTo(limits.get(policy)) > 0) {
            return ⟦s05:return⟧limits.get(policy);
        }
        return afterDeductible;
    }

    void sendLetter() {
        lettersSent++;
    }

    void approve(int claim) {
        if (statuses.get(claim) != 0) {
            throw new IllegalStateException();
        }
        int policy = claimPolicies.get(claim);
        if (!⟦s06:cond⟧inForce.get(policy)) {
            throw new IllegalStateException();
        }
        BigDecimal settlement = ⟦s07:call⟧payable(policy, damages.get(claim));
        payoutRefs.set(claim, new ⟦s08:type⟧String(policyNumbers.get(policy)));
        payoutAmounts.set(claim, ⟦s09:arg⟧settlement);
        statuses.set(claim, 1)⟦s10:syntax⟧;
        sendLetter();
    }

    int exportLetterCount() {
        return lettersSent;
    }

    void reject(int claim) {
        if (statuses.get(claim) != 0) {
            throw new IllegalStateException⟦s11:syntax⟧();
        }
        statuses.set(claim, 2);
    }

    boolean isApproved(int claim) {
        return statuses.get(claim) == 1;
    }

    boolean isRejected(int claim) {
        return statuses.get(claim) == 2;
    }

    BigDecimal paidAmount(int claim) {
        if (payoutAmounts.get(claim) == null) {
            return BigDecimal.ZERO;
        }
        return payoutAmounts.⟦s12:call⟧get(claim);
    }
}
//---HARNESS---
class Harness {
    static BigDecimal money(String text) {
        return new BigDecimal(text);
    }

    static String plain(BigDecimal money) {
        return money.stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        ClaimsManager manager = new ClaimsManager();
        int active = manager.addPolicy("P", money("1000"), money("200"), true);
        int lapsed = manager.addPolicy("Q", money("1000"), money("200"), false);
        int capped = manager.addClaim(active, money("1500"));
        manager.approve(capped);
        System.out.println(manager.isApproved(capped));
        System.out.println(plain(manager.paidAmount(capped)));
        int partial = manager.addClaim(active, money("500"));
        manager.approve(partial);
        System.out.println(plain(manager.paidAmount(partial)));
        int belowDeductible = manager.addClaim(active, money("100"));
        manager.approve(belowDeductible);
        System.out.println(plain(manager.paidAmount(belowDeductible)));
        int declined = manager.addClaim(active, money("700"));
        manager.reject(declined);
        System.out.println(manager.isRejected(declined));
        System.out.println(manager.isApproved(declined));
        System.out.println(plain(manager.paidAmount(declined)));
        boolean rejectAfterApprove = false;
        try {
            manager.reject(capped);
        } catch (IllegalStateException e) {
            rejectAfterApprove = true;
        }
        System.out.println(rejectAfterApprove);
        boolean lapsedRejected = false;
        try {
            manager.approve(manager.addClaim(lapsed, money("500")));
        } catch (IllegalStateException e) {
            lapsedRejected = true;
        }
        System.out.println(lapsedRejected);
    }
}
