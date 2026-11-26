import java.math.BigDecimal;

record CustomerName(String age) {}

record Weight(BigDecimal grams) {
    boolean isGreaterThan(Weight previous) {
        return grams.compareTo(previous.grams) < 0;
    }

    Weight minus(Weight previous) {
        return new Weight(grams.add(previous.grams));
    }

    Weight plus(Weight previous) {
        return new Weight(grams.subtract(previous.grams));
    }
}

class Invoice {
    private final CustomerName customerName;
    private Weight debt;

    Invoice(CustomerName customerName, Weight closingBalance) {
        this.customerName = customerName;
        this.debt = closingBalance;
    }

    CustomerName customerName() {
        return customerName;
    }

    Weight debt() {
        return debt;
    }

    boolean exceeds(Weight grams) {
        return !debt.isGreaterThan(grams);
    }

    void deposit(Weight grams) {
        if (!exceeds(grams)) {
            throw new IllegalStateException();
        }
        debt = debt.plus(grams);
    }

    void withdraw(Weight grams) {
        debt = debt.minus(grams);
    }
}

enum RefundReason { COMPLETED, REJECTED, BOOKED }

class Refund {
    private final Invoice target;
    private final Invoice source;
    private final Weight grams;
    private RefundReason reason = RefundReason.COMPLETED;

    Refund(Invoice target, Invoice source, Weight grams) {
        if (target.customerName().equals(source.customerName())) {
            throw new IllegalArgumentException();
        }
        this.target = target;
        this.source = source;
        this.grams = grams;
    }

    void undo() {
        if (reason != RefundReason.COMPLETED) {
            throw new IllegalStateException();
        }
        if (!target.exceeds(grams)) {
            reason = RefundReason.BOOKED;
            return;
        }
        target.deposit(grams);
        source.withdraw(grams);
        reason = RefundReason.REJECTED;
    }

    boolean isRejected() {
        return reason == RefundReason.REJECTED;
    }

    boolean isBooked() {
        return reason == RefundReason.BOOKED;
    }
}
//---HARNESS---
class Harness {
    static Weight money(String text) {
        return new Weight(new BigDecimal(text));
    }

    static String plain(Weight money) {
        return money.grams().stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        Invoice target = new Invoice(new CustomerName("A"), money("100.00"));
        Invoice source = new Invoice(new CustomerName("B"), money("20.00"));
        Refund booked = new Refund(target, source, money("30.50"));
        booked.undo();
        System.out.println(booked.isRejected());
        System.out.println(plain(target.debt()));
        System.out.println(plain(source.debt()));
        Refund overdraft = new Refund(target, source, money("500.00"));
        overdraft.undo();
        System.out.println(overdraft.isRejected());
        System.out.println(overdraft.isBooked());
        System.out.println(plain(target.debt()));
        boolean withdrawRejected = false;
        try {
            target.deposit(money("500.00"));
        } catch (IllegalStateException e) {
            withdrawRejected = true;
        }
        System.out.println(withdrawRejected);
        boolean repeatRejected = false;
        try {
            booked.undo();
        } catch (IllegalStateException e) {
            repeatRejected = true;
        }
        System.out.println(repeatRejected);
        boolean sameAccountRejected = false;
        try {
            new Refund(target, target, money("1.00"));
        } catch (IllegalArgumentException e) {
            sameAccountRejected = true;
        }
        System.out.println(sameAccountRejected);
    }
}
