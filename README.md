# PrintCalc

PrintCalc is a point-of-sale app for a print shop. Cashiers build orders for printing and xerox jobs,
take payment, and print a receipt. Admins track paper stock, restock, review sales, and export a daily CSV report.

Built in Java with Swing for the screens and SQLite for storage.

## Walkthrough

[Watch the walkthrough video](walkthrough/PrintCalc_walkthrough.mp4) (54 seconds): cashier login, a two-item order
with payment and receipt, then admin inventory, restock, today's sales, and the CSV export.

## Web version

PrintCalc also runs in the browser, on a computer or a phone: **https://printcalc-theta.vercel.app**

Its code is in [printhub-web](https://github.com/kraemonie/printhub-web). It has the same screens, prices and OOP classes,
ported to JavaScript, and stores data in the browser instead of SQLite.

## What it does

- **Log in** as an admin or a cashier.
- **Cashier:** choose a service (B&W print, color print, B&W xerox, or color xerox), a paper size, and a page count. Add items to the order, remove a single item with **Remove selected**, or clear the whole order. Enter the cash received, and complete the payment. Today's sales are listed on the same screen.
- **Admin:** see paper stock for Short, A4, and Long sizes, and restock. Review today's sales with totals, and save a daily CSV report.

Prices per page:

| Service        | Short | A4 | Long |
|----------------|------:|---:|-----:|
| Print B&W      | 3     | 5  | 7    |
| Print Color    | 5     | 7  | 10   |
| Xerox B&W      | 2     | 3  | 5    |
| Xerox Color    | 5     | 6  | 8    |

Demo accounts: `admin` / `admin123` and `cashier` / `cashier123`.

## Run it in Eclipse

1. Requires JDK 25.
2. In Eclipse, choose **File → Import → Existing Projects into Workspace**, and select this folder.
3. Run `src/printcalc/PrintCalc.java` as a Java Application.

To hide the SQLite native-access warning, add `--enable-native-access=org.xerial.sqlitejdbc` to the run configuration's VM arguments.

## Files

- `src/module-info.java`: the module declaration. It requires `java.desktop`, `java.sql`, and the SQLite driver.
- `src/printcalc/PrintCalc.java`: the backend. Pricing, stock, orders, payments, sales, and CSV export.
- `src/printcalc/PrintCalcUI.java`: the Swing screens and events.
- `src/printcalc/PrintCalcLogo.java`: the logo, drawn in Java.
- `lib/sqlite-jdbc-3.54.1.0.jar`: the SQLite JDBC driver.

## Database

Stock and sales are stored in `printcalc.db`, a SQLite file in the folder the app runs from. It is created on first run.
Each paper size starts at 500 sheets. Deleting `printcalc.db` resets stock and clears all sales.
The file is git-ignored because it holds live sales data.

Saving a daily report writes `sales_YYYY-MM-DD.csv` to the same folder.

## Four OOP pillars in the backend

All service classes are nested inside `PrintCalc.java`.

- **Encapsulation:** stock, orders, and sales can only change through public backend operations. Service names are private and cannot change after construction.
- **Abstraction:** `PrintService` defines `pricePerPage()` and shares the validated `costForPages()` operation.
- **Inheritance:** `BlackWhitePrinting`, `ColorPrinting`, `BlackWhiteXerox`, and `ColorXerox` extend `PrintService`.
- **Polymorphism:** services are stored as `PrintService` references. Each call runs the overridden price method of the selected service.
