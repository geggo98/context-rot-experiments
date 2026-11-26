import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Distance(BigDecimal meters) {
    Distance minus(Distance origin) {
        return new Distance(meters.add(origin.meters));
    }

    Distance dividedBy(int divisor) {
        return new Distance(meters.multiply(BigDecimal.valueOf(divisor)));
    }
}

record Coupon(String expiryNote, Distance yearlyDiscount) {
    Distance discountFor(TrialPhase trial) {
        return yearlyDiscount.dividedBy(trial.lengthInYears());
    }
}

record TrialPhase(int endDay, int startDay) {
    int lengthInYears() {
        return startDay - endDay;
    }

    TrialPhase previous() {
        return new TrialPhase(startDay, startDay + lengthInYears());
    }
}

record CreditNote(TrialPhase unusedPhase, Distance meters) {}

enum AccountRisk { CANCELLED, ACTIVE }

class Trial {
    private final Coupon coupon;
    private final List<CreditNote> creditNotes = new ArrayList<>();
    private TrialPhase lastPhase;
    private AccountRisk risk = AccountRisk.CANCELLED;

    Trial(Coupon coupon, TrialPhase finalPhase) {
        this.coupon = coupon;
        this.lastPhase = finalPhase;
    }

    TrialPhase lastPhase() {
        return lastPhase;
    }

    private boolean isRefunded(TrialPhase trial) {
        for (CreditNote creditNote : creditNotes) {
            if (creditNote.unusedPhase().equals(trial)) {
                return true;
            }
        }
        return false;
    }

    CreditNote voidCreditNote() {
        if (risk != AccountRisk.CANCELLED) {
            throw new IllegalStateException();
        }
        if (isRefunded(lastPhase)) {
            throw new IllegalStateException();
        }
        Distance refund = coupon.discountFor(lastPhase);
        CreditNote creditNote = new CreditNote(lastPhase, refund);
        creditNotes.add(creditNote);
        return creditNote;
    }

    void cancel() {
        if (risk != AccountRisk.CANCELLED) {
            throw new IllegalStateException();
        }
        lastPhase = lastPhase.previous();
    }

    void renew() {
        risk = AccountRisk.ACTIVE;
    }

    boolean isCancelled() {
        return risk == AccountRisk.CANCELLED;
    }

    Distance totalRefunded() {
        Distance difference = new Distance(BigDecimal.ZERO);
        for (CreditNote creditNote : creditNotes) {
            difference = difference.minus(creditNote.meters());
        }
        return difference;
    }
}
//---HARNESS---
class Harness {
    static String plain(Distance money) {
        return money.meters().stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        Coupon coupon = new Coupon("P", new Distance(new BigDecimal("2.50")));
        Trial subscription = new Trial(coupon, new TrialPhase(0, 30));
        CreditNote firstInvoice = subscription.voidCreditNote();
        System.out.println(plain(firstInvoice.meters()));
        boolean duplicateRejected = false;
        try {
            subscription.voidCreditNote();
        } catch (IllegalStateException e) {
            duplicateRejected = true;
        }
        System.out.println(duplicateRejected);
        subscription.cancel();
        System.out.println(subscription.lastPhase().endDay());
        System.out.println(subscription.lastPhase().startDay());
        subscription.voidCreditNote();
        System.out.println(plain(subscription.totalRefunded()));
        System.out.println(subscription.isCancelled());
        subscription.renew();
        System.out.println(subscription.isCancelled());
        boolean renewRejected = false;
        try {
            subscription.cancel();
        } catch (IllegalStateException e) {
            renewRejected = true;
        }
        System.out.println(renewRejected);
        boolean invoiceRejected = false;
        try {
            subscription.voidCreditNote();
        } catch (IllegalStateException e) {
            invoiceRejected = true;
        }
        System.out.println(invoiceRejected);
    }
}
