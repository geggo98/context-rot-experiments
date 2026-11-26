import java.util.List;

/**
 * An amount of money in whole cents. Integer arithmetic keeps sums exact;
 * percentages round down because integer division truncates.
 */
record Money(int cents) {
    static final Money NONE = new Money(0);
    static final int WHOLE_PERCENT = 100;
    Money plus(Money that) { return new Money(cents + that.cents); }
    // Subtraction that never goes negative: a deduction can at most cancel the amount.
    Money minusFloored(Money that) { return new Money(Math.max(cents - that.cents, 0)); }
    Money times(int quantity) { return new Money(cents * quantity); }
    Money percent(int share) { return new Money(cents * share / WHOLE_PERCENT); }
    Money atMost(Money cap) { return exceeds(cap) ? cap : this; }
    boolean exceeds(Money that) { return cents > that.cents; }
}

/**
 * Expense category with its own reimbursement rule. The meaning of
 * {@code quantity} depends on the category: persons, nights or kilometres.
 */
sealed interface Category permits Meal, Lodging, Mileage, Hospitality {
    Money allowance(Money gross, int quantity);
}
// Meals are refunded as spent, but no more than the per-person limit times the number of persons.
record Meal(Money perPerson) implements Category {
    public Money allowance(Money gross, int quantity) { return gross.atMost(perPerson.times(quantity)); }
}
/**
 * Hotel stays: breakfast is not reimbursable, so its flat price per night is
 * deducted first; the remaining room price is capped at the per-night limit.
 */
record Lodging(Money perNight, Money breakfast) implements Category {
    public Money allowance(Money gross, int quantity) {
        Money roomOnly = gross.minusFloored(breakfast.times(quantity));
        return roomOnly.atMost(perNight.times(quantity));
    }
}
/**
 * Travel by private car, paid per kilometre regardless of the receipt amount.
 * The first 200 km get the full rate, every further kilometre 60 % of it.
 */
record Mileage(Money perKilometre) implements Category {
    static final int FULL_RATE_KILOMETRES = 200;
    static final int REDUCED_PERCENT = 60;
    public Money allowance(Money gross, int quantity) {
        int fullRate = Math.min(quantity, FULL_RATE_KILOMETRES);
        int reducedRate = quantity - fullRate;
        return perKilometre.times(fullRate).plus(perKilometre.percent(REDUCED_PERCENT).times(reducedRate));
    }
}
// Business entertainment: only 70 % of the gross amount is deductible, independent of quantity.
record Hospitality() implements Category {
    static final int DEDUCTIBLE_PERCENT = 70;
    public Money allowance(Money gross, int quantity) { return gross.percent(DEDUCTIBLE_PERCENT); }
}

// Receipts older than 90 days are refunded with nothing; otherwise the category rule decides.
record Receipt(Category category, Money gross, int quantity, int ageDays) {
    static final int MAX_AGE_DAYS = 90;
    boolean isExpired() { return ageDays > MAX_AGE_DAYS; }
    Money refund() { return isExpired() ? Money.NONE : category.allowance(gross, quantity); }
}

/**
 * Lifecycle of a claim: Draft, then Submitted, then either Approved or Rejected.
 * Approved and Rejected are final. Days are plain day numbers.
 */
sealed interface ClaimStatus permits Draft, Submitted, Approved, Rejected {
    default boolean isSettled() { return this instanceof Approved || this instanceof Rejected; }
}
record Draft() implements ClaimStatus {}
// A submitted claim should be decided within 14 days; after that it is overdue.
record Submitted(String claimant, int submittedOn) implements ClaimStatus {
    static final int REVIEW_DAYS = 14;
    boolean isOverdue(int today) { return today - submittedOn > REVIEW_DAYS; }
}
// An approved claim is paid 30 days after the decision.
record Approved(String approver, int decidedOn) implements ClaimStatus {
    static final int PAYMENT_TERM_DAYS = 30;
    int paymentDay() { return decidedOn + PAYMENT_TERM_DAYS; }
}
record Rejected(String reason) implements ClaimStatus {}

// Signing authority: a team lead approves totals up to and including the limit, a director any amount.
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
    // The advance is offset against the refund; an advance larger than the refund yields zero, not a debt.
    Money payout() { return reimbursable().minusFloored(advance); }
    boolean isWorthFiling() { return reimbursable().exceeds(Money.NONE); }
}

/**
 * State transitions of a claim. A transition that is not allowed in the
 * current state returns the status unchanged instead of failing.
 */
final class ApprovalDesk {
    // Only a draft with a positive refund can be submitted.
    static ClaimStatus submit(ClaimStatus status, Claim claim, int today) {
        return status instanceof Draft && claim.isWorthFiling() ? new Submitted(claim.claimant(), today) : status;
    }
    /**
     * Four-eyes principle: nobody approves their own claim. The authority limit
     * is checked against the reimbursable total, before the advance is deducted.
     */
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
    // Money is paid only for approved claims, and then only the payout after the advance.
    static Money payable(ClaimStatus status, Claim claim) {
        return status instanceof Approved ? claim.payout() : Money.NONE;
    }
}
