import java.util.ArrayList;
import java.util.List;

class Loan {
    String medium;
    int weeks;
}

class Member {
    static Member current = new Member();
    List<Loan> loans = new ArrayList<>();
    int weeksOnLoan;

    void renewAll() {
        weeksOnLoan = 0;
        for (Loan loan : loans) {
            loan.weeks += 2;
            weeksOnLoan += loan.weeks;
        }
    }
}

class LendingDesk {
    static void checkOut() throws InterruptedException {
        Thread clerk = new Thread(() -> {
            Loan shared = new Loan();
            shared.medium = "b1";
            shared.weeks = 3;
            Member.current.loans.add(shared);
            shared = new Loan();
            shared.medium = "b2";
            shared.weeks = 4;
            Member.current.loans.add(shared);
            Member.current.renewAll();
        });
        clerk.start();
        clerk.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        LendingDesk.checkOut();
        System.out.println(Member.current.weeksOnLoan);
    }
}
