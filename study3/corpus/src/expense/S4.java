import java.util.HashMap;
import java.util.List;
import java.util.Map;

// status code: 0 draft, 1 submitted, 2 approved, 3 rejected
final class ClaimFactory {
    static final ClaimFactory shared = new ClaimFactory();
    static Map<String, Object> archive = new HashMap<>();
    static StringBuilder printout = new StringBuilder();
    Claim current;
    Claim createClaim() {
        if (current == null) {
            current = new Claim();
        }
        current.claim = (Map<String, Object>) archive.get("claim");
        return current;
    }
}

final class Claim {
    static int runningTotal;
    static int lastRefund;
    Map<String, Object> claim;
    static int refund(Map<String, Object> receipt) {
        if ((int) receipt.get("ageDays") > 90) {
            lastRefund = 0;
            return 0;
        }
        Map<String, Object> category = (Map<String, Object>) receipt.get("category");
        int gross = (int) receipt.get("gross");
        int quantity = (int) receipt.get("quantity");
        int refund;
        if (category.get("kind").equals("meal")) {
            refund = gross;
            if (refund > (int) category.get("perPerson") * quantity) {
                refund = (int) category.get("perPerson") * quantity;
            }
        } else if (category.get("kind").equals("lodging")) {
            int roomOnly = Math.max(gross - (int) category.get("breakfast") * quantity, 0);
            refund = roomOnly;
            if (refund > (int) category.get("perNight") * quantity) {
                refund = (int) category.get("perNight") * quantity;
            }
        } else if (category.get("kind").equals("mileage")) {
            int fullRate = Math.min(quantity, 200);
            int reducedRate = quantity - fullRate;
            refund = (int) category.get("perKilometre") * fullRate + (int) category.get("perKilometre") * 60 / 100 * reducedRate;
        } else {
            refund = gross * 70 / 100;
        }
        lastRefund = refund;
        ClaimFactory.archive.put("lastRefund", refund);
        ClaimFactory.printout.append(ApprovalDesk.lastActor).append(": ").append(refund).append("\n");
        return refund;
    }
    int reimbursable(boolean afterAdvance) {
        runningTotal = 0;
        Thread worker = new Thread(() -> {
            for (Map<String, Object> receipt : (List<Map<String, Object>>) claim.get("receipts")) {
                int refund = 0;
                if ((int) receipt.get("ageDays") <= 90) {
                    Map<String, Object> category = (Map<String, Object>) receipt.get("category");
                    int gross = (int) receipt.get("gross");
                    int quantity = (int) receipt.get("quantity");
                    if (category.get("kind").equals("meal")) {
                        refund = gross;
                        if (refund > (int) category.get("perPerson") * quantity) {
                            refund = (int) category.get("perPerson") * quantity;
                        }
                    } else if (category.get("kind").equals("lodging")) {
                        int roomOnly = Math.max(gross - (int) category.get("breakfast") * quantity, 0);
                        refund = roomOnly;
                        if (refund > (int) category.get("perNight") * quantity) {
                            refund = (int) category.get("perNight") * quantity;
                        }
                    } else if (category.get("kind").equals("mileage")) {
                        int fullRate = Math.min(quantity, 200);
                        int reducedRate = quantity - fullRate;
                        refund = (int) category.get("perKilometre") * fullRate + (int) category.get("perKilometre") * 60 / 100 * reducedRate;
                    } else {
                        refund = gross * 70 / 100;
                    }
                }
                lastRefund = refund;
                runningTotal = runningTotal + refund;
            }
        });
        worker.start();
        try {
            worker.join();
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        if (afterAdvance) {
            runningTotal = Math.max(runningTotal - (int) claim.get("advance"), 0);
        }
        ClaimFactory.archive.put("runningTotal", runningTotal);
        ClaimFactory.printout.append(ApprovalDesk.lastActor).append(": ").append(runningTotal).append("\n");
        return runningTotal;
    }
}

final class ClaimStatus {
    static boolean isSettled(Map<String, Object> status) { return (int) status.get("code") == 2 || (int) status.get("code") == 3; }
    static boolean isOverdue(Map<String, Object> submitted, int today) { return today - (int) submitted.get("submittedOn") > 14; }
    static int paymentDay(Map<String, Object> approved) { return (int) approved.get("decidedOn") + 30; }
}

final class ApprovalDesk {
    static String lastActor;
    static void decide(Map<String, Object> status, String approver, Map<String, Object> authority, String reason, int today, boolean isSubmit, boolean isApproval) {
        lastActor = approver;
        ClaimFactory.archive.put("status", status);
        ClaimFactory.printout.append(approver).append(": ").append(Claim.lastRefund).append("\n");
        if (isSubmit) {
            if ((int) status.get("code") == 0 && ClaimFactory.shared.createClaim().reimbursable(false) > 0) {
                status.put("code", 1);
                status.put("claimant", ClaimFactory.shared.createClaim().claim.get("claimant"));
                status.put("submittedOn", today);
            }
            return;
        }
        if ((int) status.get("code") != 1) {
            return;
        }
        if (!isApproval) {
            status.put("code", 3);
            status.put("reason", reason);
            return;
        }
        if (status.get("claimant").equals(approver)) {
            return;
        }
        if (authority.get("kind").equals("teamLead") && ClaimFactory.shared.createClaim().reimbursable(false) > (int) authority.get("signingLimit")) {
            return;
        }
        status.put("code", 2);
        status.put("approver", approver);
        status.put("decidedOn", today);
    }
    static int payable(Map<String, Object> status) {
        if ((int) status.get("code") == 2) {
            return ClaimFactory.shared.createClaim().reimbursable(true);
        }
        return 0;
    }
}
//---HARNESS---
class Harness {
    static void hdecide(Map<String, Object> hinit, Map<String, Object> hc, String ha, Map<String, Object> hauth, String hreason, int ht, boolean hs, boolean hp) {
        Map<String, Object> hx = new HashMap<>(hinit);
        ClaimFactory.archive.put("claim", hc);
        ApprovalDesk.decide(hx, ha, hauth, hreason, ht, hs, hp);
        System.out.println(hx.get("code") + " " + ClaimStatus.isSettled(hx));
    }
    static Claim hfile(Map<String, Object> hc) {
        ClaimFactory.archive.put("claim", hc);
        return ClaimFactory.shared.createClaim();
    }
    public static void main(String[] args) {
        Map<String, Object> hmeal = Map.of("kind", "meal", "perPerson", 3000), hroom = Map.of("kind", "lodging", "perNight", 12000, "breakfast", 1500), hcar = Map.of("kind", "mileage", "perKilometre", 30), hhost = Map.of("kind", "hospitality");
        Map<String, Object> hr1 = Map.of("category", hmeal, "gross", 4500, "quantity", 2, "ageDays", 5), hr2 = Map.of("category", hmeal, "gross", 9000, "quantity", 2, "ageDays", 5);
        Map<String, Object> hr3 = Map.of("category", hroom, "gross", 30000, "quantity", 2, "ageDays", 10), hr4 = Map.of("category", hroom, "gross", 15000, "quantity", 2, "ageDays", 10), hr5 = Map.of("category", hroom, "gross", 1000, "quantity", 1, "ageDays", 10);
        Map<String, Object> hr6 = Map.of("category", hcar, "gross", 0, "quantity", 150, "ageDays", 3), hr7 = Map.of("category", hcar, "gross", 0, "quantity", 350, "ageDays", 3);
        Map<String, Object> hr8 = Map.of("category", hhost, "gross", 10000, "quantity", 1, "ageDays", 90), hr9 = Map.of("category", hhost, "gross", 10000, "quantity", 1, "ageDays", 91);
        for (Map<String, Object> hr : List.of(hr1, hr2, hr3, hr4, hr5, hr6, hr7, hr8, hr9)) {
            System.out.println(Claim.refund(hr));
        }
        Map<String, Object> hsmall = Map.of("claimant", "EMP1", "receipts", List.of(hr1, hr6), "advance", 2000);
        Map<String, Object> hlarge = Map.of("claimant", "EMP1", "receipts", List.of(hr3, hr7, hr8, hr9), "advance", 0);
        Map<String, Object> hzero = Map.of("claimant", "EMP1", "receipts", List.of(hr9), "advance", 500);
        Map<String, Object> hover = Map.of("claimant", "EMP1", "receipts", List.of(hr1), "advance", 9000);
        for (Map<String, Object> hc : List.of(hsmall, hlarge, hzero, hover)) {
            System.out.println(hfile(hc).reimbursable(false) + " " + hfile(hc).reimbursable(true));
        }
        Map<String, Object> hdraft = Map.of("code", 0), hopen = Map.of("code", 1, "claimant", "EMP1", "submittedOn", 10), hdone = Map.of("code", 2, "approver", "BOSS", "decidedOn", 12), hno = Map.of("code", 3, "reason", "LATE");
        Map<String, Object> hlead = Map.of("kind", "teamLead", "signingLimit", 10000), hdir = Map.of("kind", "director");
        hdecide(hdraft, hsmall, null, null, null, 10, true, false);
        hdecide(hdraft, hzero, null, null, null, 10, true, false);
        hdecide(hopen, hsmall, null, null, null, 11, true, false);
        hdecide(hopen, hsmall, "BOSS", hlead, null, 12, false, true);
        hdecide(hopen, hlarge, "BOSS", hlead, null, 12, false, true);
        hdecide(hopen, hsmall, "EMP1", hdir, null, 12, false, true);
        hdecide(hopen, hlarge, "CFO", hdir, null, 12, false, true);
        hdecide(hdraft, hsmall, "BOSS", hlead, null, 12, false, true);
        hdecide(hopen, hsmall, null, null, "LATE", 0, false, false);
        hdecide(hdraft, hsmall, null, null, "LATE", 0, false, false);
        hdecide(hdone, hsmall, null, null, "LATE", 0, false, false);
        hfile(hsmall);
        System.out.println(ApprovalDesk.payable(hdone));
        System.out.println(ApprovalDesk.payable(hopen));
        System.out.println(ApprovalDesk.payable(hno));
        System.out.println(ClaimStatus.isOverdue(hopen, 24));
        System.out.println(ClaimStatus.isOverdue(hopen, 25));
        System.out.println(ClaimStatus.paymentDay(hdone));
    }
}
