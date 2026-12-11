# QueuePrio: A Java-Based Community Complaint Prioritization System for Barangays

**QueuePrio** is a JavaFX desktop application developed for **CIT10333P — Data Structures and Algorithms** at the **College of Information Technology, University of Negros Occidental–Recoletos (UNO–R), Bacolod City, Philippines**.

The system assists Philippine barangay offices in receiving, validating, indexing, prioritizing, and tracking community complaints (such as drainage flooding, road hazards, illegal dumping, broken streetlights, and community disputes) using custom-implemented linear and non-linear data structures and a divide-and-conquer sorting algorithm.

---

## Group Information

- **Authors:** Ma. Angela C. Brito and Jem Grace C. Chua
- **Course:** CIT10333P — Data Structures and Algorithms
- **Program / College:** College of Information Technology
- **Institution:** University of Negros Occidental–Recoletos, Bacolod City, Philippines

---

## Core System Functions

1. **Complaint Submission Form (Resident View):** Allows residents to submit complaints with input validation (name, 7–13 digit contact number, category, location, and description), automatic unique tracking-code generation (`BC-XXXX`), and duplicate-report detection.
2. **Barangay Complaint Portal (Resident View):** Enables residents to look up complaint status and audit trail by tracking code (`O(1)` average lookup via custom hash table) or browse public complaint listings.
3. **Barangay Staff Sign-In:** Protects administrative views (Admin Priority Dashboard and Staff Entry Mode) behind a prototype role-based login screen.
4. **Admin Priority Dashboard (Staff View):** Displays active complaints ranked by calculated urgency score, supports status updates (`Unassigned`, `In Progress`, `Resolved`, `Duplicate`), provides LIFO undo reversal, allows duplicate-review confirmation/dismissal, supports multi-criteria sorting via Merge Sort, and includes record save/open actions.
5. **Staff Entry Mode (Staff View):** Provides a bounded FIFO intake buffer (Circular Queue, capacity 50) for encoding walk-in and phone-call complaints before committing them to the master complaint list.

---

## Implemented Data Structures and Algorithms

All core data structures in `com.example.queueprio.datastructures` are custom-implemented without relying on `java.util` collection classes:

| Component | Class | Role in System | Time Complexity |
| :--- | :--- | :--- | :--- |
| **Dynamic Master List** | `MasterDatabase` | Stores all active complaints and coordinates indexed lookup | Append `O(1)` amortized; Linear filter `O(n)` |
| **Separate-Chaining Hash Table** | `CodeIndex` | Maps uppercase tracking codes (`BC-XXXX`) to `Complaint` objects; doubles capacity when load factor > `0.75` | Lookup / Insert `O(1)` average, `O(n)` worst |
| **Circular Queue (Bounded FIFO)** | `CircularQueue` | Stages walk-in/phone reports in Staff Entry Mode (capacity 50) | Enqueue / Dequeue `O(1)` |
| **Doubly Linked List** | `DoublyLinkedList` | Stores chronological per-complaint status audit history | Insert / Traverse `O(1)` tail / `O(k)` |
| **LIFO Stack** | `StatusUndoStack` | Reverses the most recent staff status update | Push / Pop `O(1)` |
| **Ordered Priority Queue** | `PriorityOrderedQueue` | Maintains complaints ordered by priority score (descending) | Peek `O(1)`; Insert `O(n)` |
| **Binary Max-Heap** | `BinaryMaxHeap` | Dynamically resizable array-backed max-heap for urgent-case extraction | Insert / Extract-Max `O(log n)`; Peek `O(1)` |
| **Merge Sort (Divide & Conquer)** | `ComplaintMergeSort` | Stable sorting of dashboard records by Priority, Latest, Oldest, or Category | `O(n log n)` worst/average/best; `O(n)` space |

### Priority Scoring Rule
Each complaint's urgency score is dynamically computed in `Complaint.getPriorityScore()` from:
- **Category base weight:** Drainage (30), Road (25), Streetlight (20), Dumping (18), Community Dispute (15), Other (10)
- **Additional reports bonus:** `(reportCount - 1) × 15`
- **Elapsed age bonus:** `hoursElapsed / 24 × 5` (capped at `25`)

---

## Project Structure

```text
Queueprio/
├── pom.xml                                        # Maven configuration & JavaFX 21.0.6 dependencies
├── mvnw / mvnw.cmd                                # Maven Wrapper scripts
├── .mvn/wrapper/                                  # Maven Wrapper configuration
├── README.md                                      # Project documentation and setup guide
└── src/
    └── main/
        ├── java/
        │   ├── module-info.java                   # Java module descriptor (com.example.queueprio)
        │   └── com/example/queueprio/
        │       ├── QueuePrioApp.java              # JavaFX GUI and application controller
        │       ├── model/
        │       │   ├── Complaint.java             # Complaint entity & priority score computation
        │       │   └── StatusUndoRecord.java      # Snapshot record for LIFO undo operations
        │       └── datastructures/
        │           ├── BinaryMaxHeap.java         # Custom binary max-heap
        │           ├── CircularQueue.java         # Custom bounded FIFO circular queue
        │           ├── CodeIndex.java             # Custom separate-chaining hash table
        │           ├── ComplaintMergeSort.java    # Custom top-down stable Merge Sort
        │           ├── DoublyLinkedList.java      # Custom doubly linked list for audit trails
        │           ├── MasterDatabase.java        # Master complaint repository + CodeIndex wrapper
        │           ├── PriorityOrderedQueue.java  # Custom priority-ordered queue
        │           └── StatusUndoStack.java       # Custom LIFO undo stack
        └── resources/
            └── com/example/queueprio/
                └── hello-view.fxml                # Unused starter FXML resource from project template
```

