# FinNest

**Your money is everywhere. That's costing you.**
FinNest puts it in one place: receipts, subscriptions, reminders and bank statements in one connected app.

> Your entire financial life. One home.

## Status

Work in progress. The backend API for Phase 1 is largely built and tested by hand. The React frontend, deployment and automated tests are not done yet.

## The problem

Financial records are scattered across email receipts, phone galleries, spreadsheets, paper folders, bank apps and calendar reminders. Receipts get lost, trials roll into paid plans, return and warranty deadlines are missed, and nobody knows what they are actually committed to each month.

FinNest brings these into one searchable, connected record.

## What works today

**Accounts and security**
- Register and log in with email and password (BCrypt hashed)
- Stateless JWT authentication
- Every query is scoped to the logged-in user, so records can't be fetched by guessing IDs

**Receipt vault**
- Upload JPEG, PNG or PDF receipts (file type verified from the file contents, not just the extension)
- Original file is always kept and can be downloaded
- Search by retailer, category, filename or receipt text, and filter by date range
- Edit or correct any extracted field, and delete

**OCR extraction**
- Tesseract reads the receipt text (PDFs are converted to an image first)
- A rule-based parser suggests retailer, date, total and category
- Extraction only fills fields you left blank, so your corrections are never overwritten
- If OCR fails the upload still succeeds, with status `FAILED`, and extraction can be re-run

**Subscriptions and reminders**
- Track subscriptions and free trials with billing cycle, renewal date and trial end date
- Cancel with a stored confirmation number
- Monthly and annual commitment summary per currency (trials excluded)
- Reminders for upcoming renewals and trial endings, computed from the records

**Bank statement import**
- Import a CSV statement
- Duplicate protection: re-importing the same statement creates no double rows
- List imports, delete an import, list transactions by date range

## In progress and planned

- Recurring payment detection from imported statements, with price-change flags (in progress)
- React and TypeScript frontend with a landing page
- Manual income and expense records
- Warranty and return deadline tracking, refund and claim tracking, document centre
- Receipt-to-transaction matching, duplicate payment detection
- Household accounts and shared records
- Approved, consent-based bank integrations (FinNest will never ask for or store online banking passwords)
- Automated tests and CI with GitHub Actions
- Deployment

## Tech stack

| Area | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.3, Spring Security, Spring Data JPA |
| Database | PostgreSQL 16, Flyway migrations |
| Auth | JWT (jjwt) |
| OCR | Tesseract, Poppler (`pdftoppm`) |
| Storage | Local disk behind a `FileStorage` interface, so object storage can be swapped in for deployment |
| Frontend | React and TypeScript (planned) |

## Getting started

**Requirements:** Java 21, Maven, PostgreSQL 16 (or Docker), Tesseract and Poppler.

```
sudo apt install tesseract-ocr poppler-utils -y
```

**1. Start the database**

With Docker:
```
docker compose up -d
```

Or install PostgreSQL locally and create the database to match `application.yml`:
```
sudo -u postgres psql -c "CREATE USER finnest WITH PASSWORD 'finnest';"
sudo -u postgres psql -c "CREATE DATABASE finnest OWNER finnest;"
```

**2. Run the API**
```
cd backend
mvn spring-boot:run
```

Flyway creates the tables on first start. The API runs on `http://localhost:8080`.

**3. Configuration**

| Variable | Purpose | Default |
|---|---|---|
| `JWT_SECRET` | Signing key for tokens. Set a long random value outside local development. | insecure dev value |

## API overview

All endpoints except `/api/auth/**` need the header `Authorization: Bearer <token>`.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/auth/register` | Create an account |
| POST | `/api/auth/login` | Get a token |
| GET | `/api/me` | Current user |
| POST | `/api/receipts` | Upload a receipt (multipart) |
| GET | `/api/receipts` | List and search (`q`, `category`, `from`, `to`, `page`, `size`) |
| GET | `/api/receipts/{id}` | Receipt details |
| GET | `/api/receipts/{id}/file` | Download the original file |
| PUT | `/api/receipts/{id}` | Correct details |
| POST | `/api/receipts/{id}/extract` | Re-run OCR |
| DELETE | `/api/receipts/{id}` | Delete |
| POST | `/api/subscriptions` | Create a subscription or trial |
| GET | `/api/subscriptions` | List (`status`) |
| GET | `/api/subscriptions/summary` | Monthly and annual totals |
| PUT | `/api/subscriptions/{id}` | Update |
| POST | `/api/subscriptions/{id}/cancel` | Cancel with confirmation number |
| DELETE | `/api/subscriptions/{id}` | Delete |
| GET | `/api/reminders` | Upcoming renewals and trial endings (`days`) |
| POST | `/api/bank/imports` | Import a CSV statement (multipart) |
| GET | `/api/bank/imports` | List imports |
| DELETE | `/api/bank/imports/{id}` | Delete an import and its transactions |
| GET | `/api/bank/transactions` | List transactions (`from`, `to`, `limit`) |

## Design decisions

- **One connected record.** The goal is for a receipt, its warranty, reminders and any claim to live together, not as separate tools.
- **Facts versus guesses.** Anything the system works out for itself (OCR fields, detected recurring payments) is labelled as extracted or detected, and the user stays in control.
- **Privacy first.** No bank passwords, user-scoped data access, and original documents are never altered.
- **Swappable pieces.** OCR and file storage sit behind interfaces so they can change without touching the rest.

## Project structure

```
finnest/
  docker-compose.yml
  backend/
    src/main/java/com/finnest/
      auth/  security/  user/
      receipt/  ocr/  storage/
      subscription/  bank/
    src/main/resources/db/migration/
```

## Author

Lethabo Sekgobela, Computer Science student at Wits.
GitHub: [Lethabo809](https://github.com/Lethabo809)