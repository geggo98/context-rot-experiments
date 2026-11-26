import java.util.List;

record VacationDays(int count) {
    static final VacationDays NONE = new VacationDays(0);

    VacationDays plus(VacationDays other) {
        return new VacationDays(count + other.count);
    }

    VacationDays minus(VacationDays other) {
        return new VacationDays(count - other.count);
    }
}

sealed interface LeaveDecision permits Approved, Rejected {}
record Approved() implements LeaveDecision {}
record Rejected() implements LeaveDecision {}

record LeaveRequest(VacationDays days, LeaveDecision decision) {
    boolean isApproved() {
        return decision instanceof Approved;
    }
}

record Employee(String name, VacationDays annualEntitlement, List<LeaveRequest> requests) {
    VacationDays takenDays() {
        return requests.stream()
                .filter(LeaveRequest::isApproved)
                .map(LeaveRequest::days)
                .reduce(VacationDays.NONE, VacationDays::plus);
    }

    VacationDays remainingDays() {
        return annualEntitlement.minus(takenDays());
    }

    boolean canTake(VacationDays requested) {
        return remainingDays().count() >= requested.count();
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Employee employee = new Employee("a", new VacationDays(30), List.of(new LeaveRequest(new VacationDays(5), new Approved()), new LeaveRequest(new VacationDays(9), new Rejected())));
        System.out.println(employee.remainingDays().count() + " " + employee.canTake(new VacationDays(26)));
    }
}
