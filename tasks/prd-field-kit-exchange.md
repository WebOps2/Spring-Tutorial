# PRD: Field Kit Exchange

> **Status:** Draft v1, written from four rounds of clarifying questions (December 2026).
> **Audience:** The learner building this app (a junior Spring Boot developer), and anyone reviewing the work.
> **How to read this document:** Sections 1–5 describe *what* the product does. Section 6 says *in what order* to build it. Section 7 breaks the work into small user stories. Section 8 keeps **required product behavior** separate from **optional technical choices**.
>
> Rules marked **(proposed)** cover edge cases that came up while writing and were not decided in the Q&A. Each one has a default so work isn't blocked, and each is listed again in Section 10 for you to confirm or change.

---

## 1. Product overview and intended users

### 1.1 What it is

Field Kit Exchange is a community platform where people **lend and borrow equipment** they don't use every day: cameras, tents, guitars, power tools and so on. Lending is **free**. Trust comes from transparent history, through **reliability scores** for both borrowers and lenders, rather than from payments or deposits.

An owner lists an item. A borrower requests it for a range of dates. The owner approves or rejects the request. The system guarantees that **an item is never approved to two people for overlapping dates**. After that, the system tracks the loan from pickup to return, records any damage, puts items into maintenance when needed, manages a waitlist when dates are taken, and emails people when something needs their attention.

### 1.2 Intended users

There is **one kind of account**. Any registered user can both lend and borrow. "Owner" and "borrower" describe a person's relationship to a particular item or reservation; they are not account types.

| Persona | Who they are | What they need |
|---|---|---|
| **Visitor** | Not logged in | Browse and search listings to decide whether to join |
| **Borrower** | A logged-in user requesting someone else's item | Find available gear, request dates, know where they stand, get reminders |
| **Owner (lender)** | A logged-in user who listed an item | Control who borrows their gear and when, record its condition, block time for repairs |
| **Admin** | A user with the `ADMIN` role | Keep the community safe: suspend bad actors, archive bad listings, see both sides of a damage report |

An admin **cannot** approve or reject reservations on an owner's behalf.

### 1.3 Shape of the system

- A **Spring Boot REST API**, which is the main learning focus.
- A **separate frontend** (React + TypeScript + Vite) that uses the API. During development, the Vite dev server **proxies** `/api` calls to Spring Boot.
- **PostgreSQL** stores all data. **Local disk storage** comes first for photos, then MinIO or S3. Emails are sent in the background.
- It is a **new standalone project**, `field-kit-exchange/`, next to `demo/` and `jpa-practice/`. Those two projects stay as reference material.

---

## 2. Goals and success criteria

### 2.1 Product goals

- G1: A borrower can go from finding an item to having an approved reservation without contacting the owner outside the app.
- G2: An item is **never** approved to two people for overlapping dates, even when two approvals arrive at the same moment.
- G3: Both parties have a clear record of an item's condition at pickup and return.
- G4: Reliability is visible and earned, so owners can make informed approval decisions.
- G5: Nobody misses an important event (approval, waitlist promotion, overdue item) because they weren't watching the app.

### 2.2 Learning goals

- L1: Practice a layered Spring Boot structure (controller → service → repository) with DTOs, validation and consistent error handling. This builds on what you did in `demo` and `jpa-practice`.
- L2: Evolve a real PostgreSQL schema through Flyway migrations, never through `ddl-auto`.
- L3: Implement and **test** a state machine, date-overlap queries and concurrency control.
- L4: Secure an API at both the **endpoint** level and the **resource** level with Spring Security.
- L5: Handle file uploads, scheduled jobs and background email safely.

### 2.3 Success criteria (verifiable)

- SC-1: Every business rule in Section 5 has **at least one automated test** that names the rule it checks, for example `approve_rejectsWhenOverlappingApprovedReservationExists`.
- SC-2: A concurrency test starts **10 threads** that approve 10 different overlapping requests for the same item at the same time. Exactly **1** approval succeeds and **9** return 409. The test passes 20 runs in a row.
- SC-3: The **v1 demo scenario** works end to end in the browser: register two users → A lists a tent → B finds it with a search filter → B requests dates → A approves → A records pickup → A records return → A completes the inspection.
- SC-4: `./mvnw verify` passes on a clean checkout with only Docker installed. Testcontainers starts PostgreSQL.
- SC-5: The schema is created entirely by Flyway, and the app starts with `spring.jpa.hibernate.ddl-auto=validate`.
- SC-6: No API response ever contains a password hash, and no response shows a user's email address to someone who isn't allowed to see it. Tests check both.

---

## 3. Main user journeys

### J1: Join and list an item (owner)
1. The visitor registers with an email address, a display name and a password, then logs in.
2. They create a listing: title, description, category, condition, city, postal code, and optional loan limits.
3. *(Milestone 6 onward)* They upload up to 8 photos and choose a cover photo.
4. The listing appears in search results right away.

### J2: Find and request an item (borrower)
1. The borrower searches by keyword, category, condition, location and "available from X to Y".
2. They open a listing and see its photos, its condition, the owner's lender score, and which dates are already booked.
3. They request a date range. The system checks the rules (Section 5.3) and creates a **REQUESTED** reservation.
4. If the dates conflict with an approved loan, the system refuses the request and offers to **join the waitlist** for those dates.

### J3: Decide on a request (owner)
1. The owner sees their incoming requests together with each borrower's **borrower score**.
2. They **approve** one, optionally adding a pickup note such as an address or instructions, or they **reject** it with an optional reason.
3. When the owner approves, the system automatically rejects every other pending request with overlapping dates. Both parties can now see each other's email address.
4. If the owner does nothing for 48 hours, or the start date arrives first, the request **EXPIRES**.

### J4: Loan lifecycle
1. On the start date (or the day after), the owner records **pickup**, with an optional condition note and photos. The borrower can add their own note and photos to record any damage that was already there.
2. If the loan isn't returned by the end date, it is shown as **overdue** and reminders go out.
3. The owner records **return** (condition note and photos).
4. The owner inspects the item and either **completes** the loan or files a **damage report**. The borrower can reply to a damage report once.
5. Reliability scores update automatically, because they are calculated from this history.

### J5: Cancellation and waitlist promotion
1. A borrower with an approved reservation cancels it.
2. The system checks the waitlist for that item in the order people joined. It finds the first entry whose dates are now completely free and turns it into a new **REQUESTED** reservation.
3. The promoted borrower and the owner are notified, and the owner approves or rejects as usual.

### J6: Maintenance
1. An owner notices that the item needs repair and puts it **into maintenance** until an expected date.
2. If approved reservations fall inside that window, the request fails with 409 and lists them. The owner cancels them first, with a reason, then tries again.
3. Nobody can request dates inside the maintenance window. The owner moves the item back to ACTIVE when it's fixed.

### J7: Admin moderation
1. The admin suspends a user. That user can no longer log in, and their pending requests and waitlist entries are cancelled.
2. The admin archives an inappropriate listing (the same rules as an owner archiving it).
3. The admin views a damage report together with the borrower's response.

---

## 4. Functional requirements

Requirement IDs (FR-x) are referenced from the user stories in Section 7.

### 4.1 Accounts and authentication
- **FR-1:** Visitors can register with an email address (unique regardless of case), a display name (2–50 characters) and a password (at least 10 characters). Passwords are stored **only as BCrypt hashes**.
- **FR-2:** Users can log in and log out. A logged-in user can fetch their own profile (`GET /api/v1/me`).
- **FR-3:** Accounts have a role, `USER` or `ADMIN`, and a status, `ACTIVE` or `SUSPENDED`. Suspended users cannot log in.
- **FR-4:** Users can turn **reminder emails** on and off. Reminders are on by default.

