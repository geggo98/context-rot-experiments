import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Data(BigDecimal val) {
    Data combine(Data arg) {
        return new Data(val.add(arg.val));
    }

    Data apply(int num) {
        return new Data(val.multiply(BigDecimal.valueOf(num)));
    }
}

record Config(String key, Data param) {
    Data compute(Range range) {
        return param.apply(range.calc());
    }
}

record Range(int first, int second) {
    int calc() {
        return second - first;
    }

    Range advance() {
        return new Range(second, second + calc());
    }
}

record Item(Range span, Data val) {}

enum State { A, B }

class Manager {
    private final Config config;
    private final List<Item> items = new ArrayList<>();
    private Range current;
    private State state = State.A;

    Manager(Config config, Range initial) {
        this.config = config;
        this.current = initial;
    }

    Range current() {
        return current;
    }

    private boolean exists(Range range) {
        for (Item item : items) {
            if (item.span().equals(range)) {
                return true;
            }
        }
        return false;
    }

    Item process() {
        if (state != State.A) {
            throw new IllegalStateException();
        }
        if (exists(current)) {
            throw new IllegalStateException();
        }
        Data temp = config.compute(current);
        Item item = new Item(current, temp);
        items.add(item);
        return item;
    }

    void update() {
        if (state != State.A) {
            throw new IllegalStateException();
        }
        current = current.advance();
    }

    void handle() {
        state = State.B;
    }

    boolean check() {
        return state == State.A;
    }

    Data getResult() {
        Data result = new Data(BigDecimal.ZERO);
        for (Item item : items) {
            result = result.combine(item.val());
        }
        return result;
    }
}
//---HARNESS---
class Harness {
    static String plain(Data money) {
        return money.val().stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        Config config = new Config("P", new Data(new BigDecimal("2.50")));
        Manager subscription = new Manager(config, new Range(0, 30));
        Item firstInvoice = subscription.process();
        System.out.println(plain(firstInvoice.val()));
        boolean duplicateRejected = false;
        try {
            subscription.process();
        } catch (IllegalStateException e) {
            duplicateRejected = true;
        }
        System.out.println(duplicateRejected);
        subscription.update();
        System.out.println(subscription.current().first());
        System.out.println(subscription.current().second());
        subscription.process();
        System.out.println(plain(subscription.getResult()));
        System.out.println(subscription.check());
        subscription.handle();
        System.out.println(subscription.check());
        boolean renewRejected = false;
        try {
            subscription.update();
        } catch (IllegalStateException e) {
            renewRejected = true;
        }
        System.out.println(renewRejected);
        boolean invoiceRejected = false;
        try {
            subscription.process();
        } catch (IllegalStateException e) {
            invoiceRejected = true;
        }
        System.out.println(invoiceRejected);
    }
}
