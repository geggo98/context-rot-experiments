import java.util.List;

record Price(int cents) {
    static final int WHOLE_PERCENT = 100;
    Price plus(Price addend) { return new Price(cents + addend.cents); }
    Price times(int multiple) { return new Price(cents * multiple); }
    Price share(int percent) { return new Price(cents * percent / WHOLE_PERCENT); }
    Price atMost(Price cap) { return cents < cap.cents ? this : cap; }
}

record Period(int pickupDay, int dropoffDay) {
    static final int DAYS_PER_WEEK = 7;
    int days() { return Math.max(dropoffDay - pickupDay, 1); }
    int weeks() { return days() / DAYS_PER_WEEK; }
    int oddDays() { return days() % DAYS_PER_WEEK; }
}

record Mileage(int kmOut, int kmIn) {
    int driven() { return kmIn - kmOut; }
    int over(int allowance) { return Math.max(driven() - allowance, 0); }
}

sealed interface RentalState permits Reserved, OnRoad, Returned, Cancelled {
    default boolean isOpen() { return this instanceof Reserved || this instanceof OnRoad; }
}
record Reserved(String customer, int validUntil) implements RentalState {}
record OnRoad(String customer, int pickedUpOn, int kmAtPickup) implements RentalState {}
record Returned(Period period, Mileage mileage) implements RentalState {}
record Cancelled(int cancelledOn) implements RentalState {}

sealed interface Vehicle permits Compact, Van, Electric {
    Price dailyRate();
    Price kmCharge(Mileage mileage, Period period);
}
record Compact() implements Vehicle {
    static final int BASE_CENTS = 3900, FREE_KM_PER_DAY = 150, CENTS_PER_EXTRA_KM = 25;
    public Price dailyRate() { return new Price(BASE_CENTS); }
    public Price kmCharge(Mileage mileage, Period period) { return new Price(CENTS_PER_EXTRA_KM).times(mileage.over(FREE_KM_PER_DAY * period.days())); }
}
record Van(int payloadKg) implements Vehicle {
    static final int BASE_CENTS = 6900, PAYLOAD_STEP_KG = 500, CENTS_PER_STEP = 1000, FREE_KM_PER_DAY = 100, CENTS_PER_EXTRA_KM = 40;
    int startedSteps() { return (payloadKg + PAYLOAD_STEP_KG - 1) / PAYLOAD_STEP_KG; }
    public Price dailyRate() { return new Price(BASE_CENTS).plus(new Price(CENTS_PER_STEP).times(startedSteps())); }
    public Price kmCharge(Mileage mileage, Period period) { return new Price(CENTS_PER_EXTRA_KM).times(mileage.over(FREE_KM_PER_DAY * period.days())); }
}
record Electric(int batteryKwh) implements Vehicle {
    static final int BASE_CENTS = 5000, RATE_PER_KWH = 20;
    public Price dailyRate() { return new Price(BASE_CENTS + batteryKwh * RATE_PER_KWH); }
    public Price kmCharge(Mileage mileage, Period period) { return new Price(0); }
}

sealed interface Coverage permits LiabilityOnly, PartialCover, FullCover {
    Price premium(Period period);
    Price ownShare(Price damage);
}
record LiabilityOnly() implements Coverage {
    public Price premium(Period period) { return new Price(0); }
    public Price ownShare(Price damage) { return damage; }
}
record PartialCover(Price deductible) implements Coverage {
    static final int CENTS_PER_DAY = 900;
    public Price premium(Period period) { return new Price(CENTS_PER_DAY).times(period.days()); }
    public Price ownShare(Price damage) { return damage.atMost(deductible); }
}
record FullCover() implements Coverage {
    static final int CENTS_PER_DAY = 1800, MAX_BILLED_DAYS = 14;
    public Price premium(Period period) { return new Price(CENTS_PER_DAY).times(Math.min(period.days(), MAX_BILLED_DAYS)); }
    public Price ownShare(Price damage) { return new Price(0); }
}

record Driver(String licence, int age) {
    static final int YOUNG_BELOW = 25, YOUNG_CENTS_PER_DAY = 1200;
    Price surcharge(Period period) { return age < YOUNG_BELOW ? new Price(YOUNG_CENTS_PER_DAY).times(period.days()) : new Price(0); }
}

record Agreement(Vehicle vehicle, Coverage coverage, Period period, Mileage mileage) {}

