import java.util.List;
import java.util.Map;

// status code: 0 draft, 1 submitted, 2 approved, 3 rejected
final class Money {
    static final int NONE = 0;
    static final int WHOLE_PERCENT = 100;
    static int plus(int cents, int that) { return cents + that; }
    static int minusFloored(int cents, int that) { return Math.max(cents - that, 0); }
    static int times(int cents, int quantity) { return cents * quantity; }
    static int percent(int cents, int share) { return cents * share / WHOLE_PERCENT; }
    static int atMost(int cents, int cap) { return exceeds(cents, cap) ? cap : cents; }
    static boolean exceeds(int cents, int that) { return cents > that; }
}

final class Category {
    static int allowance(Map<String, Object> category, int gross, int quantity) {
        return switch ((String) category.get("kind")) {
            case "meal" -> Meal.allowance(category, gross, quantity);
            case "lodging" -> Lodging.allowance(category, gross, quantity);
            case "mileage" -> Mileage.allowance(category, gross, quantity);
            default -> Hospitality.allowance(category, gross, quantity);
        };
    }
}
final class Meal {
    static int allowance(Map<String, Object> category, int gross, int quantity) {
        return Money.atMost(gross, Money.times((int) category.get("perPerson"), quantity));
    }
}
final class Lodging {
    static int allowance(Map<String, Object> category, int gross, int quantity) {
        int roomOnly = Money.minusFloored(gross, Money.times((int) category.get("breakfast"), quantity));
        return Money.atMost(roomOnly, Money.times((int) category.get("perNight"), quantity));
    }
}
final class Mileage {
    static final int FULL_RATE_KILOMETRES = 200;
    static final int REDUCED_PERCENT = 60;
    static int allowance(Map<String, Object> category, int gross, int quantity) {
        int perKilometre = (int) category.get("perKilometre");
        int fullRate = Math.min(quantity, FULL_RATE_KILOMETRES);
        int reducedRate = quantity - fullRate;
        return Money.plus(Money.times(perKilometre, fullRate), Money.times(Money.percent(perKilometre, REDUCED_PERCENT), reducedRate));
    }
}
final class Hospitality {
    static final int DEDUCTIBLE_PERCENT = 70;
    static int allowance(Map<String, Object> category, int gross, int quantity) { return Money.percent(gross, DEDUCTIBLE_PERCENT); }
}

final class Receipt {
    static final int MAX_AGE_DAYS = 90;
    static boolean isExpired(Map<String, Object> receipt) { return (int) receipt.get("ageDays") > MAX_AGE_DAYS; }
    static int refund(Map<String, Object> receipt) {
        return isExpired(receipt) ? Money.NONE : Category.allowance((Map<String, Object>) receipt.get("category"), (int) receipt.get("gross"), (int) receipt.get("quantity"));
    }
}

final class ClaimStatus {
    static final int REVIEW_DAYS = 14;
    static final int PAYMENT_TERM_DAYS = 30;
    static boolean isSettled(Map<String, Object> status) { return (int) status.get("code") == 2 || (int) status.get("code") == 3; }
    static boolean isOverdue(Map<String, Object> submitted, int today) { return today - (int) submitted.get("submittedOn") > REVIEW_DAYS; }
    static int paymentDay(Map<String, Object> approved) { return (int) approved.get("decidedOn") + PAYMENT_TERM_DAYS; }
}

final class Authority {
    static boolean covers(Map<String, Object> authority, int total) {
        return switch ((String) authority.get("kind")) {
            case "teamLead" -> !Money.exceeds(total, (int) authority.get("signingLimit"));
            default -> true;
        };
    }
}

final class Claim {
    static int reimbursable(Map<String, Object> claim) {
        return ((List<Map<String, Object>>) claim.get("receipts")).stream().map(Receipt::refund).reduce(Money.NONE, Money::plus);
    }
    static int payout(Map<String, Object> claim) { return Money.minusFloored(reimbursable(claim), (int) claim.get("advance")); }
    static boolean isWorthFiling(Map<String, Object> claim) { return Money.exceeds(reimbursable(claim), Money.NONE); }
}

