import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

class OrderLineDto {
    private String productId;
    private int quantity;
    private BigDecimal unitPrice;

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }
}

class OrderDto {
    private List<OrderLineDto> lines = new ArrayList<>();
    private String status = "DRAFT";

    public List<OrderLineDto> getLines() {
        return lines;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}

class OrderService {
    public BigDecimal calculateSubtotal(OrderLineDto line) {
        return line.getUnitPrice().⟦s01:call⟧multiply(BigDecimal.valueOf(line.getQuantity()));
    }

    public void addLine(OrderDto order, String productId, int quantity, BigDecimal unitPrice) {
        if (!order.getStatus().equals(⟦s02:cond⟧"DRAFT")) {
            throw new IllegalStateException();
        }
        OrderLineDto line = new ⟦s03:type⟧OrderLineDto();
        line.setProductId(productId);
        line.setQuantity(quantity);
        line.setUnitPrice(unitPrice);
        order.getLines().add(line);
    }

    public BigDecimal calculateTotal(OrderDto order) {
        ⟦s04:type⟧BigDecimal sum = BigDecimal.ZERO;
        for (OrderLineDto line : order.getLines()) {
            sum = sum.⟦s05:call⟧add(⟦s06:call⟧calculateSubtotal(line))⟦s07:syntax⟧;
        }
        return ⟦s08:return⟧sum;
    }

    public void placeOrder(OrderDto order) {
        if (⟦s09:cond⟧order.getLines().isEmpty()) {
            throw new IllegalStateException();
        }
        order.setStatus(⟦s10:arg⟧"PLACED");
    }

    public void cancelOrder(OrderDto order) {
        order.setStatus(⟦s11:arg⟧"CANCELLED");
    ⟦s12:syntax⟧}

    public boolean isPlaced(OrderDto order) {
        return order.getStatus().equals("PLACED");
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        OrderService service = new OrderService();
        OrderDto order = new OrderDto();
        service.addLine(order, "a", 2, new BigDecimal("3.50"));
        service.addLine(order, "b", 1, new BigDecimal("4.00"));
        System.out.println(service.calculateTotal(order).stripTrailingZeros().toPlainString());
        service.placeOrder(order);
        System.out.println(service.isPlaced(order));
        boolean rejected = false;
        try {
            service.addLine(order, "c", 1, BigDecimal.ONE);
        } catch (IllegalStateException e) {
            rejected = true;
        }
        System.out.println(rejected);
        service.cancelOrder(order);
        System.out.println(service.isPlaced(order));
        boolean emptyRejected = false;
        try {
            service.placeOrder(new OrderDto());
        } catch (IllegalStateException e) {
            emptyRejected = true;
        }
        System.out.println(emptyRejected);
    }
}
