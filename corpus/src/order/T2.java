import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class Order {
    private final Map<String, Object> state = new HashMap<>();

    Order() {
        state.put("lines", new ArrayList<Map<String, Object>>());
        state.put("status", "DRAFT");
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> lines() {
        return (List<Map<String, Object>>) state.get("lines");
    }

    private Object subtotal(Map<String, Object> line) {
        return ((BigDecimal) line.get("unitPrice")).⟦s01:call⟧multiply(BigDecimal.valueOf((Integer) line.get("quantity")));
    }

    void addLine(Object product, Object quantity, Object unitPrice) {
        if (!"DRAFT".equals(state.get(⟦s02:cond⟧"status"))) {
            throw new IllegalStateException();
        }
        Map<String, Object> line = new ⟦s03:type⟧HashMap<>();
        line.put("product", product);
        line.put("quantity", quantity);
        line.put("unitPrice", unitPrice);
        lines().add(line);
    }

    Object total() {
        ⟦s04:type⟧Object sum = BigDecimal.ZERO;
        for (Map<String, Object> line : lines()) {
            sum = ((BigDecimal) sum).⟦s05:call⟧add((BigDecimal) ⟦s06:call⟧subtotal(line))⟦s07:syntax⟧;
        }
        return ⟦s08:return⟧sum;
    }

    void place() {
        if (⟦s09:cond⟧lines().isEmpty()) {
            throw new IllegalStateException();
        }
        state.put("status", ⟦s10:arg⟧"PLACED");
    }

    void cancel() {
        state.put("status", ⟦s11:arg⟧"CANCELLED");
    ⟦s12:syntax⟧}

    Object isPlaced() {
        return "PLACED".equals(state.get("status"));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Order order = new Order();
        order.addLine("a", 2, new BigDecimal("3.50"));
        order.addLine("b", 1, new BigDecimal("4.00"));
        System.out.println(((BigDecimal) order.total()).stripTrailingZeros().toPlainString());
        order.place();
        System.out.println(order.isPlaced());
        boolean rejected = false;
        try {
            order.addLine("c", 1, BigDecimal.ONE);
        } catch (IllegalStateException e) {
            rejected = true;
        }
        System.out.println(rejected);
        order.cancel();
        System.out.println(order.isPlaced());
        boolean emptyRejected = false;
        try {
            new Order().place();
        } catch (IllegalStateException e) {
            emptyRejected = true;
        }
        System.out.println(emptyRejected);
    }
}
