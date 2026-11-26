import java.util.List;

record Fee(double amount) {
    Fee plus(Fee other) {
        return new Fee(amount + other.amount);
    }
}

record InvoiceLine(int tariff, int period, Fee fee) {}

// status: active == true, trial == false, suspended == null
record Invoice(List<InvoiceLine> lines, Boolean status) {
    float total() {
        return (float) lines.stream().map(InvoiceLine::fee).reduce(new Fee(0), Fee::plus).amount();
    }

    Boolean isCollectible() {
        return status != null && status;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        InvoiceLine march = new InvoiceLine(1, 202603, new Fee(19.90));
        InvoiceLine april = new InvoiceLine(2, 202604, new Fee(9.50));
        Invoice invoice = new Invoice(List.of(march, april), Boolean.TRUE);
        System.out.printf("%.2f %b%n", invoice.total(), invoice.isCollectible());
    }
}
