# Farm Management Application (CS102 - Group g1A)

Object-oriented JavaFX desktop application for livestock, inventory, rations, veterinary care, production, financial analytics, audit logs, and staff management.

## 1. How to Run (IntelliJ IDEA / VS Code)
1. Unzip `FarmManagementApp-v5.3.zip`.
2. Open `FarmManagementApp-v5.3/pom.xml` as a Maven project (JDK 17 or JDK 21).
3. Run `src/main/java/com/farm/Launcher.java` (or run `mvn javafx:run`).
4. Run all tests with `mvn test`.

### Default Demo Accounts (Password: `1234`)
| Role | Username | Password |
|------|----------|----------|
| Admin | `gokmen` | `1234` |
| Veterinarian | `alper_vet` | `1234` |
| Cattle Handler | `ahmet_handler` | `1234` |
| Coop Worker | `kemal` | `1234` |

---

## 2. Online Cloud JSON Sync (Firebase Realtime Database + Gson)
The application uses **Gson** to serialize `FarmData` and syncs automatically to **Firebase Realtime Database** (with local JSON backup caching and a **Sync Cloud Data** button in the sidebar).

1. Go to [Firebase Console](https://console.firebase.google.com/) and create a free project.
2. Open **Build -> Realtime Database -> Create Database** and choose **Start in test mode**.
3. Copy the database URL (e.g. `https://your-project-default-rtdb.europe-west1.firebasedatabase.app`).
4. Paste it either in the in-app **Cloud & Email Settings** dialog or into `src/main/resources/com/farm/persistence/cloud-config.properties`:
   ```properties
   firebase.database.url=https://your-project-default-rtdb.europe-west1.firebasedatabase.app
   ```
5. Rebuild & run. The sidebar badge will turn green (**Cloud: Firebase Online**).

---

## 3. Password Reset Email Service (`email-service/`)
`ResetPasswordView` sends 6-digit recovery codes (10-minute expiry, 5 attempts) to the Node.js service in `email-service/`.
Configure the deployed Render URL or local test URL (`http://localhost:10000`) via **Cloud & Email Settings** or `src/main/resources/com/farm/persistence/email-service.properties`.
