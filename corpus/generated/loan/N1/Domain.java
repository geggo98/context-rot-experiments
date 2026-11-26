import java.util.ArrayList;
import java.util.List;

record Value(int val) {
    boolean test(int input) {
        return input > val;
    }

    int compute(int input) {
        return Math.max(0, input - val);
    }
}

class Item {
    private final String key;
    private boolean flag = false;

    Item(String key) {
        this.key = key;
    }

    boolean check() {
        return flag;
    }

    void start() {
        flag = true;
    }

    void stop() {
        flag = false;
    }
}

class Record {
    private static final int FACTOR = 5;

    private final Item item;
    private final Value value;
    private Integer info;

    Record(Item item, Value value) {
        this.item = item;
        this.value = value;
    }

    void finish(int input) {
        if (info != null) {
            throw new IllegalStateException();
        }
        info = input;
        item.stop();
    }

    boolean verify(int input) {
        return info == null && value.test(input);
    }

    int calc(int input) {
        int temp = info == null ? input : info;
        return value.compute(temp) * FACTOR;
    }
}

class Manager {
    private static final int OFFSET = 14;

    private final String id;
    private final int bound;
    private final List<Record> items = new ArrayList<>();

    Manager(String id, int bound) {
        this.id = id;
        this.bound = bound;
    }

    Record process(Item item, int input) {
        if (items.size() >= bound) {
            throw new IllegalStateException();
        }
        if (item.check()) {
            throw new IllegalStateException();
        }
        item.start();
        Value value = new Value(input + OFFSET);
        Record entry = new Record(item, value);
        items.add(entry);
        return entry;
    }

    void handle(Record entry, int input) {
        entry.finish(input);
        items.remove(entry);
    }

    int count() {
        return items.size();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Manager reader = new Manager("M", 2);
        Item first = new Item("X");
        Item second = new Item("Y");
        Item third = new Item("Z");
        Record entry = reader.process(first, 10);
        System.out.println(entry.verify(20));
        System.out.println(entry.verify(30));
        System.out.println(entry.calc(20));
        System.out.println(entry.calc(30));
        reader.process(second, 11);
        System.out.println(reader.count());
        boolean limitRejected = false;
        try {
            reader.process(third, 12);
        } catch (IllegalStateException e) {
            limitRejected = true;
        }
        System.out.println(limitRejected);
        Manager other = new Manager("N", 1);
        boolean takenRejected = false;
        try {
            other.process(first, 12);
        } catch (IllegalStateException e) {
            takenRejected = true;
        }
        System.out.println(takenRejected);
        reader.handle(entry, 27);
        System.out.println(reader.count());
        System.out.println(entry.verify(40));
        System.out.println(entry.calc(40));
        boolean doubleReturnRejected = false;
        try {
            reader.handle(entry, 28);
        } catch (IllegalStateException e) {
            doubleReturnRejected = true;
        }
        System.out.println(doubleReturnRejected);
        other.process(first, 41);
        System.out.println(other.count());
    }
}
