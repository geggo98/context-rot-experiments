import java.math.BigDecimal;

record Key(String val) {}

record Data(BigDecimal num) {
    boolean test(Data arg) {
        return num.compareTo(arg.num) < 0;
    }

    Data combine(Data arg) {
        return new Data(num.add(arg.num));
    }

    Data apply(Data arg) {
        return new Data(num.subtract(arg.num));
    }
}

class Item {
    private final Key key;
    private Data info;

    Item(Key key, Data initial) {
        this.key = key;
        this.info = initial;
    }

    Key key() {
        return key;
    }

    Data info() {
        return info;
    }

    boolean check(Data num) {
        return !info.test(num);
    }

    void process(Data num) {
        if (!check(num)) {
            throw new IllegalStateException();
        }
        info = info.apply(num);
    }

    void handle(Data num) {
        info = info.combine(num);
    }
}

enum State { A, B, C }

class Manager {
    private final Item first;
    private final Item second;
    private final Data num;
    private State state = State.A;

    Manager(Item first, Item second, Data num) {
        if (first.key().equals(second.key())) {
            throw new IllegalArgumentException();
        }
        this.first = first;
        this.second = second;
        this.num = num;
    }

    void run() {
        if (state != State.A) {
            throw new IllegalStateException();
        }
        if (!first.check(num)) {
            state = State.C;
            return;
        }
        first.process(num);
        second.handle(num);
        state = State.B;
    }

    boolean flag() {
        return state == State.B;
    }

    boolean marker() {
        return state == State.C;
    }
}
//---HARNESS---
class Harness {
    static Data money(String text) {
        return new Data(new BigDecimal(text));
    }

    static String plain(Data money) {
        return money.num().stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        Item first = new Item(new Key("A"), money("100.00"));
        Item second = new Item(new Key("B"), money("20.00"));
        Manager booked = new Manager(first, second, money("30.50"));
        booked.run();
        System.out.println(booked.flag());
        System.out.println(plain(first.info()));
        System.out.println(plain(second.info()));
        Manager overdraft = new Manager(first, second, money("500.00"));
        overdraft.run();
        System.out.println(overdraft.flag());
        System.out.println(overdraft.marker());
        System.out.println(plain(first.info()));
        boolean withdrawRejected = false;
        try {
            first.process(money("500.00"));
        } catch (IllegalStateException e) {
            withdrawRejected = true;
        }
        System.out.println(withdrawRejected);
        boolean repeatRejected = false;
        try {
            booked.run();
        } catch (IllegalStateException e) {
            repeatRejected = true;
        }
        System.out.println(repeatRejected);
        boolean sameAccountRejected = false;
        try {
            new Manager(first, first, money("1.00"));
        } catch (IllegalArgumentException e) {
            sameAccountRejected = true;
        }
        System.out.println(sameAccountRejected);
    }
}
