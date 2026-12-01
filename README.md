# FinNest

### Your money is everywhere. That's costing you.

**FinNest puts it in one place.**
Receipts, subscriptions, warranties, refunds, bills, documents and bank statements, organised in one connected app.

*Your entire financial life. One home.*

---

## Why FinNest exists

Managing money is more than knowing your bank balance. A normal financial life is spread across:

- email inboxes full of receipts
- phone galleries of receipt photos
- a subscription spreadsheet, or none at all
- paper folders of payslips, policies and contracts
- calendar reminders for due dates
- several bank and budgeting apps

The result is predictable. Receipts fade or get buried. Free trials turn into paid plans. Subscription prices creep up unnoticed. Return and warranty deadlines pass. Refunds are never followed up. When proof of purchase is finally needed, it can't be found.

The problem is not any single missing tool. It is that **everything is scattered**. FinNest fixes the scatter.

## The idea

FinNest is not a budgeting app with extra tabs. Its core idea is **connected records**:

- A purchase links to its receipt, its payment, its warranty and any refund or claim.
- A subscription links to its recurring payment, its renewal date and its cancellation record.
- A document is searchable and tied to the financial activity it belongs to.

One example: you buy a television and photograph the receipt. FinNest saves the original, reads the details, and files the purchase. You record the warranty and get reminders. When the TV develops a fault, the receipt, the warranty and the claim history are already together in one record.

**Nothing slips through.**

## Features

### Receipt vault
- Upload photos, images and PDF invoices
- OCR reads the retailer, date, total and category
- Every extracted field can be corrected, and the original file is always kept untouched
- Search by retailer, category, filename or text found on the receipt
- Filter by date range

### Subscriptions and recurring payments
- Track subscriptions, free trials, billing cycles and renewal dates
- See your total monthly and annual commitment at a glance
- Cancel with a stored confirmation number, so you have proof
- Distinguishes subscriptions from other recurring payments such as rent, insurance and loans

### Reminders
- Renewals and trial endings surfaced before they cost you
- Built from your actual records, never guesses

### Bank statement import
- Import statements as CSV
- Duplicate protection means importing the same statement twice never creates double entries
- Spot recurring payments and price changes, for example a subscription rising from R99 to R129

### Purchase protection
- Warranty and return deadlines linked to the purchase
- Proof of purchase retrieved in seconds
- Repair and claim records kept with the purchase

### Refunds and claims
- Track money you are owed: refunds, reimbursements, deposits, insurance and warranty claims
- Deadlines, follow-up reminders, supporting documents and outcomes in one record

### Financial document centre
- Payslips, tax certificates, policies, loan agreements and contracts stored securely
- Searchable and categorised

### Household
- Share selected receipts and documents with people you choose
- Assign responsibility for shared bills
- You control exactly who sees what

## Insights you can trust

FinNest's assistant only reports what the records support, and it always says which kind of statement it is making:

| Type | Meaning | Example |
|---|---|---|
| **Confirmed** | Directly from your records | "Your free trial ends tomorrow." |
| **Detected** | A pattern found in your data | "This charge looks monthly, and rose from R99 to R129." |
| **Suggested** | A prompt for you to decide | "You've paid for this for six months. Review it?" |

You always decide. FinNest never cancels, pays or changes anything for you.

## Privacy and security

Financial data deserves a high bar, so these are product rules, not afterthoughts:

- **No bank passwords. Ever.** FinNest never asks for or stores online banking credentials. Future bank connections will use approved, consent-based access only.
- **Your data is yours.** Every record is private to your account, and every request is checked against the signed-in user.
- **Passwords are hashed** with BCrypt, and sessions use signed, expiring tokens.
- **Uploads are verified** by file contents, not just file names, and limited to JPEG, PNG and PDF.
- **Originals are never altered.** What you upload is what you get back.
- **You decide what to store, connect and share.**

## How it works

```
  receipt / PDF / CSV statement
              |
              v
   +----------------------+
   |   Upload + verify    |
   +----------------------+
              |
              v
   +----------------------+      original file
   |  OCR / CSV parsing   | ---> kept untouched
   +----------------------+
              |
              v
   +----------------------+
   |  Connected records   |  receipts, purchases, subscriptions,
   |  (PostgreSQL)        |  transactions, warranties, claims
   +----------------------+
              |
              v
   +----------------------+
   |  Reminders + insights|  confirmed / detected / suggested
   +----------------------+
```

## Tech stack

