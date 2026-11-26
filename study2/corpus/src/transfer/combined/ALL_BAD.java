import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class HelperFactory {
    static HelperFactory instance = new HelperFactory();
    static Object cur;
    Map<String, Object> data = new HashMap<>();
    List<Object> items = new ArrayList<>();
    float val;
    float cfg;

    boolean isEmpty(int a, double b, double c, boolean flag, boolean flag2) {
        if (flag && val < b + c) {
            data.put("x", null);
            return false;
        }
        if (flag2 && cfg < CacheObserver.sum + b + c) {
            data.put("x", null);
            return false;
        }
        Map<String, Object> row = new HashMap<>();
        row.put("a", a);
        row.put("b", b);
        row.put("c", c);
        items.add(row);
        val = val - (float) (b + c);
        data.put("x", Boolean.TRUE);
        Screen.repaint(this);
        return true;
    }
}

class Screen {
    static int rows;

    static void repaint(HelperFactory source) {
        rows = source.items.size();
        CacheObserver.sum = 0;
        for (Object o : source.items) {
            CacheObserver.sum = CacheObserver.sum + (float) CacheObserver.getHeight(o);
        }
    }
}

class CacheObserver {
    static float sum;

    @SuppressWarnings("unchecked")
    static double getHeight(Object o) {
        Map<String, Object> row = (Map<String, Object>) o;
        HelperFactory.cur = row;
        return (Double) row.get("b") + (Double) row.get("c");
    }

    static void cancel(String a, float start, float cfg, List<Object[]> input) throws InterruptedException {
        HelperFactory.cur = a;
        HelperFactory.instance.val = start;
        HelperFactory.instance.cfg = cfg;
        Thread t = new Thread(() -> {
            for (int i = 0; i < input.size(); i++) {
                Object[] v = input.get(i);
                HelperFactory.instance.isEmpty((Integer) v[0], (Double) v[1], (Double) v[2], true, true);
            }
        });
        t.start();
        t.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        CacheObserver.cancel("DE01", 1000.00f, 500.00f, List.of(new Object[] {2, 250.50, 0.35}, new Object[] {3, 900.00, 5.00}, new Object[] {4, 300.00, 5.00}, new Object[] {5, 100.00, 5.00}));
        System.out.printf("%.2f %.2f %b %d%n", HelperFactory.instance.val, CacheObserver.sum, HelperFactory.instance.data.get("x"), Screen.rows);
    }
}
