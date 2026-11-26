import java.util.ArrayList;
import java.util.List;

record Loan(String medium, int weeks) {
    Loan renewed() {
        return new Loan(medium, weeks + 2);
    }
}

record Member(String card, List<Loan> loans) {
    Member {
        loans = List.copyOf(loans);
    }

    Member borrow(Loan loan) {
        List<Loan> extended = new ArrayList<>(loans);
        extended.add(loan);
        return new Member(card, extended);
    }

    Member renewAll() {
        return new Member(card, loans.stream().map(Loan::renewed).toList());
    }

    int weeksOnLoan() {
        return loans.stream().mapToInt(Loan::weeks).sum();
    }
}

class LendingDesk {
    static Member checkOut(Member member) {
        return member.borrow(new Loan("b1", 3)).borrow(new Loan("b2", 4)).renewAll();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        System.out.println(LendingDesk.checkOut(new Member("c1", List.of())).weeksOnLoan());
    }
}
