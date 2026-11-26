import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

class Transfers {
    static Map<String, Object> account(String iban, String balance) {
        Map<String, Object> account = new HashMap<>();
        account.put("iban", iban);
        account.put("balance", balance);
        return account;
    }

    static Map<String, Object> transfer(Object debtor, String creditor, String principal, String fee, String status) {
        Map<String, Object> transfer = new HashMap<>();
        transfer.put("debtor", debtor);
        transfer.put("creditor", creditor);
        transfer.put("principal", principal);
        transfer.put("fee", fee);
        transfer.put("status", status);
        return transfer;
    }

    static String debit(Map<String, Object> transfer) {
        return new BigDecimal((String) transfer.get("principal")).add(new BigDecimal((String) transfer.get("fee"))).toString();
    }

    @SuppressWarnings("unchecked")
    static boolean isFunded(Map<String, Object> transfer) {
        Map<String, Object> debtor = (Map<String, Object>) transfer.get("debtor");
        return new BigDecimal((String) debtor.get("balance")).compareTo(new BigDecimal(debit(transfer))) >= 0;
    }

    static boolean isSettled(Map<String, Object> transfer) {
        return "EXECUTED".equals(transfer.get("status"));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Map<String, Object> transfer = Transfers.transfer(Transfers.account("DE01", "500.00"), "DE02", "120.00", "0.35", "EXECUTED");
        System.out.printf("%.2f %b %b%n", new BigDecimal(Transfers.debit(transfer)), Transfers.isFunded(transfer), Transfers.isSettled(transfer));
    }
}
