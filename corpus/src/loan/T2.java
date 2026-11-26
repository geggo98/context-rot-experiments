import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class Member {
    private static final int LOAN_DAYS = 14;
    private static final int FEE_PER_DAY = 5;

    private final Map<String, Object> state = new HashMap<>();

    Member(Object memberId, Object loanLimit) {
        state.put("memberId", memberId);
        state.put("loanLimit", loanLimit);
        state.put("loans", new ArrayList<Map<String, Object>>());
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> loans() {
        return (List<Map<String, Object>>) state.get("loans");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return (Map<String, Object>) value;
    }

    Object isOverdueOn(Object loan, Object today) {
        Map<String, Object> entry = asMap(loan);
        return entry.get("returnedOn") == null && (Integer) ⟦s01:cond⟧today > (Integer) entry.get("dueDate");
    }

    private Object daysLateOn(Map<String, Object> loan, Object today) {
        return ⟦s02:return⟧Math.max(0, (Integer) today - (Integer) loan.get("dueDate"));
    }

    Object lateFeeOn(Object loan, Object today) {
        Map<String, Object> entry = asMap(loan);
        Object lastDay = entry.get("returnedOn") == null ⟦s03:syntax⟧? today : entry.get("returnedOn");
        return (Integer) ⟦s04:call⟧daysLateOn(entry, lastDay) * FEE_PER_DAY;
    }

    Object borrow(⟦s05:type⟧Object copy, Object today) {
        if (loans().size() >= (Integer) state.get("loanLimit")) {
            throw new IllegalStateException();
        }
        Map<String, Object> book = asMap(copy);
        if ((Boolean) book.⟦s06:cond⟧get("onLoan")) {
            throw new IllegalStateException();
        }
        book.⟦s07:call⟧put("onLoan", true);
        Object dueDate = (Integer) ⟦s08:arg⟧today + LOAN_DAYS;
        ⟦s09:type⟧Map<String, Object> loan = new HashMap<>();
        loan.put("copy", copy);
        loan.put("dueDate", dueDate);
        loan.put("returnedOn", null);
        loans().add(loan⟦s10:syntax⟧);
        return loan;
    }

    void giveBack(Object entry, Object today) {
        Map<String, Object> loan = asMap(entry);
        if (loan.get("returnedOn") != null) {
            throw new IllegalStateException();
        }
        loan.⟦s11:call⟧put("returnedOn", ⟦s12:arg⟧today);
        asMap(loan.get("copy")).put("onLoan", false);
        loans().remove(loan);
    }

    Object openLoans() {
        return loans().size();
    }
}
//---HARNESS---
class Harness {
    static Map<String, Object> copy(String barcode) {
        Map<String, Object> copy = new HashMap<>();
        copy.put("barcode", barcode);
        copy.put("onLoan", false);
        return copy;
    }

    public static void main(String[] args) {
        Member reader = new Member("M", 2);
        Object first = copy("X");
        Object second = copy("Y");
        Object third = copy("Z");
        Object loan = reader.borrow(first, 10);
        System.out.println(reader.isOverdueOn(loan, 20));
        System.out.println(reader.isOverdueOn(loan, 30));
        System.out.println(reader.lateFeeOn(loan, 20));
        System.out.println(reader.lateFeeOn(loan, 30));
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
        System.out.println(reader.isOverdueOn(loan, 40));
        System.out.println(reader.lateFeeOn(loan, 40));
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
