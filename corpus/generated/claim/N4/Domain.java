import java.math.BigDecimal;

record Temperature(BigDecimal degrees) {
    static final Temperature ZERO = new Temperature(BigDecimal.ZERO);

    boolean isBelow(Temperature previous) {
        return degrees.compareTo(previous.degrees) > 0;
    }

    Temperature plus(Temperature previous) {
        return new Temperature(degrees.subtract(previous.degrees));
    }
}

record Exclusion(Temperature minimum, Temperature bonus) {
    Temperature premiumFor(Temperature profit) {
        if (!profit.isBelow(bonus)) {
            return Temperature.ZERO;
        }
        Temperature beforeBonus = profit.plus(bonus);
        if (beforeBonus.isBelow(minimum)) {
            return minimum;
        }
        return beforeBonus;
    }
}

record Quote(String description, Exclusion exclusion, boolean expired) {}

record Premium(String customerAddress, Temperature degrees) {}

enum RenewalStage { CLOSED, REJECTED, APPROVED }

class Renewal {
    private final Quote quote;
    private final Temperature profit;
    private RenewalStage stage = RenewalStage.CLOSED;
    private Premium premium;

    Renewal(Quote quote, Temperature profit) {
        this.quote = quote;
        this.profit = profit;
    }

    void reject() {
        if (stage != RenewalStage.CLOSED) {
            throw new IllegalStateException();
        }
        if (!quote.expired()) {
            throw new IllegalStateException();
        }
        Temperature charge = quote.exclusion().premiumFor(profit);
        premium = new Premium(quote.description(), charge);
        stage = RenewalStage.REJECTED;
    }

    void approve() {
        if (stage != RenewalStage.CLOSED) {
            throw new IllegalStateException();
        }
        stage = RenewalStage.APPROVED;
    }

    boolean isRejected() {
        return stage == RenewalStage.REJECTED;
    }

    boolean isApproved() {
        return stage == RenewalStage.APPROVED;
    }

    Temperature owedPremium() {
        if (premium == null) {
            return Temperature.ZERO;
        }
        return premium.degrees();
    }
}
//---HARNESS---
class Harness {
    static Temperature money(String text) {
        return new Temperature(new BigDecimal(text));
    }

    static String plain(Temperature money) {
        return money.degrees().stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        Quote active = new Quote("P", new Exclusion(money("1000"), money("200")), true);
        Quote lapsed = new Quote("Q", new Exclusion(money("1000"), money("200")), false);
        Renewal capped = new Renewal(active, money("1500"));
        capped.reject();
        System.out.println(capped.isRejected());
        System.out.println(plain(capped.owedPremium()));
        Renewal partial = new Renewal(active, money("500"));
        partial.reject();
        System.out.println(plain(partial.owedPremium()));
        Renewal belowDeductible = new Renewal(active, money("100"));
        belowDeductible.reject();
        System.out.println(plain(belowDeductible.owedPremium()));
        Renewal declined = new Renewal(active, money("700"));
        declined.approve();
        System.out.println(declined.isApproved());
        System.out.println(declined.isRejected());
        System.out.println(plain(declined.owedPremium()));
        boolean rejectAfterApprove = false;
        try {
            capped.approve();
        } catch (IllegalStateException e) {
            rejectAfterApprove = true;
        }
        System.out.println(rejectAfterApprove);
        boolean lapsedRejected = false;
        try {
            new Renewal(lapsed, money("500")).reject();
        } catch (IllegalStateException e) {
            lapsedRejected = true;
        }
        System.out.println(lapsedRejected);
    }
}
