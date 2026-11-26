import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class Orders {
    static Map<String, Object> line(String sku, String price) {
        Map<String, Object> line = new HashMap<>();
        line.put("sku", sku);
        line.put("price", price);
        return line;
    }

    static Map<String, Object> order(List<Map<String, Object>> lines, String status) {
        Map<String, Object> order = new HashMap<>();
        order.put("lines", lines);
        order.put("status", status);
        return order;
    }

    @SuppressWarnings("unchecked")
    static String total(Map<String, Object> order) {
        return ((List<Map<String, Object>>) order.get("lines")).stream().map(line -> new BigDecimal((String) line.get("price"))).reduce(BigDecimal.ZERO, BigDecimal::add).toString();
    }

    static boolean canShip(Map<String, Object> order) {
        return "PLACED".equals(order.get("status"));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Map<String, Object> order = Orders.order(List.of(Orders.line("a", "2.50"), Orders.line("b", "1.25")), "PLACED");
        System.out.printf("%.2f %b%n", new BigDecimal(Orders.total(order)), Orders.canShip(order));
    }
}
