# CampusSlot & Lab Optimizer

## Project Title
**CampusSlot & Lab Optimizer** — Smart Campus Resource, Lab & Equipment Scheduling Assistant

## Chosen Vertical (Campus)
**Campus** ("Build Smarter Ecosystems" Hackathon)

## Problem Identified
College campuses routinely suffer from fragmented room and lab scheduling:
- **Double-bookings and priority collisions**: High-stakes academic exams and lab practicals collide with casual club meetings in specialized rooms.
- **Seat capacity waste**: Small 15-person meetings lock down 120-seat auditoriums while large workshops scramble for space.
- **Equipment mismatches**: Events are booked into rooms missing critical equipment (GPU clusters, lab instruments, projectors, or workstations), causing last-minute cancellations.

## Target Audience
- **Faculty & Lab Coordinators** managing exams, practicals, and specialized instrumentation labs
- **Student Club Leads** organizing workshops, hackathons, and technical sessions
- **Students & Campus Operations Teams** seeking transparent availability and conflict resolution

## Proposed Solution
**CampusSlot & Lab Optimizer** is an Android Jetpack Compose application backed by a local Room SQLite database and a deterministic multi-factor scheduling & scoring engine. It validates booking requests, detects time overlaps, enforces strict campus priority rules (`Academic/Exam > Club/Workshop > General Meeting`), penalizes wasted seat capacity and missing equipment, ranks conflict-free alternative rooms/time slots, and integrates an extensible `AiAdvisorRepository` interface (wired for Firebase AI Logic Gemini recommendations with an offline sample advisory fallback).

## Approach and Logic
### 1. Deterministic Validation & Conflict Detection
- Rejects empty event titles, missing requester names, non-positive or oversized (>500) seat counts, invalid time windows (`end <= start` or < 30 minutes), out-of-hours times (`07:00–22:00`), and exact duplicate requests.
- Detects overlapping intervals (`startA < endB && startB < endA`) in the same room and day.

### 2. Priority Precedence & Multi-Factor Scoring (`0–100`)
- **Priority Tier Bonus**: `Academic / Exam (+30)` > `Club / Workshop (+18)` > `General Meeting (+8)`
- **Role Alignment**: `+2` to `+6` points based on requester governance role
- **Capacity Fit & Waste Penalty**:
  - `65%–100%` seat fill: `+32` (optimal)
  - `45%–64%` seat fill: `+22` (balanced)
  - `<45%` seat fill: `-12` to `-22` penalty for wasted seats
  - Exceeding room capacity: `-45` overflow penalty
- **Equipment Readiness**: `+24` when all required equipment is present; `-18` per missing item
- **Space Type Match**: `+8` exact match, `-4` cross-type substitute
- **Conflict Evaluation**: `-40` when blocked by equal/higher priority; `-14` when eligible for priority override over a lower-priority booking

### 3. Alternative Slot Finder & AI Integration
- Scans all campus spaces at the requested time plus open slots across the current and next day, ranking conflict-free alternatives by score.
- AI recommendations are abstracted behind `AiAdvisorRepository`. Because Firebase setup was declined in this workspace, `SampleAiAdvisorRepository` provides clearly labeled offline sample advisories; enabling Firebase AI Logic connects live Gemini reasoning through the same repository contract without API keys in client code.

## Technology Stack
- **Language & UI**: Kotlin, Jetpack Compose, Material Design 3
- **Architecture**: MVVM (`ViewModel` + `StateFlow`) with Repository pattern
- **Local Persistence**: Android Room (`CampusDatabase`, `CampusDao`) pre-seeded with realistic rooms and bookings
- **Typography**: Space Grotesk, Plus Jakarta Sans, JetBrains Mono (bundled in `res/font/`)
- **Testing**: JUnit4 + Robolectric unit tests

## Deployment Instructions
### Running Locally
1. Clone the repository and open it in Android Studio (or build via Gradle CLI).
2. Ensure JDK 17+ and Android SDK 36 are installed (`ANDROID_SDK_ROOT` configured).
3. Run unit tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
4. Build and install the debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```

### Deploying
- Generate a release APK or Android App Bundle (`.aab`) via `./gradlew :app:bundleRelease` with your signing keystore environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`), or export and share via Google Play Console / AI Studio.

## How It Works
1. **Schedule Tab**: Displays the live **Analytics Summary Strip** (Utilization Rate, Active Slots, Conflicts Resolved), search bar, status/day filter chips, and interactive booking cards. Tap any conflicted or flagged card to inspect its score breakdown, AI advisory, and apply one-tap resolution or priority override.
2. **Optimize Tab**: Features **One-Click Test Scenarios** (*AI Practical vs Club Sync*, *Small Team in Auditorium*, *GPU Workshop in Seminar*) plus a full custom request form. Tapping **Analyze Conflict & Rank Options** scores the request, explains every point gain/penalty, shows AI guidance, and lets you book the primary slot or any ranked alternative.
3. **Spaces Tab**: Lists all 6 instrumented campus rooms/labs with capacity, building, equipment inventory, weekly utilization bar, and one-tap **Schedule in Room** prefill.

## Live Application Link
`https://campusslot-lab-optimizer.example.com` *(Update with your published APK/Play/AI Studio share link after deployment)*

## Assumptions and Limitations
- **Offline Sample AI Mode**: Live Gemini inference via Firebase AI Logic is currently disabled because Firebase provisioning was declined; AI advisories run through `SampleAiAdvisorRepository` with a visible offline indicator.
- **Operating Hours & Single-Campus Scope**: Scheduling operates on a Monday–Saturday `07:00–22:00` weekly grid across 6 representative campus rooms/labs stored locally on-device via Room.
