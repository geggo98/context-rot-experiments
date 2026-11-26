import java.util.List;

record Money(int cents) {
    static final Money NONE = new Money(0);
    static final int WHOLE_PERCENT = 100;
    Money plus(Money that) { return new Money(cents + that.cents); }
    Money minusFloored(Money that) { return new Money(Math.max(cents - that.cents, 0)); }
    Money times(int quantity) { return new Money(cents * quantity); }
    Money percent(int share) { return new Money(cents * share / WHOLE_PERCENT); }
    Money atMost(Money cap) { return exceeds(cap) ? cap : this; }
    boolean exceeds(Money that) { return cents > that.cents; }
}

sealed interface Category permits Meal, Lodging, Mileage, Hospitality {
    Money allowance(Money gross, int quantity);
}
record Meal(Money perPerson) implements Category {
    public Money allowance(Money gross, int quantity) { return gross.atMost(perPerson.times(quantity)); }
}
record Lodging(Money perNight, Money breakfast) implements Category {
    public Money allowance(Money gross, int quantity) {
        Money roomOnly = gross.minusFloored(breakfast.times(quantity));
        return roomOnly.atMost(perNight.times(quantity));
    }
}
record Mileage(Money perKilometre) implements Category {
    static final int FULL_RATE_KILOMETRES = 200;
    static final int REDUCED_PERCENT = 60;
    public Money allowance(Money gross, int quantity) {
        int fullRate = Math.min(quantity, FULL_RATE_KILOMETRES);
        int reducedRate = quantity - fullRate;
        return perKilometre.times(fullRate).plus(perKilometre.percent(REDUCED_PERCENT).times(reducedRate));
    }
}
record Hospitality() implements Category {
    static final int DEDUCTIBLE_PERCENT = 70;
    public Money allowance(Money gross, int quantity) { return gross.percent(DEDUCTIBLE_PERCENT); }
}

record Receipt(Category category, Money gross, int quantity, int ageDays) {
    static final int MAX_AGE_DAYS = 90;
    boolean isExpired() { return ageDays > MAX_AGE_DAYS; }
    Money refund() { return isExpired() ? Money.NONE : category.allowance(gross, quantity); }
}

sealed interface ClaimStatus permits Draft, Submitted, Approved, Rejected {
    default boolean isSettled() { return this instanceof Approved || this instanceof Rejected; }
}
record Draft() implements ClaimStatus {}
record Submitted(String claimant, int submittedOn) implements ClaimStatus {
    static final int REVIEW_DAYS = 14;
    boolean isOverdue(int today) { return today - submittedOn > REVIEW_DAYS; }
}
record Approved(String approver, int decidedOn) implements ClaimStatus {
    static final int PAYMENT_TERM_DAYS = 30;
    int paymentDay() { return decidedOn + PAYMENT_TERM_DAYS; }
}
record Rejected(String reason) implements ClaimStatus {}

sealed interface Authority permits TeamLead, Director {
    boolean covers(Money total);
}
record TeamLead(Money signingLimit) implements Authority {
    public boolean covers(Money total) { return !total.exceeds(signingLimit); }
}
record Director() implements Authority {
    public boolean covers(Money total) { return true; }
}

record Claim(String claimant, List<Receipt> receipts, Money advance) {
    Money reimbursable() { return receipts.stream().map(Receipt::refund).reduce(Money.NONE, Money::plus); }
    Money payout() { return reimbursable().minusFloored(advance); }
    boolean isWorthFiling() { return reimbursable().exceeds(Money.NONE); }
}

final class ApprovalDesk {
    static ClaimStatus submit(ClaimStatus status, Claim claim, int today) {
        return status instanceof Draft && claim.isWorthFiling() ? new Submitted(claim.claimant(), today) : status;
    }
    static boolean isEligible(Submitted submitted, Claim claim, String approver, Authority authority) {
        return !submitted.claimant().equals(approver) && authority.covers(claim.reimbursable());
    }
    static ClaimStatus approve(ClaimStatus status, Claim claim, String approver, Authority authority, int today) {
        return switch (status) {
            case Submitted submitted when isEligible(submitted, claim, approver, authority) -> new Approved(approver, today);
            default -> status;
        };
    }
    static ClaimStatus reject(ClaimStatus status, String reason) {
        return status instanceof Submitted ? new Rejected(reason) : status;
    }
    static Money payable(ClaimStatus status, Claim claim) {
        return status instanceof Approved ? claim.payout() : Money.NONE;
    }
}
//---HARNESS---
class Harness {
    static int hcode(ClaimStatus hx) { return hx instanceof Draft ? 0 : hx instanceof Submitted ? 1 : hx instanceof Approved ? 2 : 3; }
    static void hshow(ClaimStatus hx) { System.out.println(hcode(hx) + " " + hx.isSettled()); }
    public static void main(String[] args) {
        Category hmeal = new Meal(new Money(3000)), hroom = new Lodging(new Money(12000), new Money(1500)), hcar = new Mileage(new Money(30)), hhost = new Hospitality();
        Receipt hr1 = new Receipt(hmeal, new Money(4500), 2, 5), hr2 = new Receipt(hmeal, new Money(9000), 2, 5);
        Receipt hr3 = new Receipt(hroom, new Money(30000), 2, 10), hr4 = new Receipt(hroom, new Money(15000), 2, 10), hr5 = new Receipt(hroom, new Money(1000), 1, 10);
        Receipt hr6 = new Receipt(hcar, new Money(0), 150, 3), hr7 = new Receipt(hcar, new Money(0), 350, 3);
        Receipt hr8 = new Receipt(hhost, new Money(10000), 1, 90), hr9 = new Receipt(hhost, new Money(10000), 1, 91);
        for (Receipt hr : List.of(hr1, hr2, hr3, hr4, hr5, hr6, hr7, hr8, hr9)) {
            System.out.println(hr.refund().cents());
        }
        Claim hsmall = new Claim("EMP1", List.of(hr1, hr6), new Money(2000));
        Claim hlarge = new Claim("EMP1", List.of(hr3, hr7, hr8, hr9), new Money(0));
        Claim hzero = new Claim("EMP1", List.of(hr9), new Money(500));
        Claim hover = new Claim("EMP1", List.of(hr1), new Money(9000));
        for (Claim hc : List.of(hsmall, hlarge, hzero, hover)) {
            System.out.println(hc.reimbursable().cents() + " " + hc.payout().cents());
        }
        ClaimStatus hdraft = new Draft(), hopen = new Submitted("EMP1", 10), hdone = new Approved("BOSS", 12), hno = new Rejected("LATE");
        Authority hlead = new TeamLead(new Money(10000)), hdir = new Director();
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
        System.out.println(ApprovalDesk.payable(hdone, hsmall).cents());
        System.out.println(ApprovalDesk.payable(hopen, hsmall).cents());
        System.out.println(ApprovalDesk.payable(hno, hsmall).cents());
        System.out.println(new Submitted("EMP1", 10).isOverdue(24));
        System.out.println(new Submitted("EMP1", 10).isOverdue(25));
        System.out.println(new Approved("BOSS", 12).paymentDay());
    }
}
