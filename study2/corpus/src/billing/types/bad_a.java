import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class Invoices {
    static Map<String, Object> line(String tariff, String period, String fee) {
        Map<String, Object> line = new HashMap<>();
        line.put("tariff", tariff);
        line.put("period", period);
        line.put("fee", fee);
        return line;
    }

    static Map<String, Object> invoice(List<Map<String, Object>> lines, String status) {
        Map<String, Object> invoice = new HashMap<>();
        invoice.put("lines", lines);
        invoice.put("status", status);
        return invoice;
    }

    @SuppressWarnings("unchecked")
    static String total(Map<String, Object> invoice) {
        return ((List<Map<String, Object>>) invoice.get("lines")).stream().map(line -> new BigDecimal((String) line.get("fee"))).reduce(BigDecimal.ZERO, BigDecimal::add).toPlainString();
    }

    static boolean isCollectible(Map<String, Object> invoice) {
        return "ACTIVE".equals(invoice.get("status"));
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Map<String, Object> march = Invoices.line("basic", "2026-03", "19.90");
        Map<String, Object> april = Invoices.line("pro", "2026-04", "9.50");
        Map<String, Object> invoice = Invoices.invoice(List.of(march, april), "ACTIVE");
        System.out.printf("%.2f %b%n", new BigDecimal(Invoices.total(invoice)), Invoices.isCollectible(invoice));
    }
}
