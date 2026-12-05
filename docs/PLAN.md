# GaadiGo - Plan (Phase 1)

## Files (16 Java files)

```
src/com/gaadigo/
  Main.java                                   menu loop, try/catch/finally
  SelfCheck.java                              assert checks of worked examples A-D (java -ea)
  model/Vehicle.java                          abstract class, abstract calculateRent(int days)
  model/Car.java                              extends Vehicle implements Insurable
  model/Bike.java                             extends Vehicle
  model/Truck.java                            extends Vehicle implements Insurable, Trackable
  model/Customer.java                         customer data + membership tier
  model/Rental.java                           HAS-A Customer, HAS-A Vehicle; bill calculation
  model/FuelType.java                         enum PETROL, DIESEL, EV
  model/MembershipTier.java                   enum REGULAR(0), SILVER(5), GOLD(10)
  contracts/Insurable.java                    interface
  contracts/Trackable.java                    interface
  exceptions/VehicleNotAvailableException.java  checked exception
  exceptions/InvalidInputException.java         checked exception
  service/RentalAgency.java                   lists/maps of vehicles, customers, rentals
  util/InvoicePrinter.java                    boxed bill on screen + invoices/INV-<n>.txt
run.sh   compile src/ into out/ and run Main
test.sh  compile and run SelfCheck with java -ea
```

## Relationships

- Car, Bike, Truck extend Vehicle (inheritance, super(...) chaining).
- Car implements Insurable; Truck implements Insurable and Trackable; Bike implements neither.
- Rental HAS-A Customer and HAS-A Vehicle (composition).
- Customer HAS-A MembershipTier; Car HAS-A FuelType.
- RentalAgency holds List<Vehicle>, Map<String, Customer>, List<Rental>.
- Main uses RentalAgency; RentalAgency uses InvoicePrinter.

## Decisions on open pricing points

1. Late penalty uses the class's standard daily rate (Car 1500, Bike 400, Truck 3000),
   not including the 7-seater extra or the EV discount.
2. The bike's 15% long-rental discount is decided by the days actually charged (days used).
3. Car insurance and bike helmet are chosen at rent time and remembered for that rental.