### 4.2 Equipment listings
- **FR-5:** Logged-in users can create a listing with: title (3–100 characters), description (up to 2000), category, condition (`NEW`, `LIKE_NEW`, `GOOD`, `FAIR`, `WORN`), city, postal code, and the optional loan limits `minLoanDays`, `maxLoanDays` and `maxAdvanceDays`.
- **FR-6:** The user who creates a listing is its **owner**, permanently. Ownership cannot be transferred.
- **FR-7:** Only the owner can edit a listing. Editing loan limits **does not** affect existing reservations.
- **FR-8:** A listing's status is `ACTIVE`, `IN_MAINTENANCE` or `ARCHIVED`. Nothing is ever hard-deleted.
- **FR-9:** Categories are a fixed list seeded by a Flyway migration: Cameras & Photo, Camping & Outdoor, Musical Instruments, Tools & DIY, Sports, Other.
- **FR-10:** Anyone can fetch a listing's **booked ranges**: the date ranges of its APPROVED and PICKED_UP reservations, plus any maintenance window. Borrower identities are **not** included.

### 4.3 Search, filtering and pagination
- **FR-11:** Anyone can search **ACTIVE** listings. Filters: keyword (case-insensitive, matched against title and description), category, minimum condition, city (case-insensitive exact match), postal-code prefix, and `availableFrom` with `availableTo`. All filters are optional and are combined with AND.
- **FR-12:** The availability filter excludes items that have a blocking reservation (Section 5.2) or a maintenance window overlapping the requested range.
- **FR-13:** Results are paginated with `page` (counting from 0) and `size` (default 20, maximum 50). Each response includes `content`, `page`, `size`, `totalElements` and `totalPages`.
- **FR-14:** Results can be sorted by `newest` (the default), `title` or `lenderScore`. Any other sort value returns 400.

### 4.4 Reservations
- **FR-15:** A logged-in user can request a reservation for a date range on someone else's ACTIVE listing (the rules are in Section 5.3).
- **FR-16:** The owner can approve or reject a REQUESTED reservation. Approval can include a pickup note (up to 500 characters). Rejection can include a reason (up to 500 characters).
- **FR-17:** When a reservation is approved, the system automatically rejects every overlapping REQUESTED reservation for the same item with the reason `DATES_TAKEN`.
- **FR-18:** Borrowers can list their own reservations, and owners can list reservations for their items. Both lists can be filtered by status and are paginated.
- **FR-19:** Reservation state changes follow the state machine in Section 5.1 exactly. Any other change returns 409.
- **FR-20:** Each reservation response includes a calculated `overdue` flag and `daysOverdue`.

### 4.5 Loan lifecycle, damage and maintenance
- **FR-21:** The owner records pickup and return. Each can include a condition note (up to 1000 characters) and, from Milestone 6, photos.
- **FR-22:** The borrower can add **one** pickup note of their own (up to 1000 characters), plus photos, while the reservation is PICKED_UP.
- **FR-23:** While a reservation is RETURNED, the owner either completes it or files **one** damage report (severity `MINOR` or `MAJOR`, a description and photos). Either action moves the reservation to COMPLETED.
- **FR-24:** The borrower can add **one** written response to a damage report.
- **FR-25:** The owner can put an item into maintenance with an `expectedUntil` date, extend that date, or end maintenance.

### 4.6 Cancellation and waitlist
- **FR-26:** Borrowers and owners can cancel reservations under the rules in Section 5.5.
- **FR-27:** A borrower whose request conflicts with a blocking reservation can join that item's waitlist for those dates, and can leave it again.
- **FR-28:** The waitlist is promoted automatically when a blocking reservation is cancelled or marked NO_SHOW (Section 5.6).

### 4.7 Reliability scores
- **FR-29:** Every user has a calculated **borrower score** and **lender score** (0–100), each with a `New` label when there isn't enough history yet (Section 5.7).
- **FR-30:** Scores appear on public user profiles, on listings (lender score) and on incoming requests (borrower score).

### 4.8 Photos
- **FR-31:** Owners can upload listing photos and choose one as the cover. Both parties can attach photos to pickup, return and damage records (Section 5.8).
- **FR-32:** Photos are served only to people allowed to see them.

### 4.9 Notifications and background jobs
- **FR-33:** The system sends the emails listed in Section 5.9, **after** the change that triggered them has been saved, without slowing down the API request.
- **FR-34:** A daily job expires requests, marks no-shows, expires waitlist entries and sends reminders. Each reminder is sent **at most once**.

### 4.10 Administration
- **FR-35:** Admins can suspend and unsuspend users, archive any listing, and view any reservation, damage report or loan photo.

---

## 5. Business rules and edge cases

### 5.1 Reservation state machine

```
REQUESTED ──approve──▶ APPROVED ──pickup──▶ PICKED_UP ──return──▶ RETURNED ──complete / damage report──▶ COMPLETED
    │                     │
    ├─reject──────▶ REJECTED        ├─cancel (borrower or owner)──▶ CANCELLED
    ├─cancel──────▶ CANCELLED       └─no pickup in time (job)─────▶ NO_SHOW
    └─48h or start date (job)──▶ EXPIRED
```

| From | To | Who | Condition |
|---|---|---|---|
| REQUESTED | APPROVED | Owner | No blocking overlap; borrower under the loan limit; today < startDate |
| REQUESTED | REJECTED | Owner, or the system (auto-reject) | Any time while REQUESTED |
| REQUESTED | CANCELLED | Borrower, or the system (suspension or archive) | Any time while REQUESTED |
| REQUESTED | EXPIRED | System (daily job) | 48 hours since `createdAt`, **or** today ≥ startDate |
| APPROVED | PICKED_UP | Owner | Within the pickup window (Section 5.4) |
| APPROVED | CANCELLED | Borrower or owner | Before pickup (Section 5.5) |
| APPROVED | NO_SHOW | System (daily job) | The pickup window has passed |
| PICKED_UP | RETURNED | Owner | Any day on or after the pickup date |
| RETURNED | COMPLETED | Owner, or the system **(proposed)** | Inspection OK or damage report filed; auto-completes with no damage after 7 days **(proposed)** |

- **Terminal states:** REJECTED, CANCELLED, EXPIRED, NO_SHOW and COMPLETED. Nothing changes them afterwards.
- **Overdue** is **not** a state. A loan is overdue when status = PICKED_UP **and** today > endDate, and `daysOverdue = today − endDate`.
- Every state change records **who** made it and **when**. Keeping a full history table is optional (Section 8).

### 5.2 Dates and overlap

- Reservation dates are **whole days** (`LocalDate`). Both `startDate` and `endDate` are **inclusive**: a loan from 10 to 12 Mar occupies 10, 11 and 12 Mar. Loan length = `endDate − startDate + 1` days.
- "Today" is calculated in one **app-wide timezone**, set in configuration (`app.timezone`; the value is an open question).
- **Overlap rule:** ranges A and B overlap when `A.start <= B.end AND A.end >= B.start`.
  - Example: an existing loan from 10 to 12 Mar conflicts with a request for 12 to 14 Mar (both include 12 Mar). It does **not** conflict with 13 to 15 Mar.
  - Same-day handover is **not** allowed.
