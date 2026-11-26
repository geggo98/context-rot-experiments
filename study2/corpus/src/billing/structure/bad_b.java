import java.util.HashMap;
import java.util.Map;

class Wallet {
    static int balance;

    static void charge(String number, int cents) {
        if (cents > balance) {
            Reminder.note(number);
            return;
        }
        balance = balance - cents;
        Ledger.book(number);
    }
}

class Reminder {
    static int pending;

    static void note(String number) {
        pending = pending + 1;
        Ledger.entries.put(number, "declined");
    }
}

class Ledger {
    static Map<String, String> entries = new HashMap<>();

    static void book(String number) {
        entries.put(number, "paid");
        Reminder.pending = Math.max(0, Reminder.pending - 1);
    }

    static String collect(String number, int cents) {
        Wallet.charge(number, cents);
        return number + " " + entries.get(number);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Wallet.balance = 1000;
        System.out.println(Ledger.collect("r1", 700) + " " + Ledger.collect("r2", 700));
    }
}
