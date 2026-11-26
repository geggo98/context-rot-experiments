import java.util.ArrayList;
import java.util.List;

record DueDate(int day) {
    boolean isPassedOn(int today) {
        return ⟦s01:cond⟧today > day;
    }

    int daysLateOn(int today) {
        return ⟦s02:return⟧Math.max(0, today - day);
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

    int lateFeeOn(int today) {
        int lastDay = returnedOn == null ⟦s03:syntax⟧? today : returnedOn;
        return dueDate.⟦s04:call⟧daysLateOn(lastDay) * FEE_PER_DAY;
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

    Loan borrow(⟦s05:type⟧BookCopy copy, int today) {
        if (loans.size() >= loanLimit) {
            throw new IllegalStateException();
        }
        if (copy.⟦s06:cond⟧isOnLoan()) {
            throw new IllegalStateException();
        }
        copy.⟦s07:call⟧checkOut();
        DueDate dueDate = new DueDate(⟦s08:arg⟧today + LOAN_DAYS);
        ⟦s09:type⟧Loan loan = new Loan(copy, dueDate);
        loans.add(loan⟦s10:syntax⟧);
        return loan;
    }

    void giveBack(Loan loan, int today) {
        loan.⟦s11:call⟧close(⟦s12:arg⟧today);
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