final class ApprovalDesk {
    static Map<String, Object> submit(Map<String, Object> status, Map<String, Object> claim, int today) {
        return (int) status.get("code") == 0 && Claim.isWorthFiling(claim) ? Map.of("code", 1, "claimant", claim.get("claimant"), "submittedOn", today) : status;
    }
    static boolean isEligible(Map<String, Object> submitted, Map<String, Object> claim, String approver, Map<String, Object> authority) {
        return !submitted.get("claimant").equals(approver) && Authority.covers(authority, Claim.reimbursable(claim));
    }
    static Map<String, Object> approve(Map<String, Object> status, Map<String, Object> claim, String approver, Map<String, Object> authority, int today) {
        return (int) status.get("code") == 1 && isEligible(status, claim, approver, authority) ? Map.of("code", 2, "approver", approver, "decidedOn", today) : status;
    }
    static Map<String, Object> reject(Map<String, Object> status, String reason) {
        return (int) status.get("code") == 1 ? Map.of("code", 3, "reason", reason) : status;
    }
    static int payable(Map<String, Object> status, Map<String, Object> claim) {
        return (int) status.get("code") == 2 ? Claim.payout(claim) : Money.NONE;
    }
}
//---HARNESS---
class Harness {
    static void hshow(Map<String, Object> hx) { System.out.println(hx.get("code") + " " + ClaimStatus.isSettled(hx)); }
    public static void main(String[] args) {
        Map<String, Object> hmeal = Map.of("kind", "meal", "perPerson", 3000), hroom = Map.of("kind", "lodging", "perNight", 12000, "breakfast", 1500), hcar = Map.of("kind", "mileage", "perKilometre", 30), hhost = Map.of("kind", "hospitality");
        Map<String, Object> hr1 = Map.of("category", hmeal, "gross", 4500, "quantity", 2, "ageDays", 5), hr2 = Map.of("category", hmeal, "gross", 9000, "quantity", 2, "ageDays", 5);
        Map<String, Object> hr3 = Map.of("category", hroom, "gross", 30000, "quantity", 2, "ageDays", 10), hr4 = Map.of("category", hroom, "gross", 15000, "quantity", 2, "ageDays", 10), hr5 = Map.of("category", hroom, "gross", 1000, "quantity", 1, "ageDays", 10);
        Map<String, Object> hr6 = Map.of("category", hcar, "gross", 0, "quantity", 150, "ageDays", 3), hr7 = Map.of("category", hcar, "gross", 0, "quantity", 350, "ageDays", 3);
        Map<String, Object> hr8 = Map.of("category", hhost, "gross", 10000, "quantity", 1, "ageDays", 90), hr9 = Map.of("category", hhost, "gross", 10000, "quantity", 1, "ageDays", 91);
        for (Map<String, Object> hr : List.of(hr1, hr2, hr3, hr4, hr5, hr6, hr7, hr8, hr9)) {
            System.out.println(Receipt.refund(hr));
        }
        Map<String, Object> hsmall = Map.of("claimant", "EMP1", "receipts", List.of(hr1, hr6), "advance", 2000);
        Map<String, Object> hlarge = Map.of("claimant", "EMP1", "receipts", List.of(hr3, hr7, hr8, hr9), "advance", 0);
        Map<String, Object> hzero = Map.of("claimant", "EMP1", "receipts", List.of(hr9), "advance", 500);
        Map<String, Object> hover = Map.of("claimant", "EMP1", "receipts", List.of(hr1), "advance", 9000);
        for (Map<String, Object> hc : List.of(hsmall, hlarge, hzero, hover)) {
            System.out.println(Claim.reimbursable(hc) + " " + Claim.payout(hc));
        }
        Map<String, Object> hdraft = Map.of("code", 0), hopen = Map.of("code", 1, "claimant", "EMP1", "submittedOn", 10), hdone = Map.of("code", 2, "approver", "BOSS", "decidedOn", 12), hno = Map.of("code", 3, "reason", "LATE");
        Map<String, Object> hlead = Map.of("kind", "teamLead", "signingLimit", 10000), hdir = Map.of("kind", "director");
        hshow(ApprovalDesk.submit(hdraft, hsmall, 10));
        hshow(ApprovalDesk.submit(hdraft, hzero, 10));
        hshow(ApprovalDesk.submit(hopen, hsmall, 11));
        hshow(ApprovalDesk.approve(hopen, hsmall, "BOSS", hlead, 12));
        hshow(ApprovalDesk.approve(hopen, hlarge, "BOSS", hlead, 12));
        hshow(ApprovalDesk.approve(hopen, hsmall, "EMP1", hdir, 12));
        hshow(ApprovalDesk.approve(hopen, hlarge, "CFO", hdir, 12));
        hshow(ApprovalDesk.approve(hdraft, hsmall, "BOSS", hlead, 12));
        hshow(ApprovalDesk.reject(hopen, "LATE"));
        hshow(ApprovalDesk.reject(hdraft, "LATE"));
        hshow(ApprovalDesk.reject(hdone, "LATE"));
        System.out.println(ApprovalDesk.payable(hdone, hsmall));
        System.out.println(ApprovalDesk.payable(hopen, hsmall));
        System.out.println(ApprovalDesk.payable(hno, hsmall));
        System.out.println(ClaimStatus.isOverdue(hopen, 24));
        System.out.println(ClaimStatus.isOverdue(hopen, 25));
        System.out.println(ClaimStatus.paymentDay(hdone));
    }
}
