import java.util.ArrayList;
import java.util.List;

record DueDate(int day) {
    boolean isPassedOn(int currentDay) {
        return currentDay > day;
    }

    int daysLateOn(int checkDay) {
        return Math.max(0, checkDay - day);
    }
}

class BookCopy {
    private final String barcode;
    private boolean onLoan = false;

    BookCopy(String barcode) {
        this.barcode = barcode;
    }

    boolean isOnLoan() {
        return onLoan;
    }

    void checkOut() {
        onLoan = true;
    }

    void checkIn() {
        onLoan = false;
    }
}

class Loan {
    private static final int FEE_PER_DAY = 5;

    private final BookCopy copy;
    private final DueDate dueDate;
    private Integer returnedOn;

    Loan(BookCopy copy, DueDate dueDate) {
        this.copy = copy;
        this.dueDate = dueDate;
    }

    void close(int handedInOn) {
        if (returnedOn != null) {
            throw new IllegalStateException();
        }
        returnedOn = handedInOn;
        copy.checkIn();
    }

    boolean isOverdueOn(int referenceDay) {
        return returnedOn == null && dueDate.isPassedOn(referenceDay);
    }

    int lateFeeOn(int billingDay) {
        int cutoff = returnedOn == null ? billingDay : returnedOn;
        return dueDate.daysLateOn(cutoff) * FEE_PER_DAY;
    }
}

class Member {
    private static final int LOAN_DAYS = 14;

    private final String memberId;
    private final int loanLimit;
    private final List<Loan> loans = new ArrayList<>();

    Member(String memberId, int loanLimit) {
        this.memberId = memberId;
        this.loanLimit = loanLimit;
    }

    Loan borrow(BookCopy volume, int pickupDay) {
        if (loans.size() >= loanLimit) {
            throw new IllegalStateException();
        }
        if (volume.isOnLoan()) {
            throw new IllegalStateException();
        }
        volume.checkOut();
        DueDate returnBy = new DueDate(pickupDay + LOAN_DAYS);
        Loan lending = new Loan(volume, returnBy);
        loans.add(lending);
        return lending;
    }

    void giveBack(Loan lending, int dropOffDay) {
        lending.close(dropOffDay);
        loans.remove(lending);
    }

    int openLoans() {
        return loans.size();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Member reader = new Member("M", 2);
        BookCopy first = new BookCopy("X");
        BookCopy second = new BookCopy("Y");
        BookCopy third = new BookCopy("Z");
        Loan loan = reader.borrow(first, 10);
        System.out.println(loan.isOverdueOn(20));
        System.out.println(loan.isOverdueOn(30));
        System.out.println(loan.lateFeeOn(20));
        System.out.println(loan.lateFeeOn(30));
        reader.borrow(second, 11);
        System.out.println(reader.openLoans());
        boolean limitRejected = false;
        try {
            reader.borrow(third, 12);
        } catch (IllegalStateException e) {
            limitRejected = true;
        }
        System.out.println(limitRejected);
        Member other = new Member("N", 1);
        boolean takenRejected = false;
        try {
            other.borrow(first, 12);
        } catch (IllegalStateException e) {
            takenRejected = true;
        }
        System.out.println(takenRejected);
        reader.giveBack(loan, 27);
        System.out.println(reader.openLoans());
        System.out.println(loan.isOverdueOn(40));
        System.out.println(loan.lateFeeOn(40));
        boolean doubleReturnRejected = false;
        try {
            reader.giveBack(loan, 28);
        } catch (IllegalStateException e) {
            doubleReturnRejected = true;
        }
        System.out.println(doubleReturnRejected);
        other.borrow(first, 41);
        System.out.println(other.openLoans());
    }
}
