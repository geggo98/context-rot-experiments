import java.util.List;

sealed interface Discount permits NoDiscount, PercentOff {}
record NoDiscount() implements Discount {}
record PercentOff(int percent) implements Discount {}

record OrderLine(int cents, Discount discount) {
    int netCents() {
        return switch (discount) {
            case NoDiscount none -> cents;
            case PercentOff off -> cents - cents * off.percent() / 100;
        };
    }
}

class Pricing {
    static int total(List<OrderLine> lines) {
        return lines.stream().mapToInt(OrderLine::netCents).sum();
    }

    static List<OrderLine> discounted(List<OrderLine> lines) {
        return lines.stream().filter(line -> line.netCents() < line.cents()).toList();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<OrderLine> lines = List.of(new OrderLine(1000, new NoDiscount()), new OrderLine(500, new PercentOff(10)));
        System.out.println(Pricing.total(lines) + " " + Pricing.discounted(lines).size());
    }
}
