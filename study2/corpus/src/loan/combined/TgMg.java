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

record Loan(MediumId medium, LateFee dailyFee, int daysLate, LoanStatus status) {
    Loan remind() {
        return new Loan(medium, dailyFee, daysLate, new Reminded());
    }

    Loan settle() {
        return new Loan(medium, dailyFee, daysLate, new Returned());
    }

    LateFee accruedFee() {
        return dailyFee.forDays(daysLate);
    }

    boolean isReminded() {
        return status instanceof Reminded;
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

    LateFee feesOwed() {
        return loans.stream().map(Loan::accruedFee).reduce(new LateFee(BigDecimal.ZERO), LateFee::increasedBy);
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
        Member member = LendingDesk.remindOverdue("c1", List.of(new Loan(new MediumId("a"), new LateFee(new BigDecimal("0.50")), 4, new Borrowed()), new Loan(new MediumId("b"), new LateFee(new BigDecimal("1.00")), 0, new Borrowed())));
        System.out.printf("%.2f %d %d%n", member.feesOwed().euros(), member.remindedCount(), member.loans().size());
    }
}
