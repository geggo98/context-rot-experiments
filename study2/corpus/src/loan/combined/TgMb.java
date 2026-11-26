import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record LateFee(BigDecimal euros) {
    LateFee increasedBy(LateFee surcharge) {
        return new LateFee(euros.add(surcharge.euros));
    }

    LateFee forDays(int days) {
        return new LateFee(euros.multiply(BigDecimal.valueOf(days)));
    }
}

record MediumId(String code) {}

sealed interface LoanStatus permits Borrowed, Reminded, Returned {}
record Borrowed() implements LoanStatus {}
record Reminded() implements LoanStatus {}
record Returned() implements LoanStatus {}

class Loan {
    MediumId medium;
    LateFee dailyFee;
    int daysLate;
    LoanStatus status = new Borrowed();

    Loan(MediumId medium, LateFee dailyFee, int daysLate) {
        this.medium = medium;
        this.dailyFee = dailyFee;
        this.daysLate = daysLate;
    }

    void remind() {
        status = new Reminded();
    }

    void settle() {
        status = new Returned();
    }

    LateFee accruedFee() {
        return dailyFee.forDays(daysLate);
    }

    boolean isReminded() {
        return status instanceof Reminded;
    }
}

class Member {
    static Member current;
    String card;
    List<Loan> loans = new ArrayList<>();
    LateFee feesOwed = new LateFee(BigDecimal.ZERO);

    void borrow(Loan loan) {
        loans.add(loan);
        feesOwed = feesOwed.increasedBy(loan.accruedFee());
    }

    int remindedCount() {
        int count = 0;
        for (Loan loan : loans) {
            if (loan.isReminded()) {
                count = count + 1;
            }
        }
        return count;
    }
}

class LendingDesk {
    static void remindOverdue(String card, List<Loan> loans) throws InterruptedException {
        Member.current = new Member();
        Member.current.card = card;
        Thread worker = new Thread(() -> {
            for (Loan loan : loans) {
                if (loan.daysLate > 0) {
                    loan.remind();
                }
                Member.current.borrow(loan);
            }
        });
        worker.start();
        worker.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        LendingDesk.remindOverdue("c1", List.of(new Loan(new MediumId("a"), new LateFee(new BigDecimal("0.50")), 4), new Loan(new MediumId("b"), new LateFee(new BigDecimal("1.00")), 0)));
        System.out.printf("%.2f %d %d%n", Member.current.feesOwed.euros(), Member.current.remindedCount(), Member.current.loans.size());
    }
}
