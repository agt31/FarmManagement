# Farm Management Application (CS102 - Group g1A)

Desktop JavaFX application for managing farm livestock, inventory, rations/paddocks, veterinary treatments, production records, financial analytics, audit logs, and staff duties.

- **Course:** CS102 (Fall 2026-2027)
- **Instructor:** Uğur Güdükbay | **TA:** Alireza Dastmalchi Saei
- **Group g1A (Farmers):** Ali Gökmen Tazearslan (`agt31`), Furkan Aras Kariman, Hashem Raed Hani Ghordlo (`HashemGhordlo`), Ahmet Serhan Görükmez (`AhmetSerhan25`)

---

## Dependencies
- **JDK:** 17 or 21 (`maven.compiler.source` and `target` set to `17`)
- **Build Tool:** Apache Maven 3.8+
- **JavaFX:** `javafx-controls` & `javafx-graphics` `21.0.2` (loaded via `javafx-maven-plugin:0.0.8`)
- **JSON:** `com.google.code.gson:gson:2.11.0`
- **Testing:** `org.junit.jupiter:junit-jupiter:5.11.4` & `maven-surefire-plugin:3.5.2`
- **Email Service (optional local run):** Node.js 18+ (`email-service/`)

---

## How to Run
1. Clone the repository and open `pom.xml` as a Maven project in IntelliJ IDEA or VS Code (JDK 17 or 21).
2. Run `src/main/java/com/farm/Launcher.java`, or run in terminal:
   ```bash
   mvn javafx:run
   ```
3. Run unit tests (when `src/test/` is included):
   ```bash
   mvn test
   ```

### Demo Accounts (Password: `1234`)
| Role | Username | Password |
|------|----------|----------|
| Admin | `gokmen` | `1234` |
| Veterinarian | `alper_vet` | `1234` |
| Cattle Handler | `ahmet_handler` | `1234` |
| Coop Worker | `kemal` | `1234` |

---

## Cloud Sync & Email Service Setup
- **Firebase Realtime Database:** `FarmData` is serialized with Gson and synced to Firebase Realtime Database alongside a local JSON backup. Set your database URL in **Cloud & Email Settings** inside the app or in `src/main/resources/com/farm/persistence/cloud-config.properties` (`firebase.database.url=...`).
- **Password Reset Email Service:** `ResetPasswordView` sends 6-digit recovery codes through the Node.js service in `email-service/`. Set the Render URL or `http://localhost:10000` in **Cloud & Email Settings** or `src/main/resources/com/farm/persistence/email-service.properties`.

---

## Project Logs
- [Meeting Logs](group/meetingslog.md)
- [Personal Log — Ali Gökmen Tazearslan](group/ali_log.md)
- [Personal Log — Furkan Aras Kariman](group/furkan_log.md)
- [Personal Log — Hashem Raed Hani Ghordlo](group/hashem_log.md)
- [Personal Log — Ahmet Serhan Görükmez](group/ahmet_serhan_log.md)
