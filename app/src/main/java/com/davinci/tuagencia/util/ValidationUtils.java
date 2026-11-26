package com.davinci.tuagencia.util;

import android.text.TextUtils;
import android.util.Patterns;

/**
 * Utilidades para validación de datos de entrada (Consigna del TP: "Validación de entradas").
 */
public class ValidationUtils {

    public static boolean isEmpty(String text) {
        return text == null || text.trim().isEmpty();
    }

    public static boolean isValidEmail(String email) {
        return !TextUtils.isEmpty(email) && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches();
    }

    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }
}
