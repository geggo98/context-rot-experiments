import java.math.BigDecimal;
import java.util.List;

record Fee(BigDecimal euros) {
    Fee plus(Fee other) {
        return new Fee(euros.add(other.euros));
    }
}

record MediumId(String code) {}

record CardNumber(String digits) {}

sealed interface LoanStatus permits OnLoan, Returned, Lost {}
record OnLoan() implements LoanStatus {}
record Returned() implements LoanStatus {}
record Lost() implements LoanStatus {}

record Loan(MediumId medium, Fee fee, LoanStatus status) {}

record Member(CardNumber card, List<Loan> loans) {
    Fee openFees() {
        return loans.stream().map(Loan::fee).reduce(new Fee(BigDecimal.ZERO), Fee::plus);
    }

    boolean mayBorrow() {
        return loans.stream().noneMatch(loan -> loan.status() instanceof Lost);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Member member = new Member(new CardNumber("c1"), List.of(new Loan(new MediumId("b1"), new Fee(new BigDecimal("1.50")), new OnLoan()), new Loan(new MediumId("b2"), new Fee(new BigDecimal("0.75")), new Returned())));
        System.out.printf("%.2f %b%n", member.openFees().euros(), member.mayBorrow());
    }
}
