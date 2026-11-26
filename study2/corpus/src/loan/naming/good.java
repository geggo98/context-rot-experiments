import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

record LateFee(BigDecimal euros) {
    LateFee increasedBy(LateFee surcharge) {
        return new LateFee(euros.add(surcharge.euros));
    }

    LateFee forDays(long overdueDays) {
        return new LateFee(euros.multiply(BigDecimal.valueOf(overdueDays)));
    }
}

record Medium(String signature, LateFee dailyFee) {}

record Loan(Medium medium, LocalDate dueDate) {
    long daysOverdue(LocalDate returnedOn) {
        return Math.max(0, ChronoUnit.DAYS.between(dueDate, returnedOn));
    }

    LateFee feeOn(LocalDate returnedOn) {
        return medium.dailyFee().forDays(daysOverdue(returnedOn));
    }
}

record Member(String cardNumber, List<Loan> loans) {
    LateFee feesOwed(LocalDate today) {
        LateFee owed = new LateFee(BigDecimal.ZERO);
        for (Loan loan : loans) {
            owed = owed.increasedBy(loan.feeOn(today));
        }
        return owed;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Member member = new Member("c1", List.of(new Loan(new Medium("b1", new LateFee(new BigDecimal("0.50"))), LocalDate.of(2024, 3, 1)), new Loan(new Medium("d1", new LateFee(new BigDecimal("1.00"))), LocalDate.of(2024, 3, 20))));
        System.out.println(member.feesOwed(LocalDate.of(2024, 3, 11)).euros());
    }
}
