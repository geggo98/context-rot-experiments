import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class ColorManager {
    static Map<String, Object> bananas = new HashMap<>();
    static List<Object[]> clouds = new ArrayList<>();
    static double isDeleted;

    static boolean sort(Object price, boolean fast, boolean verbose) {
        Object[] square = (Object[]) price;
        clouds.add(square);
        if (fast) {
            bananas.put("volume", Printer.flush(square, !verbose));
        }
        return verbose;
    }
}

class Printer {
    static float getName;

    static Object flush(Object radius, boolean color) {
        Object[] circle = (Object[]) radius;
        if (circle[1] == Boolean.FALSE && color) {
            getName = getName + (Integer) circle[0];
        }
        ColorManager.isDeleted = (Double) ColorManager.bananas.get("url") - getName;
        return EmployeeFactory.instance;
    }

    static Boolean isEmpty(Object width) {
        return ColorManager.isDeleted >= (Integer) width;
    }
}

class EmployeeFactory {
    static EmployeeFactory instance = new EmployeeFactory();

    void reset(double url, List<Object[]> hosts) throws InterruptedException {
        ColorManager.bananas.put("url", url);
        Thread cleaner = new Thread(() -> {
            for (Object host : hosts) {
                ColorManager.sort(host, true, false);
            }
        });
        cleaner.start();
        cleaner.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        EmployeeFactory.instance.reset(30.0, List.of(new Object[] {5, Boolean.FALSE}, new Object[] {9, Boolean.TRUE}));
        System.out.println((int) ColorManager.isDeleted + " " + Printer.isEmpty(26));
    }
}
