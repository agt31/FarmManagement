package com.farm.ui;

import com.farm.model.FarmData;
import com.farm.model.User;
import com.farm.persistence.DataStore;

public class AppContext {
    private final FarmData farmData;
    private final DataStore dataStore;
    private User currentUser;

    private Runnable onLoginSuccess;
    private Runnable onLogout;
    private Runnable onShowResetPassword;
    private Runnable onBackToLogin;

    public AppContext(FarmData farmData, DataStore dataStore) {
        this.farmData = farmData;
        this.dataStore = dataStore;
    }

    public FarmData getFarmData() {
        return farmData;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    public void save() {
        dataStore.save(farmData);
    }

    public void setNavigationHandlers(Runnable onLoginSuccess, Runnable onLogout,
                                      Runnable onShowResetPassword, Runnable onBackToLogin) {
        this.onLoginSuccess = onLoginSuccess;
        this.onLogout = onLogout;
        this.onShowResetPassword = onShowResetPassword;
        this.onBackToLogin = onBackToLogin;
    }

    public void navigateToMainApp() {
        if (onLoginSuccess != null) onLoginSuccess.run();
    }

    public void logout() {
        this.currentUser = null;
        save();
        if (onLogout != null) onLogout.run();
    }

    public void navigateToResetPassword() {
        if (onShowResetPassword != null) onShowResetPassword.run();
    }

    public void navigateToLogin() {
        if (onBackToLogin != null) onBackToLogin.run();
    }
}
