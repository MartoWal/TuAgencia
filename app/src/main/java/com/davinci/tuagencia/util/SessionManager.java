package com.davinci.tuagencia.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.davinci.tuagencia.model.User;

/**
 * Gestor de preferencias y sesión de usuario mediante SharedPreferences (Clase 09).
 * Permite recordar la sesión activa del usuario entre reinicios de la app.
 */
public class SessionManager {

    private static final String PREF_NAME = "TuAgenciaSessionPrefs";
    private static final String KEY_IS_LOGGED_IN = "isLoggedIn";
    private static final String KEY_REMEMBER_ME = "rememberMe";
    private static final String KEY_USER_ID = "userId";
    private static final String KEY_USER_NAME = "userName";
    private static final String KEY_USER_EMAIL = "userEmail";
    private static final String KEY_USER_ROLE = "userRole";

    private final SharedPreferences pref;
    private final SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        pref = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = pref.edit();
    }

    /**
     * Guarda la sesión del usuario tras un login o registro exitoso.
     */
    public void createLoginSession(int userId, String name, String email, String role, boolean rememberMe) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putBoolean(KEY_REMEMBER_ME, rememberMe);
        editor.putInt(KEY_USER_ID, userId);
        editor.putString(KEY_USER_NAME, name);
        editor.putString(KEY_USER_EMAIL, email);
        editor.putString(KEY_USER_ROLE, role != null ? role : User.ROLE_PARTICULAR);
        editor.apply();
    }

    public boolean isLoggedIn() {
        return pref.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public boolean isRememberMe() {
        return pref.getBoolean(KEY_REMEMBER_ME, false);
    }

    public int getUserId() {
        return pref.getInt(KEY_USER_ID, -1);
    }

    public String getUserName() {
        return pref.getString(KEY_USER_NAME, "");
    }

    public String getUserEmail() {
        return pref.getString(KEY_USER_EMAIL, "");
    }

    public String getUserRole() {
        return pref.getString(KEY_USER_ROLE, User.ROLE_PARTICULAR);
    }

    public boolean isAdmin() {
        return User.ROLE_ADMIN.equalsIgnoreCase(getUserRole());
    }

    public boolean isAgency() {
        return User.ROLE_AGENCIA.equalsIgnoreCase(getUserRole());
    }

    public boolean isParticular() {
        return User.ROLE_PARTICULAR.equalsIgnoreCase(getUserRole());
    }

    public void updateUserName(String newName) {
        editor.putString(KEY_USER_NAME, newName);
        editor.apply();
    }

    /**
     * Cierra la sesión activa y limpia las preferencias almacenadas.
     */
    public void logout() {
        editor.clear();
        editor.apply();
    }
}
