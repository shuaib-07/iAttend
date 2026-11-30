# iAttend — Comprehensive Product & Feature Documentation

> **Document Type:** Product Architecture, Functional Specifications & Domain Logic  
> **Target Audience:** Product Designers, Developers, and Power Users  
> **Version Coverage:** v0.8.0+  
> **Philosophy:** 100% Offline, Privacy-First, Real-World College Schedule Resilience

---

## Table of Contents

1. [Executive Summary & Core Philosophy](#1-executive-summary--core-philosophy)
2. [Core Mental Model & Terminology](#2-core-mental-model--terminology)
3. [Academic Lifecycle & Semester Architecture](#3-academic-lifecycle--semester-architecture)
   - 3.1 Semester States: Active, Exam Period, Concluded, and Archived
   - 3.2 Transition Rules & No-Auto-Archive Design
   - 3.3 Past Semester Safety Banner
4. [Timetable Architecture & Versioning Engine](#4-timetable-architecture--versioning-engine)
   - 4.1 The Mid-Semester Timetable Problem
   - 4.2 Timetable Versions & Historical Integrity
   - 4.3 Weekly Slots & Overlap Prevention
   - 4.4 Deleted Class Exceptions (Tombstones)
5. [Attendance Calculation Engine & Logic](#5-attendance-calculation-engine--logic)
   - 5.1 Occurrence Statuses
   - 5.2 The Attendance Percentage Formula
   - 5.3 Attendance Exemption (`affectsAttendance = false`)
   - 5.4 Date Boundaries & Exam Week Extra Classes
   - 5.5 Streaks & Consistency Metrics
6. [The Smart Bunk Calculator & Simulation Engine](#6-the-smart-bunk-calculator--simulation-engine)
   - 6.1 The "Golden Question" of College Attendance
   - 6.2 Safe Bunk Margin Formula ($P \ge T$)
   - 6.3 Recovery Classes Formula ($P < T$)
   - 6.4 Interactive "What-If" Bunk Simulator
7. [Screen-by-Screen Functional Specifications](#7-screen-by-screen-functional-specifications)
   - 7.1 Onboarding & First-Time Setup
   - 7.2 Home Dashboard (Daily Command Center)
   - 7.3 Calendar & Daily Timeline
   - 7.4 Schedule Manager & Version Editor
   - 7.5 Subject Details & Occurrence History
   - 7.6 Assessment & Exam Tracker
   - 7.7 Holidays & Non-Working Days
   - 7.8 Settings, Appearance & Personalization
8. [Automation, Notifications & Background Workers](#8-automation-notifications--background-workers)
   - 8.1 Pre-Class Countdown Reminders
   - 8.2 Post-Class Quick-Action Prompts
   - 8.3 Assessment & Exam Reminders
   - 8.4 Midnight State Refresh Worker
   - 8.5 Automated Local Backups
9. [Data Portability, Security & Updates](#9-data-portability-security--updates)
   - 9.1 Local JSON Export & Import
   - 9.2 Zero Tracking & Offline Storage
   - 9.3 In-App GitHub Releases & APK Installer
10. [Product Observations, Edge Cases & Suggested Improvements](#10-product-observations-edge-cases--suggested-improvements)

---

## 1. Executive Summary & Core Philosophy

College schedules in the real world rarely follow rigid, predictable patterns. Most attendance applications fail because they assume:
1. A single weekly timetable stays fixed for an entire 4-to-6-month semester.
2. When classes end, the semester is completely over.
3. Every scheduled class has equal attendance weight.
4. One-off extra classes or sudden lecture cancellations can be recorded without breaking the base timetable.

**iAttend** is designed specifically to model the messy realities of university academics. It provides:
- **Historical Timetable Versioning:** Swap your timetable midway through a semester (e.g., changes in lab batches, teacher reassignments) without losing or corrupting past attendance records.
- **Exam Period Awareness:** Semesters do not auto-close or archive when teaching ends; they transition to an "Exam Period" so students can track exam schedules and revision classes.
- **Selective Attendance Weightage:** Exclude non-credit or optional classes (e.g., Library, Mentorship, Seminars) from attendance percentage calculations.
- **Deterministic Math:** Precise algorithms for calculating exact safe skip margins ("Safe Bunks") and required recovery counts without rounding ambiguity.
- **100% Privacy & Zero Cloud Dependency:** All data stays strictly on the student's device using local SQLite (Room DB), with no required login, no trackers, and no telemetry.

---

## 2. Core Mental Model & Terminology

Understanding iAttend requires understanding how its core entities relate to each other:

```mermaid
erDiagram
    Semester ||--o{ TimetableVersion : "contains"
    Semester ||--o{ Subject : "tracks"
    Semester ||--o{ Assessment : "schedules"
    Semester ||--o{ Holiday : "observes"
    Semester ||--o{ RecurringHolidayRule : "configures"

    TimetableVersion ||--o{ TimetableSlot : "defines weekly pattern"
    
    Subject ||--o{ TimetableSlot : "assigned to"
    Subject ||--o{ ClassOccurrence : "actual instances"
    Subject ||--o{ Assessment : "evaluated by"

    TimetableSlot ||--o{ ClassOccurrence : "generates (SCHEDULED)"
    Semester ||--o{ ClassOccurrence : "generates (EXTRA)"
    TimetableSlot ||--o{ DeletedClassException : "tombstones"
```

| Entity | Logical Meaning | Real-World Analogy |
| :--- | :--- | :--- |
| **Semester** | The root container for an academic term with a start date, end date, and target attendance percentage. | "Fall 2026 Semester" or "3rd Semester B.Tech" |
| **Subject** | A course of study with an assigned name, course code, color, room, and optional target attendance override. | "CS301 - Data Structures & Algorithms" |
| **Timetable Version** | A specific weekly schedule configuration valid from a defined starting date onward. | "Time Table Rev 2 (Effective Oct 1st)" |
| **Timetable Slot** | A recurring weekly class block on a specific day of the week, with start/end time, subject, room, and attendance exemption flag. | "Every Tuesday 10:00 AM – 11:00 AM Lecture" |
| **Class Occurrence** | A single, concrete class taking place on a specific calendar date and time. Can be marked Present, Absent, etc. | "Data Structures Lecture on Tuesday, Oct 14 at 10:00 AM" |
| **Deleted Class Exception** | A persistent tombstone marking that a specific occurrence was deleted by the user, preventing automatic re-creation. | "Teacher cancelled class on Nov 3rd, removed from calendar" |
| **Assessment** | An academic evaluation (Exam, Quiz, Assignment, Lab Test) with maximum marks, score, weightage, and portions. | "Midterm Exam on Nov 25th in Hall B" |
| **Holiday / Rule** | Single dates, date ranges, or recurring weekday rules where college is closed. | "Diwali Break" or "Every 2nd Saturday" |

---

## 3. Academic Lifecycle & Semester Architecture

### 3.1 Semester States: Active, Exam Period, Concluded, and Archived

A semester in iAttend is never treated as a static date range. Its state dynamically adapts based on calendar progression and scheduled evaluations:

```mermaid
stateDiagram-v2
    [*] --> Active : Semester Created
    Active --> ExamPeriod : Today > Class End Date AND Upcoming Exams Exist
    Active --> Concluded : New Semester Activated (Old stays unarchived)
    ExamPeriod --> Active : All Exams Completed (Prior to new semester)
    Active --> Archived : User Manually Taps Archive
    Concluded --> Archived : User Manually Taps Archive
    Archived --> Active : User Restores Semester
```

1. **Active (`Active`):**
   - The current daily workspace. Today falls within the class teaching period (`startDate <= today <= endDate`), or classes have concluded but no upcoming exams remain.
   - Generating classes, recording daily attendance, and sending reminders all operate against this semester.
2. **Exam Period (`Exam Period`):**
   - Automatically triggered when the calendar advances past the official class teaching end date (`today > endDate`), **provided** there are scheduled assessments/exams whose dates are $\ge \text{today}$.
   - Regular weekly timetable occurrences stop generating, but the home screen surfaces upcoming exam countdowns, revision classes, and allows logging exam attempts.
3. **Concluded (`Concluded` / Inactive):**
   - Occurs when a student activates a *new* semester while keeping the previous semester unarchived.
   - The previous semester ceases to be the active workspace but remains fully accessible for historical reference.
4. **Archived (`Archived`):**
   - Explicitly moved to cold storage by the user.
   - Completely hidden from daily navigation bars and selection drop-downs unless specifically viewing archived records in Settings or the Semester Manager.

### 3.2 Transition Rules & No-Auto-Archive Design

- **The Problem:** In earlier versions of attendance apps, when `today > semester.endDate`, the app would automatically hide or archive the semester. Students preparing for university exams found their app empty or locked when they needed it most.
- **The iAttend Solution:** A semester **never auto-archives**. It remains your active workspace until you explicitly:
  1. Create and activate a subsequent semester, OR
  2. Manually tap "Archive Semester" from the Semester Manager.

### 3.3 Past Semester Safety Banner

When browsing a concluded or non-active semester:
- A non-alarming, calm informational banner appears:  
  *“Viewing [Semester Name]. This semester is concluded.”*
- A quick action button labeled **“Switch to Active”** allows the user to immediately jump back to their ongoing semester with a single tap.

---

## 4. Timetable Architecture & Versioning Engine

### 4.1 The Mid-Semester Timetable Problem

In almost every university, timetables change mid-semester:
- A lab batch rotates from Monday to Thursday.
- A faculty member is replaced, shifting a lecture from morning to evening.
- A new elective begins halfway through the term.

If an app only supports one timetable per semester, modifying it retroactively alters historical attendance or forces the student to wipe past records.

### 4.2 Timetable Versions & Historical Integrity

iAttend introduces **Timetable Versioning**:
- Each semester can contain $N$ timetable versions.
- Every version has an `effectiveFromDate`.
- When generating daily class occurrences:
  - Any date prior to Version 2's `effectiveFromDate` is generated using Version 1's slot definitions.
  - Any date on or after Version 2's `effectiveFromDate` is generated using Version 2's slot definitions.
- **Outcome:** Past attendance logs, class counts, and historical patterns remain 100% frozen and accurate, while today's schedule reflects the updated timetable.

### 4.3 Weekly Slots & Overlap Prevention

Within each timetable version:
- Slots are configured per day of the week (Monday through Sunday).
- Each slot requires:
  - **Subject:** Link to an existing subject entity.
  - **Start Time & End Time:** Precise time bounds.
  - **Class Type:** Lecture, Lab, Tutorial, Seminar, or Other.
  - **Room:** Optional room/hall label.
  - **Affects Attendance Toggle:** Whether this recurring slot impacts attendance math.
- **Conflict Prevention:** If a newly entered slot overlaps in time with an existing slot on the same day within the same version, iAttend displays an inline warning to prevent accidental double-booking.

### 4.4 Deleted Class Exceptions (Tombstones)

When a student chooses to *"Delete only this class"* on a specific date (e.g., professor announced that today's 2 PM lecture is called off entirely):
- Deleting the slot would delete the class from all future weeks.
- Deleting the row from the database would cause the background occurrence generator to see a missing class and automatically regenerate it.
- **iAttend's Solution:** A `DeletedClassException` table records a tombstone `(slotId, date)`. Whenever the generator scans a date, it cross-checks this table. If a tombstone exists, generation is permanently suppressed for that date.

---

## 5. Attendance Calculation Engine & Logic

### 5.1 Occurrence Statuses

Each concrete class occurrence carries one of four statuses:

| Status | Color Meaning | Included in Attended? | Included in Total? | Penalizes Attendance? |
| :--- | :--- | :--- | :--- | :--- |
| **`ATTENDED`** | Emerald Green | **Yes (+1)** | **Yes (+1)** | No (Improves percentage) |
| **`MISSED`** | Coral Red | **No (+0)** | **Yes (+1)** | **Yes (Lowers percentage)** |
| **`CANCELLED`** | Neutral Muted Gray | **No (+0)** | **No (+0)** | **No (Completely neutral)** |
| **`PENDING`** | Theme Accent Outline | **No (+0)** | **No (+0)** | **No (Future / unlogged class)** |

### 5.2 The Attendance Percentage Formula

For any subject or for the entire semester:

$$\text{Attendance Percentage } P = \frac{\text{Total Attended}}{\text{Total Attended} + \text{Total Missed}} \times 100$$

Key properties:
- **Zero Divisor Protection:** If $\text{Total Attended} + \text{Total Missed} = 0$, the percentage defaults cleanly to $100.0\%$ (or $0.0\%$ with a "No classes logged yet" state) to avoid division-by-zero crashes.
- **Neutrality of Cancellations:** Cancelled classes increment neither the numerator nor the denominator.
- **Exclusion of Future Classes:** Classes marked `PENDING` (classes that haven't occurred yet or haven't been marked) do not penalize the current standing.

### 5.3 Attendance Exemption (`affectsAttendance = false`)

College life involves sessions that students must attend or track, but which do not count toward official university attendance thresholds:
- Non-credit mandatory orientation.
- Library hours, Sports hour, or Seminar presentations.
- Exam preparation study circles.

iAttend supports attendance exemptions at three distinct levels:
1. **Recurring Timetable Slot Level:** A slot configured with `affectsAttendance = false` automatically generates non-affecting occurrences every week.
2. **One-Off Extra Class Level:** When scheduling an ad-hoc extra lecture, the student can toggle off attendance weightage.
3. **Individual Occurrence Override:** From the Calendar occurrence sheet, any single class can be marked exempt on the fly.

**Mathematical Rule:** If `occurrence.affectsAttendance == false`, it is **completely ignored** by the statistics calculator, regardless of whether its status is `ATTENDED`, `MISSED`, or `CANCELLED`. It will display an **"Exempt"** badge in the UI.

### 5.4 Date Boundaries & Exam Week Extra Classes

- **Standard Scheduled Classes:** Generated strictly within the timetable bounds up to the semester's `endDate`.
- **Extra Classes During Exam Period:** Students frequently have doubt-clearing sessions or laboratory viva make-ups *after* the official class teaching end date.
- **Logical Rule:** Unlike regular recurring timetable slots (which stop generating past `endDate`), ad-hoc `EXTRA` occurrences held past `endDate` **are explicitly counted** toward the student's cumulative attendance statistics.

### 5.5 Streaks & Consistency Metrics

- **Current Streak:** The count of consecutive attended classes without a missed lecture.
- **Longest Streak:** The historical record for the highest unbroken attended count in the active semester.
- **Streak Status Display:** Displayed on the Home screen with visual flame cards and celebratory micro-copy to motivate consistent attendance.

---

## 6. The Smart Bunk Calculator & Simulation Engine

### 6.1 The "Golden Question" of College Attendance

Every student asks:
> *"My attendance is currently 82%. How many consecutive classes can I afford to bunk without dropping below my college's 75% cutoff?"*  
> OR  
> *"My attendance dropped to 64%. How many classes in a row do I have to attend to get back up to 75%?"*

iAttend implements a closed-form algebraic formula that calculates this with zero guesswork or rounding errors.

### 6.2 Safe Bunk Margin Formula ($P \ge T$)

Let:
- $A = \text{Total Classes Attended}$
- $M = \text{Total Classes Missed}$
- $N = A + M = \text{Total Evaluated Classes}$
- $T = \text{Target Attendance Threshold as a fraction}$ (e.g., $75\% \implies T = 0.75$)

If the student is currently **at or above target** ($P \ge T$):  
We want to find the maximum integer $B$ (Bunks) such that:

$$\frac{A}{N + B} \ge T$$

Multiplying both sides by $(N + B)$:

$$A \ge T \times (N + B)$$
$$A \ge T \cdot N + T \cdot B$$
$$T \cdot B \le A - T \cdot N$$
$$B \le \frac{A - T \cdot N}{T} = \frac{A}{T} - N$$

Since bunks must be whole integers:

$$\boxed{\text{Safe Bunks } B = \left\lfloor \frac{A}{T} - N \right\rfloor}$$

#### Example Walkthrough:
- $A = 18$ attended, $M = 2$ missed ($N = 20$ total).
- Current percentage: $\frac{18}{20} = 90.0\%$.
- Target $T = 0.75$ ($75\%$).
- Formula:
  $$B = \left\lfloor \frac{18}{0.75} - 20 \right\rfloor = \lfloor 24 - 20 \rfloor = \mathbf{4 \text{ classes}}$$
- Verification: If the student bunks 4 classes, new attended = 18, new total = 24.  
  New percentage = $\frac{18}{24} = 75.0\%$ (Safely at target!).

### 6.3 Recovery Classes Formula ($P < T$)

If the student is currently **below target** ($P < T$):  
We want to find the minimum integer $R$ (Recovery classes attended consecutively) such that:

$$\frac{A + R}{N + R} \ge T$$

Multiplying both sides by $(N + R)$:

$$A + R \ge T \cdot (N + R)$$
$$A + R \ge T \cdot N + T \cdot R$$
$$R - T \cdot R \ge T \cdot N - A$$
$$R(1 - T) \ge T \cdot N - A$$
$$R \ge \frac{T \cdot N - A}{1 - T}$$

Since recovery classes must be whole integers:

$$\boxed{\text{Classes to Recover } R = \left\lceil \frac{T \cdot N - A}{1 - T} \right\rceil}$$

#### Example Walkthrough:
- $A = 12$ attended, $M = 8$ missed ($N = 20$ total).
- Current percentage: $\frac{12}{20} = 60.0\%$.
- Target $T = 0.75$ ($75\%$).
- Formula:
  $$R = \left\lceil \frac{0.75 \times 20 - 12}{1 - 0.75} \right\rceil = \left\lceil \frac{15 - 12}{0.25} \right\rceil = \left\lceil \frac{3}{0.25} \right\rceil = \mathbf{12 \text{ classes}}$$
- Verification: Attending 12 classes in a row brings attended to $12 + 12 = 24$, total to $20 + 12 = 32$.  
  New percentage = $\frac{24}{32} = 75.0\%$ (Target restored!).

### 6.4 Interactive "What-If" Bunk Simulator

In addition to static metrics, iAttend includes an interactive **Bunk Simulator Bottom Sheet**:
- **Bunk Slider ("What if I bunk the next $X$ classes?"):** Shows real-time percentage degradation, color transitions (Green $\to$ Amber $\to$ Red), and exact drop amounts.
- **Attendance Slider ("What if I attend the next $Y$ classes?"):** Shows step-by-step percentage recovery curves.
- **Target Margin Indicator:** Color-coded chip displaying $+B$ (Safe Bunk margin) or $-R$ (Recovery deficit).

---

## 7. Screen-by-Screen Functional Specifications

```mermaid
graph TD
    AppLaunch[App Launch] --> OnboardingCheck{First Launch?}
    OnboardingCheck -- Yes --> Onboarding[Onboarding Wizard]
    Onboarding --> Home[Home Dashboard]
    OnboardingCheck -- No --> Home

    Home --> Calendar[Calendar & Timeline]
    Home --> ScheduleManager[Schedule Manager]
    Home --> Insights[Insights & Analytics]
    Home --> SubjectDetail[Subject Deep Dive]
    Home --> AssessmentEditor[Assessment Editor]
    Home --> Settings[Settings & Appearance]

    Calendar --> OccurrenceSheet[Occurrence Action Sheet]
    ScheduleManager --> TimetableEditor[Timetable Version Editor]
    ScheduleManager --> ExtraClasses[Extra Classes Manager]
    SubjectDetail --> BunkSimulator[Bunk Simulator Sheet]
```

### 7.1 Onboarding & First-Time Setup
- **Ambient Canvas:** Smooth animated color ambient background.
- **Step 1: Introduction:** Highlights timetable versioning and bunk calculation philosophy.
- **Step 2: Profile:** Student inputs name and selects an expressive avatar (DiceBear seed or built-in vectors).
- **Step 3: First Semester:** Defines Semester Name (e.g., "Semester IV"), Start Date, End Date, and default Attendance Cutoff (e.g., 75%).
- **Step 4: Initial Schedule / Backdated Fill:** If the student joins midway through an academic term, they can either build their schedule immediately or use the Backdated Fill wizard to bulk-mark past weeks.

### 7.2 Home Dashboard (Daily Command Center)
- **Header:** Personalized greeting based on time of day ("Good morning / afternoon / evening") with avatar and quick link to Profile.
- **Overall Attendance Card:**
  - Large animated progress ring indicating overall semester percentage.
  - Overall status tag (e.g., *"On Track"*, *"Safe Margin: 6 bunks"*, *"Warning: Attend next 3"*).
  - Quick-tap opens the full **Insights & Analytics Screen**.
- **Streak & Consistency Cards:** Visual flame card tracking the active attendance streak.
- **Today's Classes Section:**
  - Time-ordered list of classes for the current day.
  - Visual indicators: Active/ongoing class has a subtle highlight border; past classes are softly dimmed.
  - Action buttons: Instant `[Present]`, `[Absent]`, and `[Cancel]` buttons with tailored haptic vibrations.
  - Room tag, subject color pill, and class type indicator (Lecture / Lab / Tutorial).
- **Upcoming Exams Section:**
  - Only visible if there are scheduled exams in the next 7 days, or overdue exams from the past that haven't been marked.
  - Days countdown chip (*"Tomorrow"*, *"In 3 days"*, *"Overdue"*).
  - Direct quick-action chips: `[Attempted]` and `[Missed]` right on the card.
  - Tapping the card opens the full assessment editor.
- **Attendance Balance & Trend Preview:** Quick comparative bars showing which subjects have surplus bunks vs deficit debt.

### 7.3 Calendar & Daily Timeline
- **Month Calendar Grid:**
  - Standard monthly calendar with smooth month-to-month pagination.
  - Under each date, colored micro-dots reflect logged attendance:
    - Green dot: Fully attended day.
    - Red dot: One or more absences.
    - Yellow/Amber: Mixed day.
    - Gray/Strikethrough: Holiday or fully cancelled day.
  - Tap any date to view that specific day's timeline.
- **Day Timeline:**
  - Chronological list of occurrences for the selected day.
  - Tap any occurrence to open the **Occurrence Action Sheet**:
    - Change status: Attended, Missed, Cancelled, or Unmark (reset to Pending).
    - Edit Room or Time specifically for this instance.
    - Toggle `Affects Attendance` for this specific occurrence.
    - *"Delete this class"*: Creates a persistent tombstone exception so it does not regenerate.
- **Add Extra Class:** Floating or top-bar button to schedule a one-off lecture for the active date.

### 7.4 Schedule Manager & Version Editor
- **Version Tabs / Dropdown:** Switch between timetable versions or tap `+` to add a new version effective from a chosen date.
- **Day Selector:** Monday through Sunday tabs with badge counts of configured classes.
- **Slot Card:** Displays start/end time, subject name, room, class type, and an "Exempt" chip if non-affecting.
- **Slot Editor Bottom Sheet:**
  - Subject dropdown picker.
  - Start & End Time picker dialogs.
  - Room text input with auto-suggestions of previously used rooms.
  - Class Type selector (Lecture, Lab, Tutorial, Seminar, Other).
  - Switch: *"Affects Attendance"*.
  - *"Duplicate to other days"*: One-tap copy to replicate the slot on other weekdays.

### 7.5 Subject Details & Occurrence History
- **Subject Header:** Subject Name, Course Code, Assigned Room, and custom color swatch.
- **Attendance Progress Gauge:** Subject-specific circular gauge comparing current attendance against this subject's personal target.
- **Custom Cutoff Override:** Ability to configure a custom target for this subject (e.g., 85% for a mandatory Lab, while general courses stay at 75%).
- **Subject Bunk Balance:** Displays exact safe bunks or required attendances solely for this course.
- **Occurrence History List:**
  - Chronological audit log of every past lecture held for this subject.
  - Filter tabs: `All`, `Attended`, `Missed`, `Cancelled`, `Exempt`.
  - Tapping any past row allows immediate retroactive editing.
- **Linked Assessments:** Shows upcoming and past exams/tests belonging to this subject.

### 7.6 Assessment & Exam Tracker
- **All Assessments Screen:** Grouped into *Upcoming* and *Completed / Graded*.
- **Assessment Attributes:**
  - Title (e.g., "Midterm 1", "Unit Test II").
  - Subject association.
  - Date and Start Time.
  - Room / Hall location.
  - Syllabus portions covered (rich text / notes field).
  - Maximum Marks, Passing Marks, Scored Marks.
  - Weightage (% contribution to final grade).
- **Attempt Status Tracking:**
  - `UPCOMING`: Scheduled for the future.
  - `ATTEMPTED`: Exam completed, awaiting score.
  - `MISSED`: Student was absent for the exam.
  - `GRADED`: Score recorded; contributes to grade predictions.

### 7.7 Holidays & Non-Working Days
- **One-Off Holidays:**
  - Single date or multi-day range (e.g., Spring Break, National Holidays).
  - Title / Reason.
- **Recurring Holiday Rules:**
  - Configurable weekly pattern (e.g., "Every Sunday", "Every 2nd and 4th Saturday").
- **Automatic Class Suppression:** Classes scheduled on dates marked as holidays are automatically suppressed or marked as cancelled, ensuring zero negative impact on attendance statistics.

### 7.8 Settings, Appearance & Personalization
- **Theme Modes:** System Default, Light, Dark, Pure AMOLED Black (disables dark gray surfaces in favor of true `#000000` to maximize OLED battery life).
- **Accent Color Palettes:** Dynamic Material You (Android 12+ wallpaper colors) plus curated static palettes (Indigo, Emerald, Violet, Rose, Amber).
- **Navigation Bar Styles:**
  - Floating Capsule Bottom Bar.
  - Standard Material 3 Navigation Bar.
  - App Navigation Rail (optimized for tablets and landscape orientation).
- **Haptic Feedback:** Master switch to enable or disable tactile feedback on button presses.
- **Notifications Settings:** Granular toggles for pre-class reminders, post-class prompts, and assessment alerts.

---

## 8. Automation, Notifications & Background Workers

iAttend uses Android's modern `AlarmManager` (for exact, time-critical alerts) and `WorkManager` (for background maintenance) to ensure total reliability without battery drain.

```mermaid
flowchart TD
    Clock[System Clock] --> Alarm[AlarmManager: Exact Alarms]
    Clock --> Work[WorkManager: Periodic Workers]

    Alarm --> PreClass[Pre-Class Notification: 10m before]
    Alarm --> PostClass[Post-Class Prompt: Immediately after]
    Alarm --> ExamAlert[Assessment Reminder: Day before & morning of]

    PostClass --> ActionReceiver[NotificationActionReceiver]
    ActionReceiver -- "Tapped Present" --> UpdateDB1[Mark ATTENDED in Room DB]
    ActionReceiver -- "Tapped Absent" --> UpdateDB2[Mark MISSED in Room DB]

    Work --> Midnight[MidnightRefreshReceiver: 00:00 AM]
    Midnight --> Reschedule[Reschedule Today's Alarms & Advance Date State]

    Work --> Backup[AutoBackupWorker]
    Backup --> SaveJSON[Write encrypted local backup snapshot]
```

### 8.1 Pre-Class Countdown Reminders
- Fires $X$ minutes before a lecture begins (configurable: 5, 10, 15, or 30 minutes).
- Displays Subject Name, Start Time, and Room number so the student knows where to head.

### 8.2 Post-Class Quick-Action Prompts
- Triggers immediately when a class ends.
- Features rich actionable notification buttons:
  - `[Attended / Present]`
  - `[Missed / Absent]`
- Handled directly via `NotificationActionReceiver`: The student can log their attendance directly from their Android lock screen or notification shade without ever launching the application!

### 8.3 Assessment & Exam Reminders
- Alerts the student 24 hours prior to a scheduled exam, and again on the morning of the exam with room and syllabus details.

### 8.4 Midnight State Refresh Worker
- At `00:00:01` every night, `MidnightRefreshReceiver` runs:
  - Advances the internal calendar state.
  - Evaluates recurring holiday rules for the new day.
  - Clears stale notification alarms and schedules exact alarms for today's classes.
  - Updates home screen widget data.

### 8.5 Automated Local Backups
- `AutoBackupWorker` executes periodically in the background when the device is idle.
- Creates timestamped, rolling local database snapshots into app-specific internal storage to guard against accidental deletions or device crashes.

---

## 9. Data Portability, Security & Updates

### 9.1 Local JSON Export & Import
- **Single-File Portability:** All semesters, subjects, timetable versions, slots, occurrences, exceptions, and assessments are serialized into a clean, human-readable `.json` document.
- **Share Timetable with Classmates:** A class representative can create the complete semester timetable once, export it, and share the JSON file with classmates, who can import it with a single tap.
- **Schema Migration on Import:** If an older backup is imported into a newer version of iAttend, the import engine automatically injects default values for newly added schema fields (such as `affectsAttendance = true`) without failing.

### 9.2 Zero Tracking & Offline Storage
- No analytics SDKs (no Firebase Analytics, no Mixpanel, no Google Analytics).
- No advertising libraries.
- No third-party network requests during normal app operation.
- Network permission is used exclusively for checking open GitHub releases and downloading official update APKs.

### 9.3 In-App GitHub Releases & APK Installer
- **Release Check:** An internal worker queries the public GitHub Releases API (`https://api.github.com/repos/shuaib-07/iAttend/releases/latest`).
- **Update Modal:** If a newer release exists, a clean modal presents the version tag, release notes, and an instant **"Download & Install"** button.
- **In-App Package Installer:** Utilizes Android's `FileProvider` and `PackageInstaller` session to download and prompt installation without needing Google Play Services.

---

## 10. Product Observations, Edge Cases & Suggested Improvements

During our deep-dive analysis of the codebase and real-world usage patterns, we have cataloged the following observations, edge cases, and high-value improvement opportunities:

### Edge Cases Handled in v0.8.0
1. **Mid-term Schedule Changes:** Solved cleanly via `TimetableVersion` without historical record loss.
2. **Deleting a single class:** Handled via `DeletedClassException` tombstones rather than modifying recurring slots.
3. **Exams held after teaching ends:** Semesters stay active under the `Exam Period` badge rather than auto-archiving.
4. **Extra classes during revision week:** Counted towards attendance even when taking place past `semester.endDate`.
5. **Non-credit courses:** Supported via `affectsAttendance = false` at slot, extra class, and occurrence levels.

---

### Suggested Feature Improvements for Future Releases

#### 1. "Swap Class" / Proxy Timetable Days (High Impact)
- **Real-World Problem:** Colleges frequently announce: *"This Wednesday will follow Monday's timetable."*
- **Proposed Solution:** A *"Follow Day's Timetable"* quick action in the Calendar. Selecting Wednesday and choosing "Follow Monday" temporarily substitutes Monday's slot occurrences for that specific date without altering the permanent timetable.

#### 2. Minimum Attendance Alert Threshold (Predictive Notification)
- **Real-World Problem:** Students often only notice their attendance is low when it has already dropped below 75%.
- **Proposed Solution:** A proactive warning notification:  
  *“⚠️ Data Structures is at 76.2%. If you miss today’s class, your attendance will drop below your 75% target.”*

#### 3. Home Screen Glance Widget Interactivity Expansion
- **Current State:** Widget supports `<` and `>` date cycling and color-coded status display.
- **Proposed Solution:** Add direct tap-to-mark buttons (`Present` / `Absent`) directly on the Home Screen Widget using Android 12+ `GlanceAppWidget` interactive actions.

#### 4. Smart Target Grade / Marks Predictor in Assessments
- **Current State:** Assessments track max marks, scored marks, and weightage.
- **Proposed Solution:** Add a reverse-calculator: *"You need to score at least 18/25 on the upcoming Final Exam to maintain an overall 'A' grade (80%) in this subject."*

#### 5. Quick Export to Calendar (.ics)
- **Proposed Solution:** An option to export the semester's class timetable and scheduled exam dates as a standard `.ics` file so students can sync their college schedule with Google Calendar, Outlook, or Apple Calendar.

---

*Document compiled and maintained for iAttend.*  
*Repository: [github.com/shuaib-07/iAttend](https://github.com/shuaib-07/iAttend)*