package com.davinci.tuagencia.ui.auth;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.davinci.tuagencia.R;
import com.davinci.tuagencia.ui.main.MainActivity;
import com.davinci.tuagencia.util.AppExecutors;
import com.davinci.tuagencia.util.SessionManager;

/**
 * Pantalla de bienvenida (Splash Screen).
 * Verifica si existe una sesión previa recordada en SharedPreferences (Clase 09).
 */
public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        SessionManager sessionManager = new SessionManager(this);

        // Retardo simulado en hilo secundario para mostrar la bienvenida sin trabar la UI
        AppExecutors.getInstance().diskIO().execute(() -> {
            try {
                Thread.sleep(1200);
            } catch (InterruptedException ignored) {
            }

            AppExecutors.getInstance().mainThread().post(() -> {
                Intent intent;
                if (sessionManager.isLoggedIn() && sessionManager.isRememberMe()) {
                    intent = new Intent(SplashActivity.this, MainActivity.class);
                } else {
                    intent = new Intent(SplashActivity.this, LoginActivity.class);
                }
                startActivity(intent);
                finish();
            });
        });
    }
}
