import java.math.BigDecimal;

record Data(BigDecimal val) {
    static final Data ZERO = new Data(BigDecimal.ZERO);

    boolean test(Data arg) {
        return val.compareTo(arg.val) > 0;
    }

    Data apply(Data arg) {
        return new Data(val.subtract(arg.val));
    }
}

record Config(Data first, Data second) {
    Data compute(Data input) {
        if (!input.test(second)) {
            return Data.ZERO;
        }
        Data result = input.apply(second);
        if (result.test(first)) {
            return first;
        }
        return result;
    }
}

record Item(String key, Config config, boolean flag) {}

record Output(String ref, Data val) {}

enum State { A, B, C }

class Manager {
    private final Item item;
    private final Data input;
    private State state = State.A;
    private Output output;

    Manager(Item item, Data input) {
        this.item = item;
        this.input = input;
    }

    void process() {
        if (state != State.A) {
            throw new IllegalStateException();
        }
        if (!item.flag()) {
            throw new IllegalStateException();
        }
        Data temp = item.config().compute(input);
        output = new Output(item.key(), temp);
        state = State.B;
    }

    void handle() {
        if (state != State.A) {
            throw new IllegalStateException();
        }
        state = State.C;
    }

    boolean check() {
        return state == State.B;
    }

    boolean verify() {
        return state == State.C;
    }

    Data getResult() {
        if (output == null) {
            return Data.ZERO;
        }
        return output.val();
    }
}
//---HARNESS---
class Harness {
    static Data money(String text) {
        return new Data(new BigDecimal(text));
    }

    static String plain(Data money) {
        return money.val().stripTrailingZeros().toPlainString();
    }

    public static void main(String[] args) {
        Item active = new Item("P", new Config(money("1000"), money("200")), true);
        Item lapsed = new Item("Q", new Config(money("1000"), money("200")), false);
        Manager capped = new Manager(active, money("1500"));
        capped.process();
        System.out.println(capped.check());
        System.out.println(plain(capped.getResult()));
        Manager partial = new Manager(active, money("500"));
        partial.process();
        System.out.println(plain(partial.getResult()));
        Manager belowDeductible = new Manager(active, money("100"));
        belowDeductible.process();
        System.out.println(plain(belowDeductible.getResult()));
        Manager declined = new Manager(active, money("700"));
        declined.handle();
        System.out.println(declined.verify());
        System.out.println(declined.check());
        System.out.println(plain(declined.getResult()));
        boolean rejectAfterApprove = false;
        try {
            capped.handle();
        } catch (IllegalStateException e) {
            rejectAfterApprove = true;
        }
        System.out.println(rejectAfterApprove);
        boolean lapsedRejected = false;
        try {
            new Manager(lapsed, money("500")).process();
        } catch (IllegalStateException e) {
            lapsedRejected = true;
        }
        System.out.println(lapsedRejected);
    }
}
