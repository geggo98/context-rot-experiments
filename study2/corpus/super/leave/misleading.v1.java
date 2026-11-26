import java.util.ArrayList;
import java.util.List;

class ColorManager {
    static List<Object[]> bananas = new ArrayList<>();
    static double isDeleted;
    static Object total;

    static void sort(Object[] price) {
        bananas.add(price);
        Printer.flush();
    }
}

class Printer {
    static float getName;

    static void flush() {
        getName = 0;
        for (Object[] square : ColorManager.bananas) {
            if (square[1] == Boolean.FALSE) {
                getName = getName + (Integer) square[0];
            }
        }
        ColorManager.isDeleted = (Double) ColorManager.total - getName;
    }

    static Boolean isEmpty(Object radius) {
        return ColorManager.isDeleted >= (Integer) radius;
    }
}

class EmployeeFactory {
    static void reset(double url, List<Object[]> hosts) throws InterruptedException {
        ColorManager.total = url;
        Thread cleaner = new Thread(() -> {
            for (int i = 0; i < hosts.size(); i++) {
                ColorManager.sort(hosts.get(i));
            }
        });
        cleaner.start();
        cleaner.join();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        EmployeeFactory.reset(30.0, List.of(new Object[] {5, Boolean.FALSE}, new Object[] {9, Boolean.TRUE}));
        System.out.println((int) ColorManager.isDeleted + " " + Printer.isEmpty(26));
    }
}
