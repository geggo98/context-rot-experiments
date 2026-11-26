import java.util.ArrayList;
import java.util.List;

record Range(int first, int second) {
    boolean test(Range arg) {
        return first < arg.second && arg.first < second;
    }
}

record Data(String key, int num) {}

enum State { A, B, C }

class Item {
    private final Data data;
    private final Range range;
    private State state = State.A;

    Item(Data data, Range range) {
        this.data = data;
        this.range = range;
    }

    boolean check(Range input) {
        return state != State.C && range.test(input);
    }

    void process() {
        if (state != State.A) {
            throw new IllegalStateException();
        }
        state = State.B;
    }

    void handle() {
        if (state == State.C) {
            throw new IllegalStateException();
        }
        state = State.C;
    }

    boolean flag() {
        return state == State.B;
    }
}

class Manager {
    private final int bound;
    private final List<Item> items = new ArrayList<>();

    Manager(int bound) {
        this.bound = bound;
    }

    boolean verify(Range range) {
        for (Item item : items) {
            if (item.check(range)) {
                return false;
            }
        }
        return true;
    }

    Item create(Data data, Range range) {
        if (data.num() > bound) {
            throw new IllegalArgumentException();
        }
        if (!verify(range)) {
            throw new IllegalStateException();
        }
        Item item = new Item(data, range);
        items.add(item);
        return item;
    }

    int count() {
        return items.size();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Manager room = new Manager(4);
        Data couple = new Data("G", 2);
        Data crowd = new Data("H", 9);
        Item morning = room.create(couple, new Range(10, 12));
        System.out.println(morning.flag());
        morning.process();
        System.out.println(morning.flag());
        System.out.println(room.verify(new Range(11, 13)));
        System.out.println(room.verify(new Range(12, 14)));
        boolean conflictRejected = false;
        try {
            room.create(couple, new Range(11, 13));
        } catch (IllegalStateException e) {
            conflictRejected = true;
        }
        System.out.println(conflictRejected);
        boolean crowdRejected = false;
        try {
            room.create(crowd, new Range(20, 22));
        } catch (IllegalArgumentException e) {
            crowdRejected = true;
        }
        System.out.println(crowdRejected);
        room.create(couple, new Range(12, 14));
        System.out.println(room.count());
        morning.handle();
        System.out.println(morning.flag());
        System.out.println(room.verify(new Range(10, 12)));
        boolean confirmRejected = false;
        try {
            morning.process();
        } catch (IllegalStateException e) {
            confirmRejected = true;
        }
        System.out.println(confirmRejected);
        boolean cancelRejected = false;
        try {
            morning.handle();
        } catch (IllegalStateException e) {
            cancelRejected = true;
        }
        System.out.println(cancelRejected);
    }
}
