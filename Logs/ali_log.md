# Personal Log — Ali Gökmen Tazearslan

**Group:** g1A (Farmers) | **GitHub:** `agt31`

### Work Log

- **Sept 28 – Oct 8, 2026:** Helped pick the Farm Management project idea and registered the group. Wrote `CS102_Project_Report.docx`, trimmed down the initial scope after group review, and added the comparison table and Veterinarian role section after TA feedback before uploading to Moodle.
- **Oct 19 – Oct 21, 2026:** Designed the desktop UI mockups for the main screens, put together the 16-slide presentation (`g1A_FarmManagementAppUIPresentation.pptx`), and presented it in lab.
- **Nov 10 – Nov 13, 2026:** Wrote the method specifications for `FarmData` and the core model classes for `CS102_Detailed_Design_Report_g1A.docx` and checked the merged UML diagram.
- **Nov 23 – Nov 25, 2026:** Set up the Maven + JavaFX project (`pom.xml`, `Launcher`, `MainApp`, `AppContext`, `MainShell`, `application.css`). Implemented `User`, `Admin`, `Veterinarian`, `CattleHandler`, `CoopWorker`, `Role`, `Duty`, `DutyType`, and `FarmData`. Built `LoginView`, `StaffView`, `AssignDutiesModal`, `ResetPasswordView`, role-based sidebar navigation, and local JSON persistence (`DataStore`, `JsonDataStore`, `SeedDataFactory`) for `v1`.
- **Nov 28 – Nov 30, 2026:** Built `FarmGsonFactory` (custom `User` polymorphic adapter and `LocalDate`/`LocalDateTime` adapters), `FirebaseDataStore`, `CloudSyncedDataStore`, `ConnectionConfig`, and `CloudSettingsModal` so `FarmData` syncs with Firebase Realtime Database while keeping a local JSON backup. Added `AuditEvent`, `AuditView`, `InputValidation`, and unit tests (`JsonDataStoreTest`, `FirebaseDataStoreTest`, `FarmDataWorkflowTest`). Replaced Turkish seed names with English in `v3`.
- **Dec 1 – Dec 2, 2026:** Fixed the bug in `VeterinaryView` and `FarmData` where newly added health conditions were not appearing immediately after saving (`v5.3`), updated `RationsView`, and tested the live app with the group before the demo.
- **Dec 8 – Dec 11, 2026:** Created the shared GitHub repo (`97e16f9`, `c933732`), integrated everyone's modules (`0dc425c`, `429c5ea`, `220ff61`, `e4ac55b`), cleaned out `target/` build files, updated `pom.xml` and `README.md`, and prepared the final cloned submission zip.
