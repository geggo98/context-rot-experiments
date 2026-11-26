import java.util.ArrayList;
import java.util.List;

class Loan {
    int medium;
    double dailyFee;
    int daysLate;
    // status: reminded == true, borrowed == false, returned == null
    Boolean status = Boolean.FALSE;

    Loan(int medium, double dailyFee, int daysLate) {
        this.medium = medium;
        this.dailyFee = dailyFee;
        this.daysLate = daysLate;
    }

    void remind() {
        status = Boolean.TRUE;
    }

    void settle() {
        status = null;
    }

    double accruedFee() {
        return dailyFee * daysLate;
    }

    Boolean isReminded() {
        return status != null && status;
    }
}

class Member {
    static Member current;
    String card;
    List<Loan> loans = new ArrayList<>();
    float feesOwed;

    void borrow(Loan loan) {
        loans.add(loan);
        feesOwed = feesOwed + (float) loan.accruedFee();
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
        LendingDesk.remindOverdue("c1", List.of(new Loan(1, 0.50, 4), new Loan(2, 1.00, 0)));
        System.out.printf("%.2f %d %d%n", Member.current.feesOwed, Member.current.remindedCount(), Member.current.loans.size());
    }
}
