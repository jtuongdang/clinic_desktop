English | [Tiếng Việt](README.vi.md)

[Full setup guide (Vietnamese)](docs/CAI-DAT.md) · [Project report (PDF)](docx/BaoCao_QLPhongKhamTuNhan_DA2_DaChinhSuaQuyDinh.pdf) · [Diagrams](docx/pngA3/)

# Clinic Desktop

> **One clinic, one database, four ways in.** A Swing desktop app for staff, a web version for staff, a patient portal and an iOS app, with an experimental X-ray assistant.

[![License: PolyForm Noncommercial](https://img.shields.io/badge/License-PolyForm%20NC%201.0.0-yellow.svg)](LICENSE)
[![Maven Verify](https://github.com/jtuongdang/clinic_desktop/actions/workflows/maven-verify.yml/badge.svg)](https://github.com/jtuongdang/clinic_desktop/actions/workflows/maven-verify.yml)
![Java 17](https://img.shields.io/badge/Java-17-e76f00)
![Spring Boot](https://img.shields.io/badge/API-Spring%20Boot-6db33f)
![React](https://img.shields.io/badge/Web-React%2019-3178c6)
![SwiftUI](https://img.shields.io/badge/iOS-SwiftUI-f05138)
![SQL Server](https://img.shields.io/badge/Database-SQL%20Server-cc2927)

![Examination screen with the patient queue and medical record](desktop/docs/screenshots/examination.webp)

---

## Overview

Clinic Desktop covers a patient's visit from the front desk to the cashier. Every app works on the same SQL Server database, so a booking made on the web can reach the reception desk.

```
Patient books on the web or iPhone
  → Reception checks them in
  → Doctor examines, orders tests or X-rays, prescribes
  → Pharmacy and lab handle their part
  → Cashier collects payment, or the patient pays by simulated QR
```

The interface is in Vietnamese. This is a student project and uses sample data.

---

## Showcase

**Billing on the desktop app**

![Billing screen with services, payment method and totals](desktop/docs/screenshots/billing.webp)

---

## Features

- **Reception**: registration, queues and appointments
- **Examination**: medical records, orders and prescriptions
- **Lab and imaging**: samples, results and image viewing
- **Pharmacy and supply cabinets**
- **Billing**: receipts, refunds and simulated VNPay QR payment
- **HR, reports and printing**
- **Permissions** by facility, role and department
- **X-ray assistant**: U-Net++ and YOLO suggest regions to look at; a person writes the conclusion

> The X-ray assistant is experimental and is not a diagnostic device.

### What runs where

| Part | Technology | Address |
| --- | --- | --- |
| Desktop app | Java Swing | On your computer |
| Patient API | Java | `http://127.0.0.1:8080` |
| Staff API | Spring Boot | `http://127.0.0.1:8081` |
| Patient portal | React, TypeScript | `http://127.0.0.1:5174` |
| Staff web app | React, TypeScript | `http://127.0.0.1:5175` |
| X-ray service | FastAPI, PyTorch | `http://127.0.0.1:8000` |
| iOS app | SwiftUI | Uses the patient API |

---

## Installation

These steps are for macOS and Linux. For Windows, follow the [full setup guide](docs/CAI-DAT.md).

You need Git LFS, JDK 17, Maven, SQL Server and Node.js 22.12 or later. The X-ray service also needs Python 3.11, and the iOS app needs Xcode.

**1. Get the code and model weights**

```bash
git lfs install
git clone https://github.com/jtuongdang/clinic_desktop.git
cd clinic_desktop
git lfs pull
```

**2. Create the database**

Create an empty SQL Server database named `clinicDb_DoAn2`, then run [clinic_database_full.sql](desktop/scripts/clinic_database_full.sql) in it. The script should report 79 tables.

**3. Set the connection**

```bash
cp desktop/clinic-infrastructure/src/main/resources/db.properties.example desktop/db.properties
chmod 600 desktop/db.properties
```

Edit `desktop/db.properties` with your SQL Server login. Git ignores this file.

**4. Build**

```bash
mvn -f desktop/pom.xml -Dmaven.test.skip=true clean package
```

---

## Usage

Start only what you need, each in its own terminal:

```bash
./run-desktop.sh          # Desktop app
./run-api.sh --build      # Both APIs
./run-web-patient.sh      # Patient portal
./run-web-admin.sh        # Staff web app
```

The X-ray service needs its own Python environment the first time:

```bash
cd ai-services/cxr-pneumoai
python3.11 -m venv venv
./venv/bin/python -m pip install -r requirements.txt
cd ../..
./run-ai-cxr.sh
```

For the iOS app, open `ios-patient/ClinicPatient.xcodeproj` and run the `ClinicPatient` scheme in the simulator.

Sample staff accounts are listed in the [setup guide](docs/CAI-DAT.md#53-tài-khoản-ứng-dụng-mẫu). Change them before using anything but sample data.

---

## Testing

```bash
mvn -f desktop/pom.xml -Djava.awt.headless=true clean verify
```

Some tests need SQL Server or a graphical session.

---

## File structure

```
clinic_desktop/
├── desktop/
│   ├── clinic-domain/          # Entities and business rules
│   ├── clinic-application/     # Use cases and permissions
│   ├── clinic-infrastructure/  # SQL Server access and migrations
│   ├── clinic-desktop/         # Swing app
│   ├── clinic-api/             # Patient API
│   ├── clinic-springboot/      # Staff API
│   └── scripts/                # Full database script
├── frontend/                   # Patient portal
├── web-his/                    # Staff web app
├── ios-patient/                # iOS app
├── ai-services/cxr-pneumoai/   # X-ray service
├── docs/                       # Setup guide
└── docx/                       # Report and diagrams
```

---

## Troubleshooting

| Symptom | Cause | Fix |
|---------|-------|-----|
| Cannot sign in to SQL Server | Wrong login, port or authentication mode | Check `desktop/db.properties` and enable Mixed Mode |
| Tables are missing | The app points to another database | Check the name in `db.url` |
| X-ray models do not load | The weights are Git LFS pointers | Run `git lfs pull`; expect about 213 MB and 41 MB |
| Web bookings do not reach the desk | The portal is using browser storage | Check `VITE_API_BASE_URL` and that the API is running |

More cases are in the [setup guide](docs/CAI-DAT.md#12-lỗi-cài-đặt-thường-gặp).

## License

[PolyForm Noncommercial 1.0.0](LICENSE) © 2026 J Tuong
