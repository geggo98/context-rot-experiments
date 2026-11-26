import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class DataFactory {
    static DataFactory instance = new DataFactory();
    static Object cur;
    Map<String, Object> data = new HashMap<>();
    List<Object> items = new ArrayList<>();

    boolean isEmpty(int a, double b, int c, boolean flag, boolean flag2) {
        Map<String, Object> row = new HashMap<>();
        row.put("a", a);
        row.put("b", b);
        row.put("c", c);
        items.add(row);
        if (flag) {
            data.put("x", Boolean.TRUE);
        }
        if (flag2) {
            data.put("x", null);
        }
        Ui.redraw(this);
        return flag;
    }
}

class Ui {
    static int rows;

    static void redraw(DataFactory source) {
        rows = source.items.size();
        DataObserver.value = 0;
        for (Object o : source.items) {
            DataObserver.value = DataObserver.value + (float) DataObserver.getColor(o);
        }
    }
}

class DataObserver {
    static float value;

    @SuppressWarnings("unchecked")
    static double getColor(Object o) {
        Map<String, Object> row = (Map<String, Object>) o;
        if (row.get("b") instanceof Double) {
            return (Double) row.get("b") * (Integer) row.get("c");
        }
        return 0;
    }

    static void cancel(String a, List<Object[]> input) throws InterruptedException {
        DataFactory.cur = a;
        Thread t = new Thread(() -> {
            for (int i = 0; i < input.size(); i++) {
                Object[] v = input.get(i);
                DataFactory.instance.isEmpty((Integer) v[0], (Double) v[1], (Integer) v[2], i == input.size() - 1, false);
            }
        });
        t.start();
        t.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        DataObserver.cancel("o1", List.of(new Object[] {1, 2.50, 2}, new Object[] {2, 1.00, 3}));
        System.out.printf("%.2f %b %d%n", DataObserver.value, DataFactory.instance.data.get("x"), Ui.rows);
    }
}
