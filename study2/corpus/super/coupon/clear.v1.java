import java.util.List;
import java.util.Optional;

record Cents(int value) {
    Cents plus(Cents other) {
        return new Cents(value + other.value);
    }

    Cents percent(int percent) {
        return new Cents(value * percent / 100);
    }

    Cents minus(Cents other) {
        return new Cents(Math.max(0, value - other.value));
    }
}

interface Coupon {
    Cents discountFor(Cents subtotal);
}

record PercentCoupon(int percent) implements Coupon {
    public Cents discountFor(Cents subtotal) {
        return subtotal.percent(percent);
    }
}

record FixedCoupon(Cents amount) implements Coupon {
    public Cents discountFor(Cents subtotal) {
        return amount;
    }
}

record CartItem(String name, Cents price) {}

record Cart(List<CartItem> items, Optional<Coupon> coupon) {
    Cents subtotal() {
        return items.stream().map(CartItem::price).reduce(new Cents(0), Cents::plus);
    }

    Cents discount() {
        return coupon.map(active -> active.discountFor(subtotal())).orElse(new Cents(0));
    }

    Cents total() {
        return subtotal().minus(discount());
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Cart cart = new Cart(List.of(new CartItem("a", new Cents(1000)), new CartItem("b", new Cents(500))), Optional.of(new PercentCoupon(10)));
        System.out.println(cart.total().value() + " " + cart.discount().value());
    }
}
