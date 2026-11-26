record Invoice(int cents, int overdueDays) {}

interface DunningSpecification {
    boolean isSatisfiedBy(Invoice invoice);

    default DunningSpecification and(DunningSpecification other) {
        return invoice -> isSatisfiedBy(invoice) && other.isSatisfiedBy(invoice);
    }
}

record OverdueFor(int days) implements DunningSpecification {
    public boolean isSatisfiedBy(Invoice invoice) {
        return invoice.overdueDays() >= days;
    }
}

record AtLeast(int cents) implements DunningSpecification {
    public boolean isSatisfiedBy(Invoice invoice) {
        return invoice.cents() >= cents;
    }
}

class DunningRules {
    static DunningSpecification forSegment(String segment) {
        return segment.equals("BUSINESS") ? new OverdueFor(14).and(new AtLeast(1000)) : new OverdueFor(30);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(DunningRules.forSegment("BUSINESS").isSatisfiedBy(new Invoice(1200, 20)) + " " + DunningRules.forSegment("PRIVATE").isSatisfiedBy(new Invoice(5000, 10)));
    }
}