record Invoicer(int seasonPercent) {
    static final int PAID_DAYS_PER_WEEK = 5;
    Price rent(Vehicle vehicle, Period period) {
        Price rate = vehicle.dailyRate();
        return rate.times(period.weeks() * PAID_DAYS_PER_WEEK).plus(rate.times(period.oddDays())).share(seasonPercent);
    }
    Price total(Agreement agreement) {
        Vehicle vehicle = agreement.vehicle();
        Period period = agreement.period();
        return rent(vehicle, period).plus(vehicle.kmCharge(agreement.mileage(), period)).plus(agreement.coverage().premium(period));
    }
    Price totalWithDriver(Agreement agreement, Driver driver) { return total(agreement).plus(driver.surcharge(agreement.period())); }
    Price afterDamage(Agreement agreement, Price damage) { return total(agreement).plus(agreement.coverage().ownShare(damage)); }
    Price monthRevenue(List<Agreement> agreements) { return agreements.stream().map(this::total).reduce(new Price(0), Price::plus); }
}

final class RentalDesk {
    static RentalState handOver(RentalState state, String customer, int today, int kmNow) {
        return switch (state) {
            case Reserved reserved when today > reserved.validUntil() -> new Cancelled(today);
            case Reserved reserved when reserved.customer().equals(customer) -> new OnRoad(customer, today, kmNow);
            case Reserved reserved -> reserved;
            default -> state;
        };
    }
    static RentalState takeBack(RentalState state, int today, int kmNow) {
        return state instanceof OnRoad onRoad ? new Returned(new Period(onRoad.pickedUpOn(), today), new Mileage(onRoad.kmAtPickup(), kmNow)) : state;
    }
    static RentalState cancel(RentalState state, int today) { return state instanceof Reserved ? new Cancelled(today) : state; }
}
//---HARNESS---
class Harness {
    static int hcode(RentalState hx) { return hx instanceof Reserved ? 0 : hx instanceof OnRoad ? 1 : hx instanceof Returned ? 2 : 3; }
    static void hshow(RentalState hx) { System.out.println(hcode(hx) + " " + hx.isOpen()); }
    public static void main(String[] args) {
        Invoicer hlow = new Invoicer(80), hpeak = new Invoicer(120);
        Vehicle hsmall = new Compact(), hbig = new Van(1200), hev = new Electric(64);
        Coverage hbare = new LiabilityOnly(), hpart = new PartialCover(new Price(50000)), hfull = new FullCover();
        Period hshort = new Period(10, 12), hsame = new Period(5, 5), hlong = new Period(0, 23);
        Mileage hnear = new Mileage(1000, 1200), hfar = new Mileage(2000, 8000);
        Driver hyoung = new Driver("L1", 22), hadult = new Driver("L2", 40);
        Agreement ha1 = new Agreement(hsmall, hbare, hshort, hnear), ha2 = new Agreement(hbig, hpart, hlong, hfar), ha3 = new Agreement(hev, hfull, hlong, hfar);
        Agreement ha4 = new Agreement(hbig, hfull, hsame, hnear), ha5 = new Agreement(hsmall, hpart, hsame, hfar);
        System.out.println(hlow.total(ha1).cents());
        System.out.println(hlow.total(ha2).cents());
        System.out.println(hlow.total(ha3).cents());
        System.out.println(hpeak.total(ha4).cents());
        System.out.println(hpeak.total(ha5).cents());
        System.out.println(hpeak.totalWithDriver(ha1, hyoung).cents());
        System.out.println(hlow.totalWithDriver(ha2, hadult).cents());
        System.out.println(hlow.afterDamage(ha1, new Price(30000)).cents());
        System.out.println(hlow.afterDamage(ha2, new Price(30000)).cents());
        System.out.println(hpeak.afterDamage(ha5, new Price(80000)).cents());
        System.out.println(hpeak.afterDamage(ha3, new Price(80000)).cents());
        List<Agreement> hall = List.of(ha1, ha2, ha3, ha4, ha5);
        System.out.println(hlow.monthRevenue(hall).cents());
        System.out.println(hpeak.monthRevenue(hall).cents());
        hshow(RentalDesk.handOver(new Reserved("Ann", 20), "Ann", 15, 1000));
        hshow(RentalDesk.handOver(new Reserved("Ann", 20), "Ann", 21, 1000));
        hshow(RentalDesk.handOver(new Reserved("Ann", 20), "Bob", 15, 1000));
        hshow(RentalDesk.handOver(new OnRoad("Ann", 15, 1000), "Bob", 16, 1000));
        hshow(RentalDesk.takeBack(new OnRoad("Ann", 15, 1000), 18, 1400));
        hshow(RentalDesk.takeBack(new Reserved("Ann", 20), 18, 1400));
        hshow(RentalDesk.cancel(new Reserved("Ann", 20), 18));
        hshow(RentalDesk.cancel(new OnRoad("Ann", 15, 1000), 18));
        Returned hback = (Returned) RentalDesk.takeBack(new OnRoad("Ann", 15, 1000), 18, 1400);
        System.out.println(hback.period().days());
        System.out.println(hback.mileage().driven());
    }
}
