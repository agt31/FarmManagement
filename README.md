# Farm Management Application (CS102 - Group g1A)

Object-oriented JavaFX desktop application for livestock, inventory, rations, veterinary care, financial analytics, and staff management.

## How to Run (IntelliJ IDEA)
1. Unzip `FarmManagementApp.zip`.
2. In IntelliJ IDEA, choose **File -> Open** and select the `FarmManagementApp/pom.xml` file (choose **Open as Project**).
3. Wait for Maven to download JavaFX and Gson dependencies (JDK 17 or JDK 21 recommended).
4. Run `src/main/java/com/farm/Launcher.java` (or run `mvn javafx:run` in the terminal).

## Demo Login Credentials
| Role | Username | Password | Allowed Screens |
|------|----------|----------|-----------------|
| Admin | `gokmen` | `1234` | All 7 modules |
| Veterinarian | `alper_vet` | `1234` | Dashboard, Livestock, Inventory, Rations, Veterinary |
| Cattle Handler | `ahmet_sigir` | `1234` | Dashboard, Livestock, Inventory, Rations |
| Coop Worker | `kemal` | `1234` | Dashboard, Livestock, Inventory, Rations |
