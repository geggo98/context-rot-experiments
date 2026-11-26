import java.util.HashMap;
import java.util.Map;

class Ledger {
    static Map<String, Object> balances = new HashMap<>();

    static int shift(String debtorIban, String creditorIban, int cents) {
        balances.put(debtorIban, Account.read(debtorIban) - cents);
        balances.put(creditorIban, Account.read(creditorIban) + cents);
        Screen.refresh(debtorIban);
        return Account.read(debtorIban);
    }
}

class Screen {
    static String shown;

    static void refresh(String iban) {
        shown = iban;
        Account.touched = Ledger.balances.size();
    }
}

class Account {
    static int touched;

    static void open(String iban, int cents) {
        Ledger.balances.put(iban, cents);
    }

    static int read(String iban) {
        Screen.shown = iban;
        return (Integer) Ledger.balances.get(Screen.shown);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Account.open("DE01", 10000);
        Account.open("DE02", 500);
        System.out.println(Ledger.shift("DE01", "DE02", 2500));
    }
}
