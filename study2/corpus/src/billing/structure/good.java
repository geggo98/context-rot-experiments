record Invoice(String number, int cents) {}

interface PaymentGateway {
    boolean charge(int cents);
}

class PrepaidWallet implements PaymentGateway {
    private int balance;

    PrepaidWallet(int balance) {
        this.balance = balance;
    }

    public boolean charge(int cents) {
        if (cents > balance) {
            return false;
        }
        balance = balance - cents;
        return true;
    }
}

class CollectInvoice {
    private final PaymentGateway gateway;

    CollectInvoice(PaymentGateway gateway) {
        this.gateway = gateway;
    }

    String collect(Invoice invoice) {
        return invoice.number() + (gateway.charge(invoice.cents()) ? " paid" : " declined");
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        CollectInvoice collector = new CollectInvoice(new PrepaidWallet(1000));
        System.out.println(collector.collect(new Invoice("r1", 700)) + " " + collector.collect(new Invoice("r2", 700)));
    }
}