---

## Requirements and Dependencies

- **Java Development Kit (JDK):** Java 17 or higher (compiled with `--release 17`; tested and benchmarked on OpenJDK 25.0.2 on Windows 11)
- **Build Tool:** Apache Maven 3.9+ (or use the included Maven Wrapper `mvnw.cmd` / `./mvnw`)
- **Framework Dependencies** (automatically downloaded by Maven via `pom.xml`):
  - `org.openjfx:javafx-controls:21.0.6`
  - `org.openjfx:javafx-fxml:21.0.6`
  - `org.junit.jupiter:junit-jupiter-api:5.12.1` (test scope)
  - `org.junit.jupiter:junit-jupiter-engine:5.12.1` (test scope)
- **IDE (Recommended):** IntelliJ IDEA (Community or Ultimate)

---

## How to Setup and Run

### Option 1: Run in IntelliJ IDEA (Recommended)
1. Clone or download this repository:
   ```bash
   git clone <repository-url>
   cd Queueprio
   ```
2. Open IntelliJ IDEA, choose **File → Open**, and select the `Queueprio` folder (or `pom.xml` as a Maven project).
3. Wait for Maven to download the JavaFX 21.0.6 dependencies.
4. Confirm the Project SDK is set to **Java 17 or newer** (**File → Project Structure → Project SDK**).
5. Open `src/main/java/com/example/queueprio/QueuePrioApp.java` and click the green **Run** button next to `main(String[] args)`.

### Option 2: Compile via Maven Wrapper (Command Line)
- **Windows (PowerShell / Command Prompt):**
  ```powershell
  .\mvnw.cmd clean compile
  ```
- **macOS / Linux:**
  ```bash
  ./mvnw clean compile
  ```
- To launch from the command line, run `com.example.queueprio/com.example.queueprio.QueuePrioApp` with the resolved JavaFX 21.0.6 JARs and `target/classes` on `--module-path`.

---

## Sample Data and Prototype Demo Access

On startup, `QueuePrioApp.preloadSampleData()` loads four fictional sample complaints for demonstration and testing:
- `BC-0231` — Drainage complaint (Purok 3 corner, 4 reports)
- `BC-0232` — Road complaint (Main road near the chapel, 3 reports, In Progress)
- `BC-0233` — Community Dispute (Purok 5 Block 2, 1 report)
- `BC-0234` — Other / Broken drainage cover (Purok 8 footpath, aged 200 hours)

> **Note on Prototype Staff Sign-In:** The Staff Sign-In view (`QueuePrioApp.java`) uses fictional, local-only academic demonstration logins (`Barangay Captain` and `Barangay Secretary` roles) strictly for offline classroom demonstration. No external APIs, real user data, personal contact numbers, or production credentials are stored in this repository.

---

## Verification and Performance Summary

- **Functional & Structural Verification:** 37/37 automated verification checks passed across all seven custom data structures, `ComplaintMergeSort`, `Complaint` priority calculations, and edge/boundary conditions (empty structures, duplicate handling, hash-table rehashing, heap resizing, and stability preservation).
- **Empirical Benchmarks (OpenJDK 25.0.2, Windows 11, 11-trial medians, `n = 2,000` to `64,000`):**
  - `CodeIndex.get()` tracking-code lookup: **50.4–53.5 ns** (`O(1)` flat scaling, up to **1,021× faster** than linear scan at `n = 64,000`)
  - `BinaryMaxHeap.insert()` + `extractMax()`: **529–645 ns** (`O(log n)` scaling, up to **197× faster** than `PriorityOrderedQueue` at `n = 64,000`)
  - `ComplaintMergeSort.sort()`: **7.86 ms** at `n = 2,000` to **63.61 ms** at `n = 64,000` (`O(n log n)` scaling)

---

## Known Limitations

1. **Record File Reopening Defect (`btnOpen`):** In `QueuePrioApp.java`, the pipe-delimited record loader (`queueprio_records.txt`) parses `C|` and `H|` lines into `current` but omits `staged.add(current)`, causing reopened files to report zero loaded complaints. Documented in Section 5.6 of the project manuscript for resolution in future revisions.
2. **Prototype Authentication:** Role sign-in is a hardcoded, local-only classroom prototype and should be replaced with salted password hashing (e.g., BCrypt/Argon2) and externalized configuration before real-world deployment.
3. **Single-Workstation Storage:** Data is managed in memory with optional local flat-file export rather than a multi-user relational database.
4. **Field Usability Evaluation:** Formal ISO/IEC 25010 end-user evaluation with live barangay personnel remains outside the completed academic prototype scope.
