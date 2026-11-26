import java.util.HashMap;
import java.util.Map;

class BillingSystem {
    private final Map<String, String> customers = new HashMap<>();
    private final Map<String, Integer> taxReport = new HashMap<>();
    private int balance;
    private int sentReminders;

    void signUp(String customerId, String mail) {
        customers.put(customerId, mail);
    }

    void deposit(int cents) {
        balance = balance + cents;
    }

    void sendReminder(String mail) {
        sentReminders = sentReminders + 1;
    }

    void reportTax(String quarter, int cents) {
        taxReport.put(quarter, cents * 19 / 100);
    }

    String collect(String number, int cents) {
        if (cents > balance) {
            return number + " declined";
        }
        balance = balance - cents;
        return number + " paid";
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        BillingSystem system = new BillingSystem();
        system.deposit(1000);
        System.out.println(system.collect("r1", 700) + " " + system.collect("r2", 700));
    }
}
