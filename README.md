# FINDORA
**Lost. Found. Reunited.**

FINDORA is a centralized campus-based Lost & Found Android application designed to help university students report, search, claim, and recover lost items safely and efficiently. Instead of relying on scattered chat groups or social media posts, FINDORA connects students, campus Security Posts, and administrators in one structured platform.

---

## Key Features

### Student Features
- **Authentication:** Secure student registration and login powered by Firebase Authentication.
- **Lost & Found Reporting:** Submit detailed reports for lost items or found items (including photos, categories, descriptions, and campus locations).
- **Browse, Search & Filter:** Explore reported items with keyword search, category filters, and location-based filtering.
- **Smart Item Matching:** Automated matching recommendations that compare lost and found reports based on item name, category, color, location, and time.
- **Google Maps Integration:** View campus incident locations on an interactive map for easier item tracking.
- **Ownership Claim & QR Pickup Pass:** Submit ownership claims, track claim approval status, and receive a one-time QR Code pass to collect verified items at the campus Security Post.
- **Report & Claim History:** Monitor personal submitted reports and ongoing claim requests.

### Admin & Security Post Features
- **Admin Dashboard:** Centralized overview of incoming lost/found reports, pending claims, and completed handovers.
- **Report Moderation:** Review and verify found items deposited at the Security Post Lost & Found Collection Box before public listing.
- **Claim Verification:** Evaluate student ownership claims and approve or reject requests.
- **QR Code Pickup Verification & Handover:** Scan and validate one-time pickup QR Codes at the Security Post and record final item handovers.

---

## How It Works
1. A student submits a **Lost Item** report or a **Found Item** report in FINDORA.
2. Found items are deposited into the **Lost & Found Collection Box** at the campus Security Post.
3. An **Admin** verifies the report and approves it for listing.
4. The system suggests potential matches via **Smart Item Matching**, and the owner submits an **Ownership Claim**.
5. Once the Admin approves the claim, the owner receives a **One-Time QR Code**.
6. The owner presents the QR Code at the **Security Post**, where the Admin/officer scans it to verify and complete the handover.

---

## Tech Stack
- **IDE & Language:** Android Studio, Java, XML
- **Backend & Database:** Firebase Authentication, Cloud Firestore, Firebase Storage
- **Maps & Location:** Google Maps SDK for Android
- **Verification:** QR Code Generator & Scanner Library
- **Design System:** Navy Blue, Muted Gold, Black & White minimalist UI (100% English)
- **Version Control:** Git & GitHub

---

## Project Structure
```text
app/src/main/
├── java/com/example/findora/   # Activities, Managers, Models, Repositories & Feature Logic
├── res/
│   ├── layout/                 # XML screen layouts, cards, and empty states
│   ├── drawable/               # Custom badges, buttons, icons, and input shapes
│   └── values/                 # Color palette, dimensions, strings, and themes
└── AndroidManifest.xml         # App components, permissions, and SDK configurations
