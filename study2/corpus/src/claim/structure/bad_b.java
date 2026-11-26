import java.util.HashMap;
import java.util.Map;

class Bank {
    static Map<String, Object> ledger = new HashMap<>();

    static int transfer(String id, int cents) {
        ledger.put(id, cents);
        Letters.notifyHolder(id);
        return Claim.paid(id);
    }
}

class Letters {
    static String addressee;

    static void notifyHolder(String id) {
        addressee = id;
        Claim.sent = Bank.ledger.size();
    }
}

class Claim {
    static int sent;
    static int deductible = 15000;

    static int paid(String id) {
        Letters.addressee = id;
        return (Integer) Bank.ledger.get(Letters.addressee);
    }

    static int settle(String id, int lossCents) {
        return Bank.transfer(id, Math.max(0, lossCents - deductible));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(Claim.settle("c1", 90000));
    }
}
