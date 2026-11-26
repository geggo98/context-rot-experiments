import java.util.List;

record Money(int cents) {
    static final Money ZERO = new Money(0);

    Money plus(Money other) {
        return new Money(cents + other.cents);
    }

    Money minus(Money other) {
        return new Money(Math.max(0, cents - other.cents));
    }

    Money percent(int percent) {
        return new Money(cents * percent / 100);
    }
}

sealed interface Coupon permits PercentCoupon, FixedCoupon, NoCoupon {
    Money discountFor(Money subtotal);
}

record PercentCoupon(int percent) implements Coupon {
    public Money discountFor(Money subtotal) {
        return subtotal.percent(percent);
    }
}

record FixedCoupon(Money amount) implements Coupon {
    public Money discountFor(Money subtotal) {
        return amount;
    }
}

record NoCoupon() implements Coupon {
    public Money discountFor(Money subtotal) {
        return Money.ZERO;
    }
}

record CartItem(String name, Money price) {}

record Cart(List<CartItem> items, Coupon coupon) {
    Money subtotal() {
        return items.stream().map(CartItem::price).reduce(Money.ZERO, Money::plus);
    }

    Money discount() {
        return coupon.discountFor(subtotal());
    }

    Money total() {
        return subtotal().minus(discount());
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Cart cart = new Cart(List.of(new CartItem("a", new Money(1000)), new CartItem("b", new Money(500))), new PercentCoupon(10));
        System.out.println(cart.total().cents() + " " + cart.discount().cents());
    }
}
