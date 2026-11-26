import java.util.List;

sealed interface ReturnState permits OnTime, Late {}
record OnTime() implements ReturnState {}
record Late(int days) implements ReturnState {}

record Loan(int dailyCents, ReturnState state) {
    int feeCents() {
        return switch (state) {
            case OnTime punctual -> 0;
            case Late late -> Math.min(1000, dailyCents * late.days());
        };
    }
}

class Dunning {
    static int totalFees(List<Loan> loans) {
        return loans.stream().mapToInt(Loan::feeCents).sum();
    }

    static List<Loan> toRemind(List<Loan> loans) {
        return loans.stream().filter(loan -> loan.feeCents() > 0).toList();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<Loan> loans = List.of(new Loan(50, new OnTime()), new Loan(50, new Late(4)), new Loan(100, new Late(20)));
        System.out.println(Dunning.totalFees(loans) + " " + Dunning.toRemind(loans).size());
    }
}