- **Blocking statuses:** only **APPROVED** and **PICKED_UP** block dates. REQUESTED does **not** block, so several people may request overlapping dates.
- A **maintenance window** blocks the dates from today through `expectedUntil` (inclusive).

### 5.3 Rules for requesting a reservation

A request is refused when any of these is true. The status code is in brackets.

1. The listing does not exist or is ARCHIVED [404].
2. The requester owns the listing [403].
3. `endDate < startDate` [400].
4. `startDate` is today or earlier. The earliest allowed start is **tomorrow** [400].
5. Loan length is outside the listing's `minLoanDays`–`maxLoanDays` range [400].
6. `startDate > today + maxAdvanceDays` [400].
7. The range overlaps a maintenance window [409].
8. The range overlaps a **blocking** reservation [409]. The response includes `"waitlistAvailable": true`.
9. The requester already has a REQUESTED reservation for the same listing with overlapping dates [409].
10. The requester is SUSPENDED [403]. In practice they can't log in, but the service still checks.

**Loan limits:**
- Listing defaults when the owner leaves them out: `minLoanDays = 1`, `maxLoanDays = 14`, `maxAdvanceDays = 90`.
- Hard caps that no owner can exceed: `maxLoanDays ≤ 30`, `maxAdvanceDays ≤ 180`. Also `1 ≤ minLoanDays ≤ maxLoanDays`. Creating or updating a listing that breaks these returns 400.
- **App-wide rule:** a borrower may have at most **3** reservations that are APPROVED or PICKED_UP at the same time. This is checked **at approval** (requests don't count toward it). Approving a fourth returns 409.

### 5.4 Approval, pickup, return and inspection

- **Approval** must be impossible to double-book: the overlap check and the status change happen inside **one transaction that holds a lock on the item** (Section 8).
- Approval is allowed only while today < startDate. On the start date itself, the request has already expired.
- **Pickup window:** from `startDate` through `min(startDate + 1, endDate)`. Recording pickup outside the window returns 409. When the window has passed without a pickup, the daily job marks the reservation **NO_SHOW**.
- **Return** can be recorded any day from the pickup date onward. Returning early is allowed. `lateDays = max(0, returnDate − endDate)`, and a return on `endDate` is on time.
- **Inspection:** while RETURNED, the owner either completes the loan with no damage or files a damage report. A damage report also completes the reservation.
- **Damage report:** at most one per reservation; severity is MINOR or MAJOR. The borrower can add one response of up to 1000 characters. There is no dispute workflow, but admins can see both sides.
- **MAJOR damage** automatically puts the item into IN_MAINTENANCE with **no** `expectedUntil` date, which blocks every future request until the owner sets a date or ends maintenance. Existing APPROVED reservations **are kept**, and the response lists them so the owner can decide what to do **(proposed: see Section 10, Q3)**.
- **Overdue loan blocking the next borrower (proposed):** if, on the next reservation's start date, the item is still PICKED_UP by someone else, the next borrower may cancel **without** a late-cancellation penalty, and that reservation is never marked NO_SHOW.

### 5.5 Cancellation

| Who | From status | Allowed? | Reliability effect |
|---|---|---|---|
| Borrower | REQUESTED | Always | None |
| Borrower | APPROVED | Before pickup | **Late cancellation** if today ≥ startDate − 1 (i.e. less than about 24 hours' notice) |
| Owner | APPROVED | Before pickup. A **reason is required** | Lender −10, or −15 if today ≥ startDate − 1 |
| Anyone | PICKED_UP or later | **Never** (409). The loan ends with a return | n/a |

- An owner turning down a REQUESTED reservation is a **rejection**, not a cancellation, and has no effect on reliability.
- The reservation records `cancelledBy`, `cancelledAt`, `cancellationReason` and `lateCancellation`, so scores can be calculated later.

### 5.6 Waitlist

- A borrower may join an item's waitlist **only** when their request was refused because of rule 5.3-8 (overlap with a blocking reservation). The waitlist dates must still pass rules 5.3-1 to 5.3-6.
- Each borrower can have at most **one active waitlist entry per item** [409 otherwise].
- **Triggers:** an APPROVED reservation becomes CANCELLED or NO_SHOW.
- **Promotion:** look at the item's ACTIVE waitlist entries in order of `joinedAt` (oldest first). Find the **first** entry whose range has no blocking overlap and no maintenance overlap. Create a new REQUESTED reservation for it, with its own 48-hour expiry, and mark the entry `PROMOTED`. Notify the borrower and the owner.
- Promotion happens **inside the same transaction** as the cancellation or no-show, so a failed promotion rolls back the whole change.
- An entry **expires** once today ≥ its startDate. Entries are **cancelled** when the borrower leaves the waitlist, the listing is archived, or the borrower is suspended.
- Owners can see the size of their item's waitlist but cannot edit it.

### 5.7 Reliability scores

Scores are **calculated whenever they are read**, from reservation history. They are not stored. Each score is clamped to the range 0–100.

**Borrower score** (starts at 100):

| Event | Change |
|---|---|
| COMPLETED, returned on time, no damage report | +2 |
| Late return | −5 per late day, at most −20 per loan |
| NO_SHOW | −15 |
| Late cancellation by the borrower | −5 |
| MINOR damage report | −5 |
| MAJOR damage report | −20 |

The label is "New" while the borrower has fewer than **3** finished loans (COMPLETED + NO_SHOW).

**Lender score** (starts at 100):

| Event | Change |
|---|---|
| A loan of their item reaches COMPLETED | +1 |
| Owner cancels an APPROVED reservation | −10 (−15 if today ≥ startDate − 1) |
| A request for their item EXPIRES without an answer | −3 |

The label is "New" while fewer than **3** loans of their items have reached COMPLETED.

Worked example: a borrower with 4 on-time completed loans (+8 → clamped to 100), then one returned 2 days late (−10 → 90), then one NO_SHOW (−15 → 75), ends with a **borrower score of 75**.

> Order matters because of clamping: apply events oldest first, and clamp after **each** one.

### 5.8 Photos

- **Allowed types:** JPEG, PNG and WebP. Check the file's **actual content**, not just the extension or the `Content-Type` header. Maximum **5 MB** per file. Anything else returns 400; a file over the limit returns 413.
- **Listing photos:** at most 8 per listing. Only the owner can add or remove them, and the owner chooses one as the cover. The first upload becomes the cover by default. Deleting the cover makes the oldest remaining photo the cover. Listing photos are **public**.
- **Loan photos** belong to a pickup, return or damage record. At most 6 per record per person. Only that reservation's owner and borrower (and admins) can view them. They **cannot be deleted**, because they are evidence.
- Stored files get a **generated name** (a UUID). The original filename is kept only as metadata and is never used as a path.

### 5.9 Notifications

| Event | To | Can be switched off? |
|---|---|---|
| New request | Owner | No |
| Approved / rejected / auto-rejected | Borrower | No |
| Cancelled by the other party | The other party | No |
| Request expired | Borrower | No |
| Waitlist promoted | Borrower and owner | No |
| Damage report filed | Borrower | No |
| Pickup reminder (the day before startDate) | Borrower | Yes |
| Return reminder (the day before endDate) | Borrower | Yes |
| Overdue on days 1, 3 and 7 | Borrower | Yes **(see Section 10, Q5)** |
| Overdue on day 1 | Owner | Yes |

- Each reminder is recorded as `(reservationId, notificationType)` in a table with a **unique constraint**, so running the job twice never sends a duplicate.
- An email is sent **only if the change that triggered it was committed**. A rolled-back approval never sends "approved!".
- If sending fails, the API request has still succeeded. The failure is logged, and retrying is a later milestone.

### 5.10 Permissions and visibility

| Resource / action | Visitor | Any logged-in user | Owner of the item | Borrower on the reservation | Admin |
|---|---|---|---|---|---|
| Search and view ACTIVE listings, listing photos, booked ranges | ✅ | ✅ | ✅ | ✅ | ✅ |
| View a public profile (display name, scores) | ✅ | ✅ | ✅ | ✅ | ✅ |
| Create a listing | ❌ 401 | ✅ | | | ✅ |
| Edit a listing, photos or maintenance; archive it | ❌ 401 | ❌ 403 | ✅ | | archive only |
| Request a reservation or join the waitlist | ❌ 401 | ✅ (not their own item) | ❌ 403 | | ✅ |
| View a reservation | ❌ 401 | ❌ 404 | ✅ | ✅ | ✅ |
| Approve, reject, record pickup or return, complete, file damage | | | ✅ | ❌ | ❌ |
| Cancel a reservation | | | ✅ (APPROVED only) | ✅ | ❌ |
| Add a borrower pickup note or damage response | | | ❌ | ✅ | ❌ |
| See the other party's email address and the pickup note | | | from APPROVED onward | from APPROVED onward | ✅ |
| View loan photos | | | ✅ | ✅ | ✅ |
| Suspend or unsuspend users | | | | | ✅ |

- **Email addresses are never public.** They appear only to the two parties on a reservation that has reached APPROVED (or a later status), and to admins.
- Return **404 rather than 403** for reservations the user isn't part of, so the API doesn't reveal that the reservation exists. Return **403** when the resource is public but the action belongs to someone else, for example editing another user's listing.
- Admins cannot be suspended by other admins **(proposed)**.

### 5.11 Archiving and suspension

- **Archiving a listing** (by the owner or an admin) returns 409 while it has any APPROVED or PICKED_UP reservation, and the response lists them. Otherwise it automatically rejects REQUESTED reservations (reason `LISTING_ARCHIVED`) and cancels waitlist entries. An archived listing disappears from search, but a direct `GET` still shows it, with status ARCHIVED, so links from old reservations keep working. It cannot be un-archived **(proposed)**.
- **Suspending a user** blocks their login, cancels their REQUESTED reservations and waitlist entries, and leaves their APPROVED and PICKED_UP loans alone so the handover can still finish. Their ACTIVE listings stay visible **(proposed; see Section 10, Q8)**.

### 5.12 Maintenance

- An owner can start maintenance on an ACTIVE item, with `expectedUntil` ≥ today.
  - It is refused with 409 if the item is currently PICKED_UP.
  - It is refused with 409, listing the conflicts, if any APPROVED reservation has `startDate ≤ expectedUntil`.
- **Extending** `expectedUntil` runs the same conflict check.
- While the item is IN_MAINTENANCE, requests for dates **after** `expectedUntil` are allowed. Requests overlapping the window are not. Search results with an availability filter leave the item out only when the window overlaps the requested range. Without an availability filter, IN_MAINTENANCE items are hidden from search.
- **Ending maintenance** sets the status back to ACTIVE and clears `expectedUntil`. It never happens automatically when the date passes.

### 5.13 Error format

Every error returns a JSON body in the same shape, for example:
```json
{ "status": 409, "code": "RESERVATION_OVERLAP", "message": "These dates overlap an approved reservation.", "details": { "waitlistAvailable": true } }
```
The `code` values are stable, so the frontend can rely on them instead of the message text. Use 400 for validation errors, 401 when not logged in, 403 when not allowed, 404 when not found or not visible, 409 when a business rule or state blocks the action, and 413 for a file that's too large.

---

## 6. Initial usable version and later milestones

Each milestone ends with something you can demo. **The frontend trails one milestone behind:** while you build the API for milestone *N*, build the screens for milestone *N − 1*. Roadmap technologies are brought in when a feature needs them, not all at once.

| # | Milestone | Product result | New things you learn |
|---|---|---|---|
| **M0** | Foundations | The app starts against PostgreSQL and the schema is managed by Flyway | Docker Compose, Flyway, profiles, `Clock` |
| **M1** | Listings | Users (seeded for now) can create, edit, view and archive listings | Entities, relationships, a temporary "current user" |
| **M2** | Reservations | Request, approve, reject and cancel, with no double booking | State machine, overlap queries, transactions, locking, Testcontainers |
| **M3** | Accounts & security | Real registration and login, with every permission enforced | Spring Security, BCrypt, sessions, CSRF, resource-level authorization |
| **M4** | Search | Filtered, sorted, paginated search with availability | Dynamic queries (Specifications), `Page<T>` |
| **M5** | Loan lifecycle | Pickup, return, overdue, inspection, damage, maintenance, expiry and no-show | `@Scheduled`, testing time-based rules |
| ⭐ | **v1: Initial usable version = M0–M5 + frontend for M1–M5** | The SC-3 demo scenario works in the browser | |
| **M6** | Photos | Listing and loan photos | `MultipartFile`, content validation, a storage abstraction |
| **M7** | Waitlist & reliability | Waitlist promotion; borrower and lender scores | Event-driven logic inside a transaction, calculated read models |
| **M8** | Notifications | Background emails and reminders that are never duplicated | `@TransactionalEventListener`, `@Async`, Mailpit, idempotency |
| **M9** | Hardening & deployment | A database-level double-booking guard; the whole stack runs in Docker | Exclusion constraints, Dockerfile, Actuator |
| **S** | Stretch goals (pick any) | See below | |

**Stretch goals (in no particular order):**
- S1: MinIO or S3 storage with pre-signed URLs, plus thumbnails.
- S2: RabbitMQ for emails, with retries and a dead-letter queue.
- S3: ShedLock so several app instances can run safely.
- S4: Email verification and password reset.
- S5: JWT authentication.
- S6: Distance search ("within X km") using latitude and longitude.
- S7: Owner-set buffer days between loans.
- S8: An admin screen for managing categories.
- S9: A full reservation status history with a timeline view.

---

## 7. User stories

Conventions:
- "Tests pass" means `./mvnw test` (or `./mvnw verify` once Testcontainers is in use) passes.
- Frontend stories (F-xx) are checked **manually in the browser** against the listed criteria.
- Each story should fit in one focused session. If a story grows past that, split it.

### M0: Foundations

#### US-001: Create the project skeleton
**Description:** As the developer, I want a clean Spring Boot project so that Field Kit Exchange doesn't inherit sandbox code.

**Acceptance Criteria:**
- [ ] The `field-kit-exchange/` folder exists next to `demo/`, using Java 21 and the same Spring Boot version as `jpa-practice`.
- [ ] Dependencies: web MVC, validation, data JPA, PostgreSQL driver, Flyway, and the test starters.
- [ ] Package layout follows your existing style (`controller`, `service`, `repository`, `domain`, `domain/dto`, `mapper`, `exception`).
- [ ] `./mvnw test` passes (with the context-loads test).

#### US-002: Run PostgreSQL and Flyway
**Description:** As the developer, I want the schema to be created only by migrations so that every environment ends up with the same database.

**Acceptance Criteria:**
- [ ] `compose.yaml` starts PostgreSQL with a named volume.
- [ ] `V1__init.sql` exists, even if it is nearly empty.
- [ ] `spring.jpa.hibernate.ddl-auto=validate` is set.
- [ ] The app starts, and the `flyway_schema_history` table shows V1 applied.

#### US-003: Consistent error responses
**Description:** As a frontend developer, I want every error in one JSON shape so that I can handle errors in one place.

**Acceptance Criteria:**
- [ ] A `@RestControllerAdvice` returns `{status, code, message, details}` for validation errors (400), not found (404) and business-rule conflicts (409).
- [ ] A `@WebMvcTest` checks the JSON shape for each of the three cases.

#### US-004: An injectable clock and app timezone
**Description:** As the developer, I want "today" to come from one configurable place so that I can test date rules by fixing the date.

**Acceptance Criteria:**
- [ ] A `Clock` bean uses the zone from `app.timezone`.
- [ ] Every service that needs today's date uses `LocalDate.now(clock)`.
- [ ] A unit test builds a service with `Clock.fixed(...)` and checks that it sees the fixed date.

### M1: Listings

#### US-005: Users table with seeded development users
**Description:** As the developer, I want a few users in the database so that I can build listings before login exists.

**Acceptance Criteria:**
- [ ] A migration creates `users` (id, email unique regardless of case, display_name, role, status, reminder_emails_enabled, created_at).
- [ ] A **dev-profile-only** seed creates `alice` (USER), `bob` (USER) and `admin` (ADMIN).
- [ ] `GET /api/v1/users/{id}` returns id, displayName and createdAt, **never** the email address.

#### US-006: A temporary "current user"
**Description:** As the developer, I want to pretend to be a user until M3 so that ownership logic can be built now.

**Acceptance Criteria:**
- [ ] A `CurrentUserProvider` interface exists. The dev implementation reads an `X-Dev-User-Id` header.
- [ ] Services ask the provider for the current user; they never read the header themselves.
- [ ] A missing or unknown header returns 401.
- [ ] A comment marks it as temporary, to be replaced in US-026.

#### US-007: Categories
**Description:** As a user, I want a fixed list of categories so that listings are easy to browse.

**Acceptance Criteria:**
- [ ] A migration creates `categories` and inserts the 6 categories from FR-9.
- [ ] `GET /api/v1/categories` returns all 6, sorted by name.

#### US-008: Create a listing
**Description:** As an owner, I want to list an item so that others can borrow it. (FR-5, FR-6)

**Acceptance Criteria:**
- [ ] `POST /api/v1/equipment` returns 201 with the new listing; its owner is the current user and its status is ACTIVE.
- [ ] Loan limits that are left out get the defaults 1, 14 and 90.
- [ ] Each invalid field returns 400 with a clear message: blank title, an unknown category id, an invalid condition, `minLoanDays > maxLoanDays`, `maxLoanDays > 30`, `maxAdvanceDays > 180`.
- [ ] Controller tests cover the success case and at least 3 validation failures.

#### US-009: View listings
**Description:** As anyone, I want to see a listing's details, and as an owner, I want to see my own listings.

**Acceptance Criteria:**
- [ ] `GET /api/v1/equipment/{id}` returns the listing with the owner's id and display name; a missing id returns 404.
- [ ] `GET /api/v1/me/equipment` returns the current user's listings in any status, paginated.

#### US-010: Edit a listing
**Description:** As an owner, I want to update my listing so that it stays accurate. (FR-7)

**Acceptance Criteria:**
- [ ] `PUT /api/v1/equipment/{id}` updates the fields and applies the same validation as creation.
- [ ] A non-owner gets 403; editing an ARCHIVED listing returns 409.
- [ ] A test proves that the owner of a listing cannot be changed through this endpoint.

#### US-011: Archive a listing (basic version)
**Description:** As an owner, I want to take a listing down without losing its history. (FR-8)

**Acceptance Criteria:**
- [ ] `POST /api/v1/equipment/{id}/archive` sets the status to ARCHIVED; a non-owner gets 403.
- [ ] A row is never deleted.
- [ ] *(The reservation-related rules are added in US-022.)*

#### F-01 (built during M2): Listing screens
- [ ] Pages for: my listings, create listing, edit listing, and listing detail.
- [ ] Field errors from the API's 400 responses appear next to the matching inputs.
- [ ] A dev-only "switch user" dropdown sets the `X-Dev-User-Id` header.

### M2: Reservations

#### US-012: Reservation table and status enum
**Description:** As the developer, I want reservations stored with dates and a status so that I can build the workflow.

**Acceptance Criteria:**
- [ ] A migration creates `reservations` (id, equipment_id, borrower_id, start_date, end_date, status, pickup_note, rejection_reason, cancelled_by, cancellation_reason, late_cancellation, created_at, decided_at, picked_up_at, returned_at, completed_at), with foreign keys.
- [ ] A database check constraint enforces `end_date >= start_date`.
- [ ] There is an index on `(equipment_id, status)`.

#### US-013: Overlap query
**Description:** As the developer, I want one repository method that finds blocking overlaps so that all the rules share the same logic. (Section 5.2)

**Acceptance Criteria:**
- [ ] The repository method returns APPROVED and PICKED_UP reservations for an item that overlap a given range.
- [ ] A **Testcontainers** repository test with an existing range of 10–12 Mar checks these cases: 12–14 overlaps, 8–10 overlaps, 11–11 overlaps, 9–13 overlaps, 13–15 does **not**, 5–9 does **not**, and a REQUESTED reservation on 10–12 does **not** block.

#### US-014: Request a reservation
**Description:** As a borrower, I want to request dates so that the owner can lend me the item. (FR-15, Section 5.3)

**Acceptance Criteria:**
- [ ] `POST /api/v1/equipment/{id}/reservations` with `{startDate, endDate}` returns 201 with status REQUESTED.
- [ ] Each of rules 5.3-1 to 5.3-9 has a test that checks its status code and error `code`.
- [ ] An overlap conflict returns `details.waitlistAvailable = true`.

#### US-015: List reservations
**Description:** As a borrower or an owner, I want to see my reservations so that I know what's pending. (FR-18)

**Acceptance Criteria:**
- [ ] `GET /api/v1/me/reservations?status=` returns the current user's reservations as a borrower.
- [ ] `GET /api/v1/me/incoming-reservations?status=&equipmentId=` returns reservations for items the user owns.
- [ ] `GET /api/v1/reservations/{id}` returns 404 to anyone who is neither the owner nor the borrower.
- [ ] Each reservation in a response includes `overdue` and `daysOverdue` (FR-20).

#### US-016: Approve a request
**Description:** As an owner, I want to approve a request so that the borrower knows they have the item. (FR-16, FR-17)

**Acceptance Criteria:**
- [ ] `POST /api/v1/reservations/{id}/approve` with an optional `pickupNote` moves the reservation to APPROVED and sets `decidedAt`.
- [ ] Every overlapping REQUESTED reservation for that item becomes REJECTED with the reason `DATES_TAKEN`, in the same transaction.
- [ ] Each of these returns 409: the reservation isn't REQUESTED; today ≥ startDate; there is a blocking overlap; the borrower already has 3 APPROVED or PICKED_UP reservations.
- [ ] A non-owner gets 403 (or 404 if they can't see the reservation).

#### US-017: Reject a request
**Description:** As an owner, I want to decline a request.

**Acceptance Criteria:**
- [ ] `POST /api/v1/reservations/{id}/reject` with an optional `reason` moves it to REJECTED; it returns 409 unless the reservation is REQUESTED.

#### US-018: Borrower cancels
**Description:** As a borrower, I want to cancel when my plans change. (Section 5.5)

**Acceptance Criteria:**
- [ ] `POST /api/v1/reservations/{id}/cancel` by the borrower works on REQUESTED and APPROVED reservations.
- [ ] `lateCancellation = true` exactly when the status was APPROVED and today ≥ startDate − 1. A test with a fixed clock checks both sides of that boundary.
- [ ] It returns 409 for PICKED_UP or any later status.

#### US-019: Owner cancels
**Description:** As an owner, I want to cancel an approved loan when I genuinely can't lend the item.

**Acceptance Criteria:**
- [ ] The same endpoint, called by the owner, works only on APPROVED reservations and **requires** a `reason` (400 without one).
- [ ] `cancelledBy` records the owner.

#### US-020: Concurrent approvals never double-book
**Description:** As the platform, I need approvals to be safe at the same moment so that G2 holds. (SC-2)

**Acceptance Criteria:**
- [ ] The approval flow locks the equipment row (Section 8, T-6) before checking for overlaps.
- [ ] A Testcontainers test starts 10 threads that each approve a different REQUESTED reservation, all overlapping. Afterwards exactly 1 reservation is APPROVED, and the other 9 calls failed with the overlap conflict or found their reservation already auto-rejected.
- [ ] The test passes 20 runs in a row.

#### US-021: Booked ranges for a listing
**Description:** As a borrower, I want to see which dates are taken before I request. (FR-10)

**Acceptance Criteria:**
- [ ] `GET /api/v1/equipment/{id}/booked-ranges` returns `[{startDate, endDate, type: RESERVATION|MAINTENANCE}]` for blocking reservations that end today or later.
- [ ] The response contains no borrower ids or names.

#### US-022: Archive rules that involve reservations
**Description:** As an owner, I can't archive an item someone is counting on. (Section 5.11)

**Acceptance Criteria:**
- [ ] Archiving with any APPROVED or PICKED_UP reservation returns 409 and lists those reservation ids.
- [ ] Otherwise, REQUESTED reservations become REJECTED with the reason `LISTING_ARCHIVED`.

#### F-02 (built during M3): Reservation screens
- [ ] The listing detail page shows the booked ranges and a date-range request form. API errors (for example overlap or too long) appear in the form.
- [ ] A "My reservations" page lists the borrower's reservations with their status and a cancel button where cancelling is allowed.
- [ ] An "Incoming requests" page lets the owner approve (with a pickup note) or reject.

### M3: Accounts and security

#### US-023: Register
**Description:** As a visitor, I want to create an account. (FR-1)

**Acceptance Criteria:**
- [ ] A migration adds `password_hash` to `users`.
- [ ] `POST /api/v1/auth/register` returns 201. A duplicate email (in any letter case) returns 409, and a password under 10 characters returns 400.
- [ ] The stored hash starts with `$2` (BCrypt), and no response contains it.

#### US-024: Log in, log out, current user
**Description:** As a user, I want to log in so that the app knows who I am. (FR-2, FR-3)

**Acceptance Criteria:**
- [ ] `POST /api/v1/auth/login` with correct credentials returns 200 and sets a session cookie. Wrong credentials return 401 with the same message whether the email or the password was wrong.
- [ ] A SUSPENDED user gets 401 or 403 at login.
- [ ] `POST /api/v1/auth/logout` ends the session.
- [ ] `GET /api/v1/me` returns the user's profile, including their own email address.
- [ ] CSRF protection is on, and the frontend can get the token from a cookie (Section 8, T-8).

#### US-025: Endpoint access rules
**Description:** As the platform, I want public reads open and everything else protected. (Section 5.10)

**Acceptance Criteria:**
- [ ] Anyone can call `GET` on equipment, booked ranges, categories, public profiles and listing photos.
- [ ] Every other `/api/**` endpoint returns 401 to someone who isn't logged in.
- [ ] `/api/v1/admin/**` returns 403 to non-admins.

#### US-026: Replace the temporary current user
**Description:** As the developer, I want the real logged-in user to replace the dev header.

**Acceptance Criteria:**
- [ ] `CurrentUserProvider` now reads from the security context, and the `X-Dev-User-Id` code is deleted.
- [ ] Existing tests are updated to log in as a user (for example with `@WithUserDetails` or a test login helper) and still pass.

#### US-027: Resource-level permission tests
**Description:** As the platform, I want each action allowed only for the right person. (Section 5.10)

**Acceptance Criteria:**
- [ ] For each row of the permissions table, at least one test checks that someone who shouldn't have access gets the documented status (403 or 404).

#### US-028: Contact details after approval
**Description:** As a borrower with an approved loan, I want the owner's email address and pickup note so that we can arrange the handover.

**Acceptance Criteria:**
- [ ] The reservation response includes `counterpartyEmail` and `pickupNote` only when the status is APPROVED or later. Tests check REQUESTED (absent) and APPROVED (present).

#### US-029: Admin suspends a user
**Description:** As an admin, I want to suspend bad actors. (FR-35, Section 5.11)

**Acceptance Criteria:**
- [ ] `POST /api/v1/admin/users/{id}/suspend` and `/unsuspend` work; a suspended user's next request returns 401 (their session is no longer valid).
- [ ] Suspension cancels the user's REQUESTED reservations; APPROVED and PICKED_UP ones stay as they are.
- [ ] An admin can archive any listing (the US-022 rules apply).

#### F-03 (built during M4): Accounts in the frontend
- [ ] Register, login and logout pages; the dev user switcher is removed.
- [ ] Pages that need a login redirect to the login page.
- [ ] The Vite dev server proxies `/api` to `localhost:8080`, and the session cookie works.

### M4: Search

#### US-030: Paginated browse
**Description:** As anyone, I want to browse listings one page at a time. (FR-13)

**Acceptance Criteria:**
- [ ] `GET /api/v1/equipment?page=&size=` returns only ACTIVE listings, with page metadata.
- [ ] `size > 50` is treated as 50 (or returns 400; pick one and document it). A negative page returns 400.

#### US-031: Filters
**Description:** As a borrower, I want to narrow results down. (FR-11)

**Acceptance Criteria:**
- [ ] The keyword, category, minCondition, city and postalPrefix filters each work on their own and in combination.
- [ ] `minCondition=GOOD` returns NEW, LIKE_NEW and GOOD.
- [ ] A Testcontainers test seeds about 10 listings and checks the results for at least 6 combinations of filters.

#### US-032: Availability filter
**Description:** As a borrower, I want to see only items free on my dates. (FR-12)

**Acceptance Criteria:**
- [ ] `availableFrom` and `availableTo` must be given together (400 otherwise).
- [ ] Items with a blocking reservation or maintenance window that overlaps the range are left out. An item with only REQUESTED reservations is still included.

#### US-033: Sorting
**Description:** As a borrower, I want to sort the results. (FR-14)

**Acceptance Criteria:**
- [ ] `sort=newest|title` works; any other value returns 400. (`lenderScore` is added in US-052.)

#### F-04 (built during M5): Search page
- [ ] A search page with all the filters, a date-range picker, sorting and pagination controls. Filters are kept in the URL query string, so refreshing the page keeps them.

### M5: Loan lifecycle

#### US-034: Record pickup
**Description:** As an owner, I want to record handing the item over. (Section 5.4)

**Acceptance Criteria:**
- [ ] `POST /api/v1/reservations/{id}/pickup` with an optional `conditionNote` moves the reservation from APPROVED to PICKED_UP.
- [ ] It returns 409 before startDate and after `min(startDate+1, endDate)`. Tests with a fixed clock cover each boundary.

#### US-035: Borrower pickup note
**Description:** As a borrower, I want to record any existing damage at pickup. (FR-22)

**Acceptance Criteria:**
- [ ] `POST /api/v1/reservations/{id}/borrower-note` works only for the borrower, only while PICKED_UP, and only once (409 the second time).

#### US-036: Record return
**Description:** As an owner, I want to record getting the item back.

**Acceptance Criteria:**
- [ ] `POST /api/v1/reservations/{id}/return` moves PICKED_UP to RETURNED and stores `lateDays`.
- [ ] Tests: a return on endDate gives `lateDays = 0`, a return 3 days after gives `3`, and an early return gives `0`.

#### US-037: Complete the inspection
**Description:** As an owner, I want to close a loan when the item came back fine.

**Acceptance Criteria:**
- [ ] `POST /api/v1/reservations/{id}/complete` moves RETURNED to COMPLETED; it returns 409 from any other status.

#### US-038: Damage report
**Description:** As an owner, I want to record damage so that the history is accurate. (FR-23, FR-24)

**Acceptance Criteria:**
- [ ] `POST /api/v1/reservations/{id}/damage-report` with `{severity, description}` works only while RETURNED. It creates the report and moves the reservation to COMPLETED.
- [ ] A MAJOR report sets the item to IN_MAINTENANCE with no `expectedUntil`, and the response lists any affected APPROVED reservations.
- [ ] The borrower can post one response (409 the second time). An admin can `GET` the report together with the response.

#### US-039: Maintenance mode
**Description:** As an owner, I want to block my item during repairs. (Section 5.12)

**Acceptance Criteria:**
- [ ] `POST /api/v1/equipment/{id}/maintenance` with `{expectedUntil}` returns 409 (listing the conflicts) when APPROVED reservations start on or before `expectedUntil`, and 409 when the item is PICKED_UP.
- [ ] `DELETE /api/v1/equipment/{id}/maintenance` sets the item back to ACTIVE.
- [ ] A request that overlaps the window returns 409. A request that starts after `expectedUntil` succeeds.

#### US-040: Daily status job
**Description:** As the platform, I want stale requests and missed pickups handled automatically. (Section 5.1)

**Acceptance Criteria:**
- [ ] A `@Scheduled` job (the schedule is set in configuration) runs: REQUESTED → EXPIRED (after 48 hours, or once today ≥ startDate), and APPROVED → NO_SHOW (once the pickup window has passed).
- [ ] The job's logic lives in a service method that tests call directly with a fixed clock. Running it twice changes nothing the second time.

#### F-05 (built after M5, completes v1): Loan screens
- [ ] On the reservation detail page, the owner sees the buttons that apply to the current status (pickup, return, complete, report damage); the borrower sees "add pickup note" and "respond to damage".
- [ ] An overdue badge appears when `overdue = true`.
- [ ] The listing page lets the owner start and end maintenance.
- [ ] The **SC-3 demo scenario** works end to end.

### M6: Photos

#### US-041: Storage abstraction (local disk)
**Acceptance Criteria:**
- [ ] A `FileStorage` interface (`store`, `load`, `delete`) has a local-disk implementation whose root directory is set in configuration.
- [ ] Stored files are named with UUIDs; a test proves that an uploaded filename like `../../etc/passwd` cannot escape the root directory.

#### US-042: Upload listing photos
**Acceptance Criteria:**
- [ ] `POST /api/v1/equipment/{id}/photos` (multipart) works only for the owner; the 9th photo returns 409.
- [ ] A text file renamed to `.jpg` returns 400 (the content is checked); a file over 5 MB returns 413.
- [ ] The first photo becomes the cover.

#### US-043: Cover and delete listing photos
**Acceptance Criteria:**
- [ ] `PUT .../photos/{photoId}/cover` sets the cover; `DELETE .../photos/{photoId}` removes the photo and its file. Deleting the cover makes the oldest remaining photo the cover.

#### US-044: Serve photos with authorization
**Acceptance Criteria:**
- [ ] `GET /api/v1/photos/{id}` serves listing photos to anyone and loan photos only to the reservation's two parties and admins; anyone else gets 404.
- [ ] The `Content-Type` comes from the stored metadata.

#### US-045: Loan photos
**Acceptance Criteria:**
- [ ] Photos can be attached to pickup, return and damage records, at most 6 per record per person.
- [ ] No delete endpoint exists for them.

#### F-06: Photo UI
- [ ] Listing photo gallery with upload, delete and set-cover; photo uploads on loan records; thumbnails in search results that use the cover photo.

### M7: Waitlist and reliability

#### US-046: Join and leave the waitlist
**Acceptance Criteria:**
- [ ] `POST /api/v1/equipment/{id}/waitlist` with `{startDate, endDate}` returns 201 only when the dates conflict with a blocking reservation; otherwise it returns 409 with the code `NOT_BLOCKED`, telling the borrower to request normally.
- [ ] A second active entry for the same item returns 409. `DELETE /api/v1/waitlist/{entryId}` (by the entry's borrower) cancels it.

#### US-047: Waitlist promotion
**Acceptance Criteria:**
- [ ] Cancelling an APPROVED reservation, or a NO_SHOW, promotes the oldest entry that now fits (Section 5.6) into a REQUESTED reservation, and marks the entry PROMOTED.
- [ ] Test: entries joined in the order A (still blocked by another loan), then B (fits), then C (fits). After a cancellation, B is promoted, and A and C stay ACTIVE.
- [ ] If the promotion throws an exception, the cancellation rolls back too.

#### US-048: Waitlist cleanup
**Acceptance Criteria:**
- [ ] The daily job expires entries once today ≥ startDate. Archiving the listing or suspending the borrower cancels their entries.

#### US-049: Borrower score
**Acceptance Criteria:**
- [ ] A `ReliabilityService` calculates the borrower score from history using Section 5.7, applying events oldest first and clamping after each.
- [ ] Unit tests cover each rule separately, the cap on late days, clamping at 0 and at 100, and the worked example (score 75).

#### US-050: Lender score
**Acceptance Criteria:**
- [ ] The lender score is calculated using Section 5.7; unit tests cover each rule and the "New" label.

#### US-051: Show scores
**Acceptance Criteria:**
- [ ] Public profiles show both scores and labels; listing responses include the owner's lender score; incoming requests include the borrower's score.

#### US-052: Sort search results by lender score
**Acceptance Criteria:**
- [ ] `sort=lenderScore` orders results by the owner's lender score, highest first. Document how you did it, for example by calculating it in SQL or keeping a cached value.

#### F-07: Waitlist and score UI
- [ ] When a request gets an overlap 409, the borrower is offered "Join waitlist"; there is a "My waitlist" page; score badges appear on listings, requests and profiles.

### M8: Notifications

#### US-053: Notification events with a logging sender
**Acceptance Criteria:**
- [ ] Each event in Section 5.9 publishes an application event. A `NotificationSender` interface has a logging implementation that writes the recipient, subject and body to the log.
- [ ] A test checks that approving a request leads to exactly one "approved" notification for the borrower.

#### US-054: Send only after commit, in the background
**Acceptance Criteria:**
- [ ] The listeners use `@TransactionalEventListener(phase = AFTER_COMMIT)` and `@Async` with a configured thread pool.
- [ ] Test: an approval that rolls back sends **no** notification.
- [ ] Test: a sender that throws an exception does not make the API call fail.

#### US-055: Real email through Mailpit
**Acceptance Criteria:**
- [ ] Mailpit is added to `compose.yaml`, and an SMTP sender is enabled in the `dev` profile.
- [ ] After approving a request in the app, the email appears in the Mailpit web UI.

#### US-056: Reminders that are never duplicated
**Acceptance Criteria:**
- [ ] The daily job sends pickup, return and overdue reminders (days 1, 3 and 7 for the borrower; day 1 for the owner) according to Section 5.9.
- [ ] A `notification_log` table with a unique constraint on `(reservation_id, type)` prevents duplicates. A test runs the job twice and finds exactly one row per reminder.

#### US-057: Reminder preference
**Acceptance Criteria:**
- [ ] `PATCH /api/v1/me` with `{reminderEmailsEnabled: false}` stops reminder emails; emails about state changes are still sent.

#### F-08: Settings page
- [ ] A settings page with a reminder-emails toggle.

### M9: Hardening and deployment

#### US-058: Database-level double-booking guard
**Acceptance Criteria:**
- [ ] A migration adds a PostgreSQL **exclusion constraint** (using the `btree_gist` extension) on `(equipment_id, daterange(start_date, end_date, '[]'))` for rows with status APPROVED or PICKED_UP.
- [ ] A test that skips the service and inserts overlapping approved rows directly gets a constraint violation, which the API maps to 409.

#### US-059: Containerize the app
**Acceptance Criteria:**
- [ ] A Dockerfile builds the API. `docker compose up` starts the API, PostgreSQL and Mailpit; secrets come from environment variables, not committed files.

#### US-060: Operations basics
**Acceptance Criteria:**
- [ ] Actuator `/actuator/health` (including the database) is public, and other Actuator endpoints are not.
- [ ] Each scheduled job run writes a log line with the number of items it processed.

---

## 8. Technical constraints and dependencies

### 8.1 Required (fixed decisions)

| ID | Constraint |
|---|---|
| T-1 | Java 21, Maven wrapper, the same Spring Boot version as the existing projects (4.1.x) |
| T-2 | PostgreSQL from day 1 (Docker Compose locally). H2 is **not** used, because the rules depend on PostgreSQL's behavior. |
| T-3 | Flyway owns the schema; `ddl-auto=validate` |
| T-4 | REST API under `/api/v1`; JSON; DTOs in both directions (entities are never returned) |
| T-5 | Dates are `LocalDate`; "today" comes from an injected `Clock` |
| T-6 | Approval takes a lock on the equipment row (`@Lock(PESSIMISTIC_WRITE)`, which runs `SELECT … FOR UPDATE`) and does the overlap check and status change in one `@Transactional` service method |
| T-7 | Spring Security with **session cookies** and BCrypt password hashing |
| T-8 | CSRF stays **on**. The SPA reads the token from a cookie (`CookieCsrfTokenRepository`) and sends it in a header. In development, the Vite proxy makes the browser treat the frontend and API as one origin. |
| T-9 | Testcontainers for repository and integration tests from M2 onward |
| T-10 | Frontend: React + TypeScript + Vite, in its own folder (for example `field-kit-exchange-web/`) |
| T-11 | Emails are sent after the transaction commits, asynchronously, behind a `NotificationSender` interface |

### 8.2 Optional technical choices (your call; the product behavior is the same either way)

| Topic | Options | Suggestion |
|---|---|---|
| Mapping | Hand-written mappers (as in `demo`) vs MapStruct | Hand-written at first, so you see what's happening |
| Boilerplate | Lombok (as in `demo`) vs records and plain classes | Either works. Records suit DTOs well. |
| Error body | Your own `ErrorDto` vs Spring's `ProblemDetail` (RFC 9457) | Either works, as long as you keep the Section 5.13 fields |
| Dynamic search | JPA Specifications vs Querydsl vs JPQL | Specifications (built into Spring Data) |
| Status history | Timestamp columns only vs a `reservation_events` table | Columns for v1; a table as stretch S9 |
| Content-type sniffing | Apache Tika vs checking the file's first bytes yourself | Checking the bytes is enough for 3 formats |
| Concurrency, alternatives | `@Version` optimistic locking + retry | Try it as an experiment after US-020 to compare |
| Lender-score sorting | Calculate in SQL vs a cached column refreshed by events | Decide when you reach US-052 |

### 8.3 Dependencies (external)
- Docker (PostgreSQL, Mailpit, later MinIO and RabbitMQ)
- Node.js LTS for the frontend
- Maven dependencies added when the milestone that needs them begins: Flyway + `flyway-database-postgresql` (M0), Testcontainers (M2), Spring Security (M3), Spring Mail (M8), Actuator (M9)

---

## 9. Out of scope

- Payments, rental fees, deposits or insurance.
- Several units per listing. Each listing is exactly one physical item.
- Time-of-day reservations. Reservations are whole days only.
- Same-day handover between borrowers.
- Messaging or chat between users. Contact happens by email once a reservation is approved.
- A formal dispute or mediation process for damage.
- Reviews or star ratings written by users (reliability is calculated from history only).
- Transferring an item to a new owner.
- Native mobile apps.
- Internationalization; multiple timezones.
- Microservices, reactive programming, Kafka (the roadmap advises against these for now).
- **Deferred to stretch goals (not v1):** email verification, password reset, JWT, distance search, buffer days, MinIO or S3, RabbitMQ, ShedLock, thumbnails, admin category management.

---

## 10. Open questions

Each question has a proposed default that is already written into the document. Confirm it or change it before reaching the milestone shown.

| # | Question | Proposed default | Needed by |
|---|---|---|---|
| Q1 | Which timezone is `app.timezone`? | Your local zone, for example `Europe/London` | M0 |
| Q2 | If an owner never inspects a RETURNED item, does it auto-complete? | Yes, after 7 days, with no damage | M5 |
| Q3 | After MAJOR damage, if the owner cancels upcoming approved loans, are they penalised? | No penalty for cancellations with the reason `ITEM_DAMAGED` within 7 days of a MAJOR report | M5 / M7 |
| Q4 | If an overdue loan blocks the next borrower's start date, what happens? | The next borrower can cancel without penalty and is never marked NO_SHOW (Section 5.4) | M5 |
| Q5 | Can borrowers switch off **overdue** reminders, or only pickup and return reminders? | Overdue reminders are **always sent**; only pickup and return reminders can be switched off | M8 |
| Q6 | Should an **early return** promote the waitlist? | No for now. Only cancellation and NO_SHOW trigger it. | M7 |
| Q7 | Should one freed range promote **several** non-overlapping waitlist entries? | No. Promote only the first entry that fits. | M7 |
| Q8 | Should a suspended user's ACTIVE listings be hidden from search? | They stay visible; an admin can archive them separately | M3 |
| Q9 | Is there a limit on how many open REQUESTED reservations a borrower can have? | None in v1; consider 10 if spam becomes a problem | M2 |
| Q10 | Can an archived listing be restored? | No | M1 |
| Q11 | Must display names be unique? | No; the email address is the unique identifier | M3 |
| Q12 | Can users delete their account? | Not in v1. Account deletion and anonymization are a later privacy feature. | Later |
| Q13 | Should there be extra penalties when an overdue loan forces the next borrower to cancel? | No extra penalty beyond the per-day late penalty | M7 |
