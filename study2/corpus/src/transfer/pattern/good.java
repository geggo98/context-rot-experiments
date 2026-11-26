record Transfer(String debtor, String creditor, int cents) {}

interface TransferRule {
    boolean allows(Transfer transfer);

    default TransferRule and(TransferRule next) {
        return transfer -> allows(transfer) && next.allows(transfer);
    }
}

record DistinctAccounts() implements TransferRule {
    public boolean allows(Transfer transfer) {
        return !transfer.debtor().equals(transfer.creditor());
    }
}

record SingleLimit(int maxCents) implements TransferRule {
    public boolean allows(Transfer transfer) {
        return transfer.cents() <= maxCents;
    }
}

record ForeignLimit(String homePrefix, int maxCents) implements TransferRule {
    public boolean allows(Transfer transfer) {
        return transfer.creditor().startsWith(homePrefix) || transfer.cents() <= maxCents;
    }
}

class TransferRules {
    static TransferRule retail() {
        return new DistinctAccounts().and(new SingleLimit(500000)).and(new ForeignLimit("DE", 100000));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        TransferRule rule = TransferRules.retail();
        System.out.println(rule.allows(new Transfer("DE01", "DE02", 200000)) + " " + rule.allows(new Transfer("DE01", "DE01", 100)) + " " + rule.allows(new Transfer("DE01", "FR01", 200000)));
    }
}
