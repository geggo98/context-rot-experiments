import java.util.ArrayList;
import java.util.List;

record DueDate(int day) {
    // True when the given day lies after the due day.
    boolean isPassedOn(int today) {
        return today > day;
    }

    // Days past the due day, never negative.
    int daysLateOn(int today) {
        return Math.max(0, today - day);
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

    // Marks the copy as lent out.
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

    // Records the return day and makes the copy available; a second return is rejected.
    void close(int today) {
        if (returnedOn != null) {
            throw new IllegalStateException();
        }
        returnedOn = today;
        copy.checkIn();
    }

    boolean isOverdueOn(int today) {
        return returnedOn == null && dueDate.isPassedOn(today);
    }

    // The fee stops growing on the day the copy was returned.
    int lateFeeOn(int today) {
        int lastDay = returnedOn == null ? today : returnedOn;
        return dueDate.daysLateOn(lastDay) * FEE_PER_DAY;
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

    // Rejected when the member reached the limit or the copy is already lent out.
    Loan borrow(BookCopy copy, int today) {
        if (loans.size() >= loanLimit) {
            throw new IllegalStateException();
        }
        if (copy.isOnLoan()) {
            throw new IllegalStateException();
        }
        copy.checkOut();
        DueDate dueDate = new DueDate(today + LOAN_DAYS);
        Loan loan = new Loan(copy, dueDate);
        loans.add(loan);
        return loan;
    }

    // Closes the loan and removes it from the member's open loans.
    void giveBack(Loan loan, int today) {
        loan.close(today);
        loans.remove(loan);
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
