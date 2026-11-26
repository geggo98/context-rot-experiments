record Euros(double amount) {
    Euros plus(Euros addend) {
        return new Euros(amount + addend.amount);
    }

    boolean covers(Euros required) {
        return amount >= required.amount;
    }
}

record Account(int number, Euros balance) {}

// status: executed == true, requested == false, rejected == null
record Transfer(Account debtor, int creditor, Euros principal, Euros fee, Boolean status) {
    float debit() {
        return (float) principal.plus(fee).amount();
    }

    Boolean isFunded() {
        return debtor.balance().covers(principal.plus(fee));
    }

    Boolean isSettled() {
        return status != null && status;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Transfer transfer = new Transfer(new Account(1, new Euros(500.00)), 2, new Euros(120.00), new Euros(0.35), Boolean.TRUE);
        System.out.printf("%.2f %b %b%n", transfer.debit(), transfer.isFunded(), transfer.isSettled());
    }
}
