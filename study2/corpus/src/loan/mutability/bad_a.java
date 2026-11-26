import java.util.ArrayList;
import java.util.List;

class Loan {
    String medium;
    int weeks;

    void setMedium(String title) {
        medium = title;
    }

    void setWeeks(int count) {
        weeks = count;
    }
}

class Member {
    String card;
    List<Loan> loans = new ArrayList<>();

    void renewAll() {
        for (Loan loan : loans) {
            loan.setWeeks(loan.weeks + 2);
        }
    }

    int weeksOnLoan() {
        return loans.stream().mapToInt(loan -> loan.weeks).sum();
    }
}

class LendingDesk {
    static void checkOut(Member member) {
        Loan first = new Loan();
        first.setMedium("b1");
        first.setWeeks(3);
        member.loans.add(first);
        Loan second = new Loan();
        second.setMedium("b2");
        second.setWeeks(4);
        member.loans.add(second);
        member.renewAll();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        Member member = new Member();
        LendingDesk.checkOut(member);
        System.out.println(member.weeksOnLoan());
    }
}
