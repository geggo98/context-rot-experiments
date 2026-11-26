import java.util.ArrayList;
import java.util.List;

class BookCopyDto {
    private String barcode;
    private boolean onLoan;

    public String getBarcode() {
        return barcode;
    }

    public void setBarcode(String barcode) {
        this.barcode = barcode;
    }

    public boolean isOnLoan() {
        return onLoan;
    }

    public void setOnLoan(boolean onLoan) {
        this.onLoan = onLoan;
    }
}

class LoanDto {
    private BookCopyDto copy;
    private int dueDate;
    private Integer returnedOn;

    public BookCopyDto getCopy() {
        return copy;
    }

    public void setCopy(BookCopyDto copy) {
        this.copy = copy;
    }

    public int getDueDate() {
        return dueDate;
    }

    public void setDueDate(int dueDate) {
        this.dueDate = dueDate;
    }

    public Integer getReturnedOn() {
        return returnedOn;
    }

    public void setReturnedOn(Integer returnedOn) {
        this.returnedOn = returnedOn;
    }
}

class MemberDto {
    private String memberId;
    private int loanLimit;
    private List<LoanDto> loans = new ArrayList<>();

    public String getMemberId() {
        return memberId;
    }

    public void setMemberId(String memberId) {
        this.memberId = memberId;
    }

    public int getLoanLimit() {
        return loanLimit;
    }

    public void setLoanLimit(int loanLimit) {
        this.loanLimit = loanLimit;
    }

    public List<LoanDto> getLoans() {
        return loans;
    }
}

class LoanService {
    private static final int LOAN_DAYS = 14;
    private static final int FEE_PER_DAY = 5;

    public boolean isOverdue(LoanDto loan, int today) {
        return loan.getReturnedOn() == null && ⟦s01:cond⟧today > loan.getDueDate();
    }

    public int calculateDaysLate(LoanDto loan, int today) {
        return ⟦s02:return⟧Math.max(0, today - loan.getDueDate());
    }

    public int calculateLateFee(LoanDto loan, int today) {
        int lastDay = loan.getReturnedOn() == null ⟦s03:syntax⟧? today : loan.getReturnedOn();
        return ⟦s04:call⟧calculateDaysLate(loan, lastDay) * FEE_PER_DAY;
    }

    public LoanDto borrowCopy(MemberDto member, ⟦s05:type⟧BookCopyDto copy, int today) {
        if (member.getLoans().size() >= member.getLoanLimit()) {
            throw new IllegalStateException();
        }
        if (copy.⟦s06:cond⟧isOnLoan()) {
            throw new IllegalStateException();
        }
        copy.⟦s07:call⟧setOnLoan(true);
        int dueDate = ⟦s08:arg⟧today + LOAN_DAYS;
        ⟦s09:type⟧LoanDto loan = new LoanDto();
        loan.setCopy(copy);
        loan.setDueDate(dueDate);
        member.getLoans().add(loan⟦s10:syntax⟧);
        return loan;
    }

    public void returnCopy(MemberDto member, LoanDto loan, int today) {
        if (loan.getReturnedOn() != null) {
            throw new IllegalStateException();
        }
        loan.⟦s11:call⟧setReturnedOn(⟦s12:arg⟧today);
        loan.getCopy().setOnLoan(false);
        member.getLoans().remove(loan);
    }

    public int countOpenLoans(MemberDto member) {
        return member.getLoans().size();
    }
}
//---HARNESS---
class Harness {
    static MemberDto member(String memberId, int loanLimit) {
        MemberDto member = new MemberDto();
        member.setMemberId(memberId);
        member.setLoanLimit(loanLimit);
        return member;
    }

    static BookCopyDto copy(String barcode) {
        BookCopyDto copy = new BookCopyDto();
        copy.setBarcode(barcode);
        return copy;
    }

    public static void main(String[] args) {
        LoanService service = new LoanService();
        MemberDto reader = member("M", 2);
        BookCopyDto first = copy("X");
        BookCopyDto second = copy("Y");
        BookCopyDto third = copy("Z");
        LoanDto loan = service.borrowCopy(reader, first, 10);
        System.out.println(service.isOverdue(loan, 20));
        System.out.println(service.isOverdue(loan, 30));
        System.out.println(service.calculateLateFee(loan, 20));
        System.out.println(service.calculateLateFee(loan, 30));
        service.borrowCopy(reader, second, 11);
        System.out.println(service.countOpenLoans(reader));
        boolean limitRejected = false;
        try {
            service.borrowCopy(reader, third, 12);
        } catch (IllegalStateException e) {
            limitRejected = true;
        }
        System.out.println(limitRejected);
        MemberDto other = member("N", 1);
        boolean takenRejected = false;
        try {
            service.borrowCopy(other, first, 12);
        } catch (IllegalStateException e) {
            takenRejected = true;
        }
        System.out.println(takenRejected);
        service.returnCopy(reader, loan, 27);
        System.out.println(service.countOpenLoans(reader));
        System.out.println(service.isOverdue(loan, 40));
        System.out.println(service.calculateLateFee(loan, 40));
        boolean doubleReturnRejected = false;
        try {
            service.returnCopy(reader, loan, 28);
        } catch (IllegalStateException e) {
            doubleReturnRejected = true;
        }
        System.out.println(doubleReturnRejected);
        service.borrowCopy(other, first, 41);
        System.out.println(service.countOpenLoans(other));
    }
}
