# Clinic Desktop

**A desktop clinic management application developed by J TUONG (JTuongTech).**

Clinic Desktop connects reception, examination rooms, the laboratory, billing, and the pharmacy through a shared visit record. Staff access the features and records permitted by their role, facility, and department.

![Clinic Desktop home screen with the module toolbar](docs/screenshots/home.webp)

## How it works

Reception staff register patients and add each visit to the appropriate examination queue. Clinicians open the visit to review patient history, record findings, write prescriptions, or order lab tests. Lab staff enter results in the same visit record so the clinician can review them.

Billing staff review visit charges and issue receipts. Pharmacy staff review prescriptions awaiting dispensing and track stock movements, inventory levels, batch numbers, and expiration dates. Reporting and printable forms support day-to-day operations.

## Screenshots

Captured from the macOS development build using synthetic data.

### Reception

![Reception screen showing registered visits, queue numbers, and examination rooms](docs/screenshots/reception.webp)

### Examination

![Examination screen showing the patient queue, visit record, and visit history](docs/screenshots/examination.webp)

### Billing

![Billing screen showing itemized charges and the amount due](docs/screenshots/billing.webp)

### Pharmacy

![Pharmacy screen showing sample stock receipts and a prescription awaiting payment](docs/screenshots/pharmacy.webp)

## Run from source

You need **JDK 17**, **Maven**, and a dedicated **SQL Server test database**. Create the database, set the `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables, then run these commands from the repository root.

```bash
mvn -Dmaven.test.skip=true clean package
java -jar clinic-desktop/target/clinic-desktop-1.0.0-SNAPSHOT.jar
```

Sign in with an account configured in the test database.
