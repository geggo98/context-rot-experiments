interface TransferRule {}

class SingleLimit implements TransferRule {}

class ForeignLimit implements TransferRule {}

class RuleFactory {
    static RuleFactory instance = new RuleFactory();
    TransferRule current;

    void configure(String creditor) {
        current = creditor.startsWith("DE") ? new SingleLimit() : new ForeignLimit();
    }
}

class TransferObserver {
    static boolean allows(String debtor, String creditor, int cents) {
        if (debtor.equals(creditor)) {
            return false;
        }
        RuleFactory.instance.configure(creditor);
        TransferRule rule = RuleFactory.instance.current;
        if (rule instanceof ForeignLimit) {
            return cents <= 100000;
        }
        return cents <= 500000;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(TransferObserver.allows("DE01", "DE02", 200000) + " " + TransferObserver.allows("DE01", "DE01", 100) + " " + TransferObserver.allows("DE01", "FR01", 200000));
    }
}
