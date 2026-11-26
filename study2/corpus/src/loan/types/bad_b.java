import java.util.List;

record Fee(double euros) {
    Fee plus(Fee other) {
        return new Fee(euros + other.euros);
    }
}

// status: returned == true, on loan == false, lost == null
record Loan(int medium, Fee fee, Boolean status) {}

record Member(int card, List<Loan> loans) {
    float openFees() {
        return (float) loans.stream().map(Loan::fee).reduce(new Fee(0), Fee::plus).euros();
    }

    Boolean mayBorrow() {
        return loans.stream().noneMatch(loan -> loan.status() == null);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Member member = new Member(1, List.of(new Loan(1, new Fee(1.50), Boolean.FALSE), new Loan(2, new Fee(0.75), Boolean.TRUE)));
        System.out.printf("%.2f %b%n", member.openFees(), member.mayBorrow());
    }
}
