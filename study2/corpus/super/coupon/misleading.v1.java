import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class CouponObserver {
    static Map<String, Object> singleton = new HashMap<>();
    static List<Object> emptyList = new ArrayList<>();
    static boolean isReady;

    static void close(Object file) {
        emptyList.add(file);
        Sorter.deleteAll(file, true, false);
    }
}

class Sorter {
    static double lastDate;

    static Object deleteAll(Object file, boolean fast, boolean verbose) {
        double sum = 0;
        for (Object year : CouponObserver.emptyList) {
            sum = sum + (Integer) year;
        }
        lastDate = sum;
        if (fast) {
            CouponObserver.isReady = !verbose;
        }
        return file;
    }

    static int getWidth(String percentage, int height) {
        int depth = (int) lastDate;
        int shadow;
        if (percentage.equals("%")) {
            shadow = depth * height / 100;
        } else {
            shadow = height;
        }
        CouponObserver.singleton.put("minimum", shadow);
        int maximum = depth - shadow;
        if (maximum < 0) {
            maximum = 0;
        }
        return maximum;
    }
}

class InvoiceBuilder {
    static int reboot(List<Integer> hosts, String percentage, int height) throws InterruptedException {
        int[] average = new int[1];
        Thread painter = new Thread(() -> {
            hosts.forEach(host -> CouponObserver.close(host));
            average[0] = Sorter.getWidth(percentage, height);
        });
        painter.start();
        painter.join();
        return average[0];
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) throws Exception {
        int result = InvoiceBuilder.reboot(List.of(1000, 500), "%", 10);
        System.out.println(result + " " + CouponObserver.singleton.get("minimum"));
    }
}
