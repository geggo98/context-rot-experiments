import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

record Data(BigDecimal val) {
    static final Data ZERO = new Data(BigDecimal.ZERO);

    Data combine(Data arg) {
        return new Data(val.add(arg.val));
    }

    Data apply(int count) {
        return new Data(val.multiply(BigDecimal.valueOf(count)));
    }
}

record Key(String value) {}

record Item(Key key, int count, Data info) {
    Data calc() {
        return info.apply(count);
    }
}

enum State { A, B, C }

class Manager {
    private final List<Item> items = new ArrayList<>();
    private State state = State.A;

    void addItem(Key key, int count, Data info) {
        if (state != State.A) {
            throw new IllegalStateException();
        }
        items.add(new Item(key, count, info));
    }

    Data compute() {
        Data result = Data.ZERO;
        for (Item item : items) {
            result = result.combine(item.calc());
        }
        return result;
    }

    void process() {
        if (items.isEmpty()) {
            throw new IllegalStateException();
        }
        state = State.B;
    }

    void handle() {
        state = State.C;
    }

    boolean check() {
        return state == State.B;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Manager mgr = new Manager();
        mgr.addItem(new Key("a"), 2, new Data(new BigDecimal("3.50")));
        mgr.addItem(new Key("b"), 1, new Data(new BigDecimal("4.00")));
        System.out.println(mgr.compute().val().stripTrailingZeros().toPlainString());
        mgr.process();
        System.out.println(mgr.check());
        boolean rejected = false;
        try {
            mgr.addItem(new Key("c"), 1, new Data(BigDecimal.ONE));
        } catch (IllegalStateException e) {
            rejected = true;
        }
        System.out.println(rejected);
        mgr.handle();
        System.out.println(mgr.check());
        boolean emptyRejected = false;
        try {
            new Manager().process();
        } catch (IllegalStateException e) {
            emptyRejected = true;
        }
        System.out.println(emptyRejected);
    }
}
