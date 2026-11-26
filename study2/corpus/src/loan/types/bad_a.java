import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class Lending {
    static Map<String, Object> loan(String medium, String fee, String status) {
        Map<String, Object> loan = new HashMap<>();
        loan.put("medium", medium);
        loan.put("fee", fee);
        loan.put("status", status);
        return loan;
    }

    static Map<String, Object> member(String card, List<Map<String, Object>> loans) {
        Map<String, Object> member = new HashMap<>();
        member.put("card", card);
        member.put("loans", loans);
        return member;
    }

    @SuppressWarnings("unchecked")
    static String openFees(Map<String, Object> member) {
        return ((List<Map<String, Object>>) member.get("loans")).stream().map(loan -> new BigDecimal((String) loan.get("fee"))).reduce(BigDecimal.ZERO, BigDecimal::add).toString();
    }

    @SuppressWarnings("unchecked")
    static boolean mayBorrow(Map<String, Object> member) {
        return ((List<Map<String, Object>>) member.get("loans")).stream().noneMatch(loan -> "LOST".equals(loan.get("status")));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Map<String, Object> member = Lending.member("c1", List.of(Lending.loan("b1", "1.50", "ON_LOAN"), Lending.loan("b2", "0.75", "RETURNED")));
        System.out.printf("%.2f %b%n", new BigDecimal(Lending.openFees(member)), Lending.mayBorrow(member));
    }
}
