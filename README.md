# QueuePrio – Barangay Complaint System

QueuePrio is a JavaFX desktop application that helps barangay staff record, rank, and track residents' complaints (drainage, road damage, illegal dumping, streetlights, community disputes, and others). Instead of handling complaints first-come-first-served, QueuePrio ranks them by urgency so that the most pressing and overdue concerns are attended to first.

This project was developed as a requirement for the Data Structures and Algorithms course, College of Information Technology, University of Negros Occidental – Recoletos.

## Group Members

- Jem Grace Chua – Project Leader
- Ma. Angela Brito – Project Member


## Features

**For residents (no sign-in needed)**
- **Complaint Submission Form** – file a new complaint and receive a tracking code (e.g. `BC-0231`).
- **Barangay Complaint Portal** – look up a complaint by tracking code and view its status and history.

**For barangay staff (sign-in required)**
- **Admin Priority Dashboard** – view the ranked complaint queue, filter it, update statuses, set referrals, view each complaint's history, explain a complaint's priority score, and undo the last status change.
- **Repeat Reviews** – confirm or reject complaints the system flags as possible duplicates.
- **Summary Reports** – overview of complaints by category and status.
- **Data File** – save records to and load records from a `.txt` file, or reload the sample data.
- **Staff Entry Mode** – encode walk-in or phone-in complaints in batches through an intake buffer, then commit them one at a time or all at once.

## Priority Scoring

Each complaint's priority score is computed as:

```
score = category points + (report count × 8) + waiting hours (capped at 48)
```

| Category          | Points |
|-------------------|--------|
| Drainage          | 40     |
| Community Dispute | 35     |
| Road              | 30     |
| Dumping           | 25     |
| Streetlight       | 20     |
| Other             | 10     |

Classification: **CRITICAL** (≥ 80), **HIGH** (≥ 50), **MEDIUM** (≥ 25), **LOW** (< 25).

Ranking rule: complaints unresolved for more than 48 hours are marked **OVERDUE** and placed first (oldest first); all others are ordered by highest score.

A new complaint with the same category and location as an open complaint filed within 7 days is held for duplicate review. When a repeat is confirmed, the original complaint's report count increases, which raises its score.

## Data Structures and Algorithms Used

All structures are implemented from scratch in the `datastructures` package.

| Structure / Algorithm   | Class                  | Purpose in the system |
|-------------------------|------------------------|-----------------------|
| Dynamic array           | `MasterDatabase`       | Master record of all complaints; grows by doubling; linear search by tracking code; duplicate detection |
| Circular queue          | `CircularQueue`        | 50-slot intake buffer in Staff Entry Mode (FIFO) |
| Sorted singly linked list | `PriorityOrderedQueue` | Ranked complaint queue, kept in priority order on insert |
| Binary max-heap         | `BinaryMaxHeap`        | Heap ordered by priority score; reports heap height |
| Stack (linked)          | `StatusUndoStack`      | Undo the most recent status change (LIFO) |
| Doubly linked list      | `DoublyLinkedList`     | Timestamped status history of each complaint |
| Merge sort              | `ComplaintMergeSort`   | Stable O(n log n) sort of the ranked queue on the dashboard |

## Project Structure

```
src/main/java/
├── module-info.java
└── com/example/queueprio/
    ├── QueuePrioApp.java              # Main JavaFX application and all screens
    ├── datastructures/
    │   ├── BinaryMaxHeap.java
    │   ├── CircularQueue.java
    │   ├── ComplaintMergeSort.java
    │   ├── DoublyLinkedList.java
    │   ├── MasterDatabase.java
    │   ├── PriorityOrderedQueue.java
    │   └── StatusUndoStack.java
    └── model/
        ├── Complaint.java
        └── StatusUndoRecord.java
```

## Requirements

- JDK 17 or later
- JavaFX 17 or later (`javafx-controls`, `javafx-fxml`)
- Maven (the included Maven Wrapper `mvnw` can be used instead of a local install)
- IntelliJ IDEA is recommended

## How to Run

**Option 1 – IntelliJ IDEA**
1. Clone the repository:
   ```
   git clone https://github.com/chuag0430-jc/QueuePrio.git
   ```
2. Open the project folder in IntelliJ IDEA and let Maven load the dependencies.
3. Make sure the Project SDK is set to JDK 17 or later (File → Project Structure).
4. Run `QueuePrioApp` (`src/main/java/com/example/queueprio/QueuePrioApp.java`).

**Option 2 – Command line (Maven)**
```
# Windows
mvnw.cmd clean javafx:run

# macOS / Linux
./mvnw clean javafx:run
```

## Demo Staff Accounts

These accounts are hard-coded for demonstration and grading only. They are not real credentials.

| Username  | Password   | Role               |
|-----------|------------|--------------------|
| `captain` | `admin123` | Barangay Captain   |
| `staff`   | `staff123` | Barangay Secretary |

## Sample Data

The app preloads four sample complaints on startup. All names, phone numbers, and locations in the sample data are fictional. Records can be saved to and loaded from a pipe-delimited text file (default: `queueprio_records.txt`) through **Admin Priority Dashboard → Data File**.

## Notes and Limitations

- Records are kept in memory while the app is running; use **Data File → Save Records** to keep them between sessions.
- The intake buffer holds a maximum of 50 complaints before they must be committed.
