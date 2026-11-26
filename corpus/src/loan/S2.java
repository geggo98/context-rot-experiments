import java.util.ArrayList;
import java.util.List;

class LibraryManager {
    private static final int LOAN_DAYS = 14;
    private static final int FEE_PER_DAY = 5;

    private final List<String> barcodes = new ArrayList<>();
    private final List<Boolean> copyOnLoan = new ArrayList<>();
    private final List<String> memberIds = new ArrayList<>();
    private final List<Integer> loanLimits = new ArrayList<>();
    private final List<Integer> openLoanCounts = new ArrayList<>();
    private final List<Integer> loanMembers = new ArrayList<>();
    private final List<Integer> loanCopies = new ArrayList<>();
    private final List<Integer> dueDates = new ArrayList<>();
    private final List<Integer> returnedDays = new ArrayList<>();
    private int newslettersSent = 0;

    int addCopy(String barcode) {
        barcodes.add(barcode);
        copyOnLoan.add(false);
        return barcodes.size() - 1;
    }

    int addMember(String memberId, int loanLimit) {
        memberIds.add(memberId);
        loanLimits.add(loanLimit);
        openLoanCounts.add(0);
        return memberIds.size() - 1;
    }

    boolean isOverdue(int loan, int today) {
        return returnedDays.get(loan) == null && ⟦s01:cond⟧today > dueDates.get(loan);
    }

    int daysLate(int loan, int today) {
        return ⟦s02:return⟧Math.max(0, today - dueDates.get(loan));
    }

    void sendNewsletter() {
        newslettersSent++;
    }

    int lateFee(int loan, int today) {
        int lastDay = returnedDays.get(loan) == null ⟦s03:syntax⟧? today : returnedDays.get(loan);
        return ⟦s04:call⟧daysLate(loan, lastDay) * FEE_PER_DAY;
    }

    int borrow(int member, ⟦s05:type⟧int copy, int today) {
        if (openLoanCounts.get(member) >= loanLimits.get(member)) {
            throw new IllegalStateException();
        }
        if (copyOnLoan.⟦s06:cond⟧get(copy)) {
            throw new IllegalStateException();
        }
        copyOnLoan.⟦s07:call⟧set(copy, true);
        int dueDate = ⟦s08:arg⟧today + LOAN_DAYS;
        ⟦s09:type⟧int loan = loanCopies.size();
        loanCopies.add(copy);
        dueDates.add(dueDate);
        returnedDays.add(null);
        loanMembers.add(member⟦s10:syntax⟧);
        openLoanCounts.set(member, openLoanCounts.get(member) + 1);
        return loan;
    }

    int exportCatalogSize() {
        return barcodes.size();
    }

    void giveBack(int loan, int today) {
        if (returnedDays.get(loan) != null) {
            throw new IllegalStateException();
        }
        returnedDays.⟦s11:call⟧set(loan, ⟦s12:arg⟧today);
        copyOnLoan.set(loanCopies.get(loan), false);
        int member = loanMembers.get(loan);
        openLoanCounts.set(member, openLoanCounts.get(member) - 1);
    }

    int openLoans(int member) {
        return openLoanCounts.get(member);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        LibraryManager library = new LibraryManager();
        int reader = library.addMember("M", 2);
        int first = library.addCopy("X");
        int second = library.addCopy("Y");
        int third = library.addCopy("Z");
        int loan = library.borrow(reader, first, 10);
        System.out.println(library.isOverdue(loan, 20));
        System.out.println(library.isOverdue(loan, 30));
        System.out.println(library.lateFee(loan, 20));
        System.out.println(library.lateFee(loan, 30));
        library.borrow(reader, second, 11);
        System.out.println(library.openLoans(reader));
        boolean limitRejected = false;
        try {
            library.borrow(reader, third, 12);
        } catch (IllegalStateException e) {
            limitRejected = true;
        }
        System.out.println(limitRejected);
        int other = library.addMember("N", 1);
        boolean takenRejected = false;
        try {
            library.borrow(other, first, 12);
        } catch (IllegalStateException e) {
            takenRejected = true;
        }
        System.out.println(takenRejected);
        library.giveBack(loan, 27);
        System.out.println(library.openLoans(reader));
        System.out.println(library.isOverdue(loan, 40));
        System.out.println(library.lateFee(loan, 40));
        boolean doubleReturnRejected = false;
        try {
            library.giveBack(loan, 28);
        } catch (IllegalStateException e) {
            doubleReturnRejected = true;
        }
        System.out.println(doubleReturnRejected);
        library.borrow(other, first, 41);
        System.out.println(library.openLoans(other));
    }
}
