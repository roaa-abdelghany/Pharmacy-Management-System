# Pharmacy Management System

A Java 21 desktop application built with JavaFX, Maven and SQLite for the SW 301 OOAD project.

## Included modules

- First-run administrator setup, login and logout
- Three role profiles: Admin, Pharmacist and Cashier
- Medicine and category management, including activate/deactivate and quantity correction with stock audit history
- Inventory monitoring, stock adjustments, low-stock and expiry alerts; low stock means available quantity is less than or equal to the medicine minimum-stock threshold
- Supplier purchases and receiving (receipt of a purchase increases stock)
- Sales drafts, cash/card/online payment status, receipts and sales history
- Dashboard, sales/inventory/payment reports and CSV export
- Admin-only database backup, automatic daily startup backup, and validated restore

## Roles and access

| Role | Access |
|---|---|
| Admin | All modules, staff accounts, reports, database backup and restore |
| Pharmacist | Medicines, inventory, purchases and reports |
| Cashier | Sales and payments; medicine search is available inside the sales screen |

Permissions are checked in the service layer as well as the navigation layer.

## Requirements

- JDK 21
- IntelliJ IDEA (Community or Ultimate)
- Maven 3.9+ (or IntelliJ's bundled Maven integration)
- Internet access on first build so Maven can download dependencies

## Run in IntelliJ IDEA

1. Extract the ZIP.
2. In IntelliJ choose **File → Open** and select the extracted `Pharmacy-Management-System` folder containing `pom.xml`.
3. Open **File → Project Structure → Project** and set **Project SDK = JDK 21**.
4. Open the Maven tool window and click **Reload All Maven Projects**.
5. Expand **Pharmacy Management System → Plugins → javafx → javafx:run** and double-click `javafx:run`.

Alternatively, from the project root run `mvn clean test` and then `mvn javafx:run`.

## First launch

- The application creates the SQLite schema automatically at `data/pharmacy.db`.
- On an empty database, choose **Create First Administrator** on the login screen.
- Enter your own name, username, email and password (at least 8 characters). There is no hard-coded default administrator username or password.
- Sign in using the credentials you just created.
- Add medicine categories and medicine records in **Medicines**. The application does not insert demo medicines, fake sales or fake payments automatically.
- To correct a medicine's existing quantity, select it in **Medicines**, change **Initial quantity**, and click **Update selected**. The difference is recorded as a stock adjustment in the audit history.
- Medicine and user activation controls toggle between **Deactivate selected** and **Activate selected** based on the selected record.
- Expired medicines (expiry date earlier than today) are blocked when creating a sale and checked again before the payment gateway is contacted. No payment is recorded/attempted for a sale containing expired or inactive medicines.
- Saved changes are written to SQLite when the corresponding **Add**, **Update**, **Save**, **Receive**, or transaction action succeeds. Navigating to another page or restarting the app retains saved database records. Text currently being edited in a form is not committed until its save/update action is pressed.
- Use **Users** (Admin only) to create Pharmacist and Cashier accounts and assign their roles.

## End-to-end acceptance test

1. Sign in as Admin and create a Pharmacist and a Cashier from **Users**.
2. In **Medicines**, add a category, then add a medicine with a barcode, price, quantity, minimum stock and future expiry date.
3. In **Purchases**, create a purchase for that medicine and mark it **Received**. Confirm its stock quantity increases exactly once.
4. Log out and sign in as Cashier.
5. Open **Sales**, search for the medicine, add a quantity within available stock and save the draft sale.
6. Open **Payments**, select the unpaid sale, choose **CASH**, enter the amount received and process payment.
7. Confirm the sale becomes **COMPLETED**, the stock decreases by the sold quantity, change is calculated, and a receipt is created.
8. Return to **Sales** and view the receipt. The Cashier must not see Users, Purchases, Inventory management or Reports.
9. Log in as Pharmacist and check medicine/inventory/purchase/report access. Confirm the Pharmacist cannot open Sales, Payments or Users.
10. Log in as Admin and generate all report types, export CSV, create a database backup, then test restore using a copy of that backup.
11. Close and reopen the application; confirm saved records remain.

## Payment gateway note

Cash payments are processed locally. Card and online payments use the included simulated gateway because no real payment-provider account, credentials or merchant endpoint were supplied. The UI and database record success/failure/pending outcomes, but this project does not charge real cards or wallets. A production deployment must replace the simulator with an approved provider SDK/API and keep secrets outside source control.

## Database backup and restore

- The app automatically creates a verified backup at most once per 24 hours when it starts and retains the ten newest backup files in `backups/`.
- Admin can also use **Backup Database** and **Restore Database** from the application navigation.
- Restore validates the selected SQLite file and creates a safety backup of the current database before replacement.
- Do not delete `data/pharmacy.db` if you need to preserve application data.

## Tests

Run `mvn clean test` from the directory containing `pom.xml`. Tests cover database initialization, role seeding, password hashing and sales amount calculations. Also complete the manual acceptance flow above before submission.

## Important submission notes

- `data/pharmacy.db`, `target/`, IDE workspace files and Git metadata are intentionally excluded from the submission ZIP.
- Card/online gateway processing is simulated, not a real financial integration.
- The included project documentation PDF is in `docs/`.
