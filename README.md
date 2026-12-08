# GaadiGo

A vehicle rental system for cars, bikes and trucks, written in plain Java 17 with no frameworks
and no external libraries. It started as a console app for a college OOP project and now also
runs as a website with a customer side and a staff side.

![Browsing vehicles in user mode](docs/screenshots/user-browse.png)

## What it does

**User mode** (the website opens here) is what a customer sees:

- Browse 106 vehicles, with categories for cars, bikes, trucks, electric and luxury.
- Search by brand or model, filter by price range and class, and sort by price, popularity or name.
- Open a vehicle to see its rules and a live price for the number of days you pick.
- Reserve it, then find it under **Your trips** with past invoices.

**Admin mode** is for GaadiGo staff:

- Overview of revenue, rentals, vehicles out on rent and customers by tier.
- Return a vehicle: see the bill first, then close the rental and print the invoice.
- Add vehicles, and send them to maintenance so they cannot be rented.
- See every rental and customer, and the table of what each role is allowed to do.

There is no login. This is a proof of concept, so anyone can switch between user and admin
mode from the top bar. The server still checks the role on every request (see
[Roles and permissions](#roles-and-permissions)).

The original **console app** is still here too: a menu in the terminal with the same rules.

| Vehicle details and live price | Admin overview |
|---|---|
| ![Vehicle details](docs/screenshots/user-vehicle.png) | ![Admin overview](docs/screenshots/admin-overview.png) |
| **Price filter** | **Roles and permissions** |
| ![Filters](docs/screenshots/user-filters.png) | ![Access table](docs/screenshots/admin-access.png) |

## Run it on your computer

You need **JDK 17** (for example [Eclipse Temurin 17](https://adoptium.net/)). Nothing else is installed.

| What | Command | Then |
|---|---|---|
| Website | `bash run-web.sh` | Open http://localhost:8080 |
| Website on another port | `bash run-web.sh 8081` | Open http://localhost:8081 |
| Console app | `bash run.sh` | Use the menu in the terminal |
| Tests | `bash test.sh` | Prints `ALL CHECKS PASSED (74 checks)` |

On Windows, run these in Git Bash. The scripts use `JAVA_HOME` if it is set, so an older Java on
the PATH is not picked by mistake.

**In Eclipse:** import the folder as an existing project (it is set up for Java 17), then
right-click `src/com/gaadigo/web/WebServer.java` and choose **Run As > Java Application**.
Run `SelfCheck.java` with the VM argument `-ea` to run the tests.

All data lives in memory. It is reset every time the server starts, and the demo data is loaded
again: 106 vehicles, 10 customers and a few past trips.

## Deploy on Render

The repository has a `Dockerfile` and a `render.yaml`. Render runs Java apps through Docker,
and the Docker build compiles the code and runs all 74 checks before it starts the server.

1. Sign in at [render.com](https://render.com) with GitHub.
2. Choose **New > Blueprint**, pick this repository, and confirm. Render reads `render.yaml`
   and creates a free web service called `gaadigo`.
   Or choose **New > Web Service**, pick this repository and set **Language** to **Docker**.
3. Wait for the build to finish. Your site is at the `onrender.com` address Render shows.

Render sets the `PORT` environment variable. When it is set, the server uses that port and
accepts visitors from the internet. On your own computer `PORT` is not set, so the server only
answers on `localhost`.

On the free plan the service goes to sleep after about 15 minutes without visitors. The next
visit wakes it up, which takes up to a minute, and the data starts fresh.

## How the price is worked out

| Vehicle | Daily rate (Standard class) | Extras and rules |
|---|---|---|
| Car | Rs.1500.00 | 7-seaters add Rs.300.00 a day. Electric cars get 5% off the rent. Insurance is optional at Rs.250.00 a day. |
| Bike | Rs.400.00 | 15% off the rent for 7 days or more. A helmet is optional at Rs.50.00 a day. |
| Truck | Rs.3000.00 | Rs.12.00 per km. Trucks over 10 tonnes add Rs.1000.00 a day. Insurance is required at Rs.500.00 a day. |

Every vehicle also has a **class**, which sets its daily rate:
Standard 100%, Comfort 130%, Premium 180% and Luxury 280% of the rate above.

The bill is worked out in this order:

1. Rent, plus a helmet if chosen.
2. Late penalty: 50% of the vehicle's daily rate for each day past the booking.
3. Insurance.
4. Membership discount on that subtotal: Silver (after 3 completed rentals) gets 5% off,
   Gold (after 6) gets 10% off.
5. 18% GST on the amount after the discount.

Amounts are rounded to the paisa and printed as `Rs.` with 2 decimals. The tests check these
worked examples, all for a Regular customer:

| Example | Trip | Total |
|---|---|---|
| A | Standard petrol 5-seater car, 3 days, with insurance | Rs.6195.00 |
| B | Standard bike, 7 days, with a helmet | Rs.3221.40 |
| C | Standard 12-tonne truck, 2 days, 150 km | Rs.12744.00 |
| D | The car from A, booked 3 days but used 4 | Rs.9145.00 |

## Roles and permissions

Access control is built from plain classes and enums, with no tokens or frameworks:

- `Permission` (enum) lists the 10 actions, such as `RENT_VEHICLE` and `MANAGE_FLEET`.
- `Role` (enum) has `USER` and `ADMIN`. Each role stores the array of permissions it has, and
  `role.check(permission)` throws `AccessDeniedException` when one is missing.
- `Account` (class) holds a `Role` and, in user mode, the `Customer` using the site. It adds the
  ownership rule: a user sees and books only as themselves, and an admin sees everything.

```java
public enum Role {
    USER("User", new Permission[] {
        Permission.BROWSE_VEHICLES, Permission.GET_QUOTE, Permission.RENT_VEHICLE,
        Permission.VIEW_OWN_RENTALS, Permission.REGISTER_CUSTOMER
    }),
    ADMIN("Admin", Permission.values());
    ...
}
```

The page sends its mode in the `X-GaadiGo-Role` header. Every API route in `ApiHandler` calls
`account.check(...)` first, and a refused request gets HTTP 403. A missing or unknown role
counts as `USER`, the role with the fewest permissions.

## OOP concepts and where to find them

| Concept | Where |
|---|---|
| Abstraction | `Vehicle` is abstract, with abstract `calculateRent`, `getType` and `getDetails` |
| Inheritance and `super(...)` | `Car`, `Bike` and `Truck` extend `Vehicle`; the web handlers extend `BaseHandler` |
| Encapsulation | Private fields with getters; constructors reject bad values |
| Runtime polymorphism | `calculateRent`, `isElectric` and `getLocation` are called on a `Vehicle` reference |
| Overloading | `Truck.calculateRent(days)` and `calculateRent(days, km)`; two constructors per vehicle, linked with `this(...)` |
| Interfaces | `Insurable` (cars and trucks), `Trackable` (trucks); the web handlers implement `HttpHandler` |
| Enums with fields | `MembershipTier`, `Segment`, `Permission`, `Role` (which links to `Permission`) |
| Composition | `Rental` has a `Customer` and a `Vehicle`; `Account` has a `Role` and a `Customer`; `Vehicle` has a `Segment` |
| Static members | ID counters such as `CAR-101` and `INV-1001`; constants such as `GST_RATE` |
| Custom checked exceptions | `VehicleNotAvailableException`, `InvalidInputException`, `AccessDeniedException` |
| Exception handling | `try/catch/finally` in `Main`; the API turns exceptions into 400, 403 and 409 responses |

## Project structure

```
src/com/gaadigo/
  Main.java                 console app (menu)
  SelfCheck.java            74 checks, run with java -ea
  model/                    Vehicle, Car, Bike, Truck, Customer, Rental,
                            FuelType, MembershipTier, Segment
  contracts/                Insurable, Trackable
  access/                   Permission, Role, Account
  exceptions/               VehicleNotAvailableException, InvalidInputException,
                            AccessDeniedException
  service/                  RentalAgency (all the business rules), DemoData
  util/                     InvoicePrinter (invoice box, saved to invoices/)
  web/                      WebServer, BaseHandler, ApiHandler, StaticFileHandler, Json
webapp/                     index.html, style.css, app.js (plain JavaScript)
docs/                       project report (HTML and PDF), plan, demo input and output, screenshots
run.sh, run-web.sh, test.sh build and run scripts
Dockerfile, render.yaml     deployment
```

The web server is `com.sun.net.httpserver`, which comes with the JDK. JSON is written by hand in
`Json.java`, and user-typed text is always shown with `textContent`, never as HTML.

## Limits

- No login: anyone can switch to admin mode. A real system would need accounts and passwords.
- No database: data is kept in memory and is lost when the server stops.
- Requests are handled one at a time, which is enough for a demo.
- The project report in `docs/` describes the console version. The website, roles and vehicle
  classes were added afterwards.
