import java.util.List;

interface ShippingPolicy {
    int costFor(int cents);
}

record FlatShipping(int fee) implements ShippingPolicy {
    public int costFor(int cents) {
        return fee;
    }
}

record FreeAbove(int threshold, int fee) implements ShippingPolicy {
    public int costFor(int cents) {
        return cents >= threshold ? 0 : fee;
    }
}

class ShippingPolicies {
    static ShippingPolicy forCountry(String country) {
        return country.equals("DE") ? new FreeAbove(5000, 499) : new FlatShipping(999);
    }
}

record Order(int cents, ShippingPolicy shipping) {
    int amountDue() {
        return cents + shipping.costFor(cents);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(new Order(6000, ShippingPolicies.forCountry("DE")).amountDue() + " " + new Order(100, ShippingPolicies.forCountry("FR")).amountDue());
    }
}
