import java.util.ArrayList;
import java.util.List;

class OrderLine {
    int cents;
    int percent;

    OrderLine(int cents, int percent) {
        this.cents = cents;
        this.percent = percent;
    }
}

class Pricing {
    static void compute(List<OrderLine> lines, int[] totalOut, List<OrderLine> discountedOut) {
        totalOut[0] = 0;
        for (int i = 0; i < lines.size(); i++) {
            OrderLine line = lines.get(i);
            int net = line.cents;
            if (line.percent != 0) {
                net = net - net * line.percent / 100;
                discountedOut.add(line);
            }
            totalOut[0] = totalOut[0] + net;
        }
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        List<OrderLine> lines = List.of(new OrderLine(1000, 0), new OrderLine(500, 10));
        int[] total = new int[1];
        List<OrderLine> discounted = new ArrayList<>();
        Pricing.compute(lines, total, discounted);
        System.out.println(total[0] + " " + discounted.size());
    }
}