| Area | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.3, Spring Security, Spring Data JPA |
| Database | PostgreSQL 16, Flyway migrations |
| Authentication | JWT |
| Document processing | Tesseract OCR, Poppler for PDFs |
| File storage | `FileStorage` interface, local disk in development, object storage in production |
| Frontend | React, TypeScript |
| Delivery | Docker, GitHub Actions |

OCR and file storage sit behind interfaces, so either can be replaced without touching the rest of the app.

## Getting started

### Requirements
- Java 21 and Maven
- PostgreSQL 16, or Docker
- Tesseract and Poppler

```
sudo apt install tesseract-ocr poppler-utils -y
```

### 1. Database

Using Docker:
```
docker compose up -d
```

Or a local PostgreSQL:
```
sudo -u postgres psql -c "CREATE USER finnest WITH PASSWORD 'finnest';"
sudo -u postgres psql -c "CREATE DATABASE finnest OWNER finnest;"
```

### 2. Run the API
```
cd backend
mvn spring-boot:run
```

The API starts on `http://localhost:8080`. Flyway creates and updates the database tables automatically.

### 3. Configuration

| Variable | Purpose |
|---|---|
| `JWT_SECRET` | Key used to sign tokens. Set a long random value (32+ characters) in any shared or deployed environment. |

### 4. Try it

```
curl -s -X POST localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"you@example.com","password":"password123","fullName":"You"}'
```

Use the returned token as `Authorization: Bearer <token>` on every other request.

## API reference

All endpoints except `/api/auth/**` require a bearer token.

### Auth
| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/auth/register` | Create an account |
| POST | `/api/auth/login` | Sign in |
| GET | `/api/me` | Current user |

### Receipts
| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/receipts` | Upload a receipt (multipart) |
| GET | `/api/receipts` | List and search (`q`, `category`, `from`, `to`, `page`, `size`) |
| GET | `/api/receipts/{id}` | Receipt details |
| GET | `/api/receipts/{id}/file` | Download the original |
| PUT | `/api/receipts/{id}` | Correct details |
| POST | `/api/receipts/{id}/extract` | Re-run OCR |
| DELETE | `/api/receipts/{id}` | Delete |

### Subscriptions and reminders
| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/subscriptions` | Create a subscription or trial |
| GET | `/api/subscriptions` | List (`status`) |
| GET | `/api/subscriptions/summary` | Monthly and annual totals |
| PUT | `/api/subscriptions/{id}` | Update |
| POST | `/api/subscriptions/{id}/cancel` | Cancel with confirmation number |
| DELETE | `/api/subscriptions/{id}` | Delete |
| GET | `/api/reminders` | Upcoming renewals and trial endings (`days`) |

### Bank statements
| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/bank/imports` | Import a CSV statement (multipart) |
| GET | `/api/bank/imports` | List imports |
| DELETE | `/api/bank/imports/{id}` | Delete an import and its transactions |
| GET | `/api/bank/transactions` | List transactions (`from`, `to`, `limit`) |

## Project structure

```
finnest/
  docker-compose.yml
  backend/
    pom.xml
    src/main/java/com/finnest/
      auth/            registration, login, current user
      security/        JWT service, filter, security config
      user/            user entity and repository
      receipt/         receipt vault: upload, search, correct, download
      ocr/             OCR service and receipt text parser
      storage/         file storage abstraction
      subscription/    subscriptions, trials, summary, reminders
      bank/            CSV statement import and transactions
    src/main/resources/
      application.yml
      db/migration/    Flyway migrations
```

## Design principles

1. **One home.** No need for several disconnected apps.
2. **Connected.** Records link to each other, not sit in silos.
3. **Automated.** Reduce repetitive typing wherever possible.
4. **Prevention.** Help people avoid missed deadlines and forgotten commitments.
5. **Transparent.** Always explain where an insight came from.
6. **Secure and private.** Protect financial information by default.
7. **In your control.** You decide what to store, connect and share.
8. **Practical.** Every feature has to solve a real problem.

## Who it's for

Students, working professionals, couples, families, and anyone who wants clearer control over their financial life. No age group, no finance background needed.

## Author

Built by **Lethabo Sekgobela**, Computer Science student at the University of the Witwatersrand.

- GitHub: [Lethabo809](https://github.com/Lethabo809)
- LinkedIn: [Lethabo Sekgobela](https://www.linkedin.com/in/lethabo-sekgobela-a33281412)
- Portfolio: [lethabo809.github.io/portfolio2](https://lethabo809.github.io/portfolio2/)

---

**FinNest. Nothing slips through.**