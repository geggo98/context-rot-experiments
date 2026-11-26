import java.util.ArrayList;
import java.util.List;

// status: reminded == true, borrowed == false, returned == null
record Loan(int medium, double dailyFee, int daysLate, Boolean status) {
    Loan remind() {
        return new Loan(medium, dailyFee, daysLate, Boolean.TRUE);
    }

    Loan settle() {
        return new Loan(medium, dailyFee, daysLate, null);
    }

    double accruedFee() {
        return dailyFee * daysLate;
    }

    Boolean isReminded() {
        return status != null && status;
    }
}

record Member(String card, List<Loan> loans) {
    Member {
        loans = List.copyOf(loans);
    }

    static Member enrolled(String card) {
        return new Member(card, List.of());
    }

    Member borrow(Loan loan) {
        List<Loan> extended = new ArrayList<>(loans);
        extended.add(loan);
        return new Member(card, extended);
    }

    float feesOwed() {
        return (float) loans.stream().mapToDouble(Loan::accruedFee).sum();
    }

    long remindedCount() {
        return loans.stream().filter(Loan::isReminded).count();
    }
}

class LendingDesk {
    static Member remindOverdue(String card, List<Loan> loans) {
        Member member = Member.enrolled(card);
        for (Loan loan : loans) {
            member = member.borrow(loan.daysLate() > 0 ? loan.remind() : loan);
        }
        return member;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Member member = LendingDesk.remindOverdue("c1", List.of(new Loan(1, 0.50, 4, Boolean.FALSE), new Loan(2, 1.00, 0, Boolean.FALSE)));
        System.out.printf("%.2f %d %d%n", member.feesOwed(), member.remindedCount(), member.loans().size());
    }
}
