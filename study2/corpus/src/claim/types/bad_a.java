import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class Claims {
    static Map<String, Object> damage(String part, String loss) {
        Map<String, Object> damage = new HashMap<>();
        damage.put("part", part);
        damage.put("loss", loss);
        return damage;
    }

    static Map<String, Object> claim(String policy, String deductible, List<Map<String, Object>> damages, String status) {
        Map<String, Object> claim = new HashMap<>();
        claim.put("policy", policy);
        claim.put("deductible", deductible);
        claim.put("damages", damages);
        claim.put("status", status);
        return claim;
    }

    @SuppressWarnings("unchecked")
    static String totalLoss(Map<String, Object> claim) {
        return ((List<Map<String, Object>>) claim.get("damages")).stream().map(damage -> new BigDecimal((String) damage.get("loss"))).reduce(BigDecimal.ZERO, BigDecimal::add).toString();
    }

    static boolean isPayable(Map<String, Object> claim) {
        return "APPROVED".equals(claim.get("status")) && new BigDecimal(totalLoss(claim)).compareTo(new BigDecimal((String) claim.get("deductible"))) > 0;
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Map<String, Object> claim = Claims.claim("p1", "150.00", List.of(Claims.damage("glass", "400.50"), Claims.damage("door", "120.25")), "APPROVED");
        System.out.printf("%.2f %b%n", new BigDecimal(Claims.totalLoss(claim)), Claims.isPayable(claim));
    }
}
