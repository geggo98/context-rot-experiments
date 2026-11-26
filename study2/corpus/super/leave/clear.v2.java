import java.util.List;

record VacationDays(int count) {
    static final VacationDays NONE = new VacationDays(0);

    VacationDays plus(VacationDays other) {
        return new VacationDays(count + other.count);
    }

    VacationDays minus(VacationDays other) {
        return new VacationDays(count - other.count);
    }

    boolean isAtLeast(VacationDays other) {
        return count >= other.count;
    }
}

sealed interface LeaveStatus permits Approved, Rejected {}
record Approved() implements LeaveStatus {}
record Rejected() implements LeaveStatus {}

record LeaveRequest(VacationDays requestedDays, LeaveStatus status) {
    boolean isApproved() {
        return status instanceof Approved;
    }
}

record Employee(VacationDays annualEntitlement, List<LeaveRequest> leaveRequests) {
    VacationDays takenDays() {
        return leaveRequests.stream()
                .filter(LeaveRequest::isApproved)
                .map(LeaveRequest::requestedDays)
                .reduce(VacationDays.NONE, VacationDays::plus);
    }

    VacationDays remainingDays() {
        return annualEntitlement.minus(takenDays());
    }

    boolean canTake(VacationDays requestedDays) {
        return remainingDays().isAtLeast(requestedDays);
    }
}
//---HARNESS---
class Harness {
    public static void main(String[] args) {
        Employee employee = new Employee(new VacationDays(30), List.of(new LeaveRequest(new VacationDays(5), new Approved()), new LeaveRequest(new VacationDays(9), new Rejected())));
        System.out.println(employee.remainingDays().count() + " " + employee.canTake(new VacationDays(26)));
    }
}
