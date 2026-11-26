import java.util.ArrayList;
import java.util.List;

class OrderLine {
    static int total;
    static List<OrderLine> discounted = new ArrayList<>();
    int cents;
    int percent;

    OrderLine(int cents, int percent) {
        this.cents = cents;
        this.percent = percent;
    }

    int getCents() {
        int net = cents - cents * percent / 100;
        total = total + net;
        if (percent != 0) {
            discounted.add(this);
        }
        return net;
    }
}

class Pricing {
    static void touch(List<OrderLine> lines) {
        lines.forEach(line -> line.getCents());
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<OrderLine> lines = List.of(new OrderLine(1000, 0), new OrderLine(500, 10));
        Pricing.touch(lines);
        System.out.println(OrderLine.total + " " + OrderLine.discounted.size());
    }
}
