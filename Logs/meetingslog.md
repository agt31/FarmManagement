# CS102 Group g1A — Meeting Logs

Course: CS102 (Fall 2026-2027)  
Instructor: Uğur Güdükbay | TA: Alireza Dastmalchi Saei  
Group: g1A (Farmers) — Ali Gökmen Tazearslan, Furkan Aras Kariman, Hashem Raed Hani Ghordlo, Ahmet Serhan Görükmez

---

### Meeting 1 (Sept 28 – Oct 1, 2026)
**Present:** Ali Gökmen, Furkan Aras, Hashem, Ahmet Serhan

We met to decide on our project topic and submit the Project Selection Report. Everyone agreed on building a desktop JavaFX app instead of a game, and we chose a Farm Management Application under the group name **Farmers (g1A)**. Hashem put together `CS102_Project_Selection_Report.docx.pdf` and uploaded it to Moodle on October 1.

---

### Meeting 2 (Oct 4 – Oct 8, 2026)
**Present:** Ali Gökmen, Furkan Aras, Hashem, Ahmet Serhan

We reviewed the first 4-page draft of the Requirements Report (`CS102_Project_Report.docx`). Serhan pointed out that we needed that our initial feature list was too wide, so we split the requirements into main features and extra features. Serhan made the proposal slides (`Farm Management System.pptx`), and Serhan and Hashem presented them in lab. After the presentation, our TA asked us to add the comparison table from the slides into the report and make sure the Veterinarian role was clearly explained. Ali Gökmen updated the report and uploaded the final 4-page version on October 8.

---

### Meeting 3 (Oct 19 – Oct 25, 2026)
**Present:** Ali Gökmen, Furkan Aras, Hashem, Ahmet Serhan

We worked on the desktop UI mockups and the UI Report. Aras shared reference livestock screens from an existing farm workflow, and Ali Gökmen built the desktop mockups and the 16-slide presentation (`g1A_FarmManagementAppUIPresentation.pptx`) for the October 21 lab presentation. Afterward, Aras wrote the UI Report (`CS102_Project_Report_UI_V1.docx`), Hashem edited the text for clarity, and Serhan sent updated login screen screenshots. We finalized `CS102_Project_Report_UI_V2.docx` and submitted it on October 25.

---

### Meeting 4 (Nov 10 – Nov 13, 2026)
**Present:** Ali Gökmen, Furkan Aras, Hashem, Ahmet Serhan

We organized the Detailed Design Report and class structure. Serhan wrote the initial report draft and drew `MVC.jpg`, while Ali Gökmen wrote the method descriptions for `FarmData` and the core model classes. In lab, our TA suggested merging our separate class diagrams into a single unified diagram, so Serhan combined everything into `UML_Main.jpg`. Hashem checked the final file and uploaded `CS102_Detailed_Design_Report.docx` on November 13.

---

### Meeting 5 (Nov 21 – Nov 25, 2026)
**Present:** Ali Gökmen, Furkan Aras, Hashem, Ahmet Serhan

After midterms, we split the implementation work and started coding:
- **Ali Gökmen:** User hierarchy (`User`, `Admin`, `Veterinarian`, `CattleHandler`, `CoopWorker`), `Duty`, `FarmData`, login/reset password views, staff/duty screens, role-based sidebar routing, and JSON/Gson/database persistence.
- **Furkan Aras:** `Animal`, `Zone`, `Transaction`, `LivestockView`, `RationsView`, `FinanceView`, and `ProductionView`.
- **Hashem:** `Treatment`, `Protocol`, `Task`, `Alert`, `VeterinaryView`, `DashboardView`, and the auto-quarantine workflow.
- **Ahmet Serhan:** `InventoryItem`, `AutomationEngine`, `InventoryView`, background timer tasks, and the password-reset email service.

By November 25, we had our first runnable prototype (`v1`) working with local JSON storage and four demo accounts (`gokmen`, `alper_vet`, `ahmet_sigir`, `kemal`).

---

### Meeting 6 (Nov 27 – Nov 30, 2026)
**Present:** Ali Gökmen, Hashem, Ahmet Serhan

We tested `v1` and listed bugs and missing pieces. Hashem noted three changes we needed: replacing Turkish placeholder names (like "Abalı") with English names, improving how health conditions are shown in `VeterinaryView` plus adding an "Add Condition" option (suggested by our TA), and adding a "View All" filter in Yield Analytics (`FinanceView`). Meanwhile, Serhan built the Node.js password-reset email service and deployed it on Render, and Ali Gökmen connected Firebase Realtime Database using Gson adapters (`FarmGsonFactory`, `FirebaseDataStore`, `CloudSyncedDataStore`). We combined everything into `v3` on November 30.

---

### Meeting 7 (Dec 1 – Dec 2, 2026)
**Present:** Ali Gökmen, Hashem, Ahmet Serhan

We ran end-to-end tests before the demo. Hashem found two issues: newly saved health conditions did not show up on the Veterinary page right away, and the Reset Password screen needed the live Render endpoint configured. Hashem also removed two duplicate action buttons in `StaffView` and `InventoryView` (`v5.1`) and prepared `FarmManagementAppPresentationV1.pdf`. Serhan connected and tested the live Render email URL (`https://farm-management-email-service-09xz.onrender.com`) in `v5.2`, and Ali Gökmen fixed the veterinary health condition refresh bug and `RationsView` updates in `v5.3`. We met in B Building before 1:30 PM on December 2 to run through the live demo.

---

### Meeting 8 (Dec 8 – Dec 11, 2026)
**Present:** Ali Gökmen, Furkan Aras, Hashem, Ahmet Serhan

We divided the remaining final deliverables and cleaned up our GitHub repository (`FarmManagement`):
- **Hashem:** Pushed veterinary and dashboard files (`d36f2ac`, `dc25da9`) and recorded the final walkthrough video.
- **Ahmet Serhan:** Pushed inventory, automation, and email service files (`7e63f31`, `795f78f`), wrote the Final Report, and updated the final UML diagram.
- **Ali Gökmen:** Set up the shared repo (`97e16f9`, `c933732`), merged the remaining code updates (`0dc425c`, `429c5ea`, `220ff61`, `e4ac55b`), removed accidentally tracked `target/` build files, updated `pom.xml`, `README.md`, and the logs, and packaged `g1A_FinalProjectCode.zip`.
