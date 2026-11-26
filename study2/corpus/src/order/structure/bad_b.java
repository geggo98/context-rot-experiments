import java.util.HashMap;
import java.util.Map;

class Db {
    static Map<String, Object> all = new HashMap<>();

    static int put(String id, int cents) {
        all.put(id, cents);
        Ui.refresh(id);
        return Order.read(id);
    }
}

class Ui {
    static String last;

    static void refresh(String id) {
        last = id;
        Order.touched = Db.all.size();
    }
}

class Order {
    static int touched;

    static int read(String id) {
        Ui.last = id;
        return (Integer) Db.all.get(Ui.last);
    }

    static int place(String id, int cents) {
        return Db.put(id, cents);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        System.out.println(Order.place("o1", 700));
    }
}
