package com.davinci.tuagencia.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.UserDAO;
import com.davinci.tuagencia.model.User;
import com.davinci.tuagencia.ui.main.MainActivity;
import com.davinci.tuagencia.util.AppExecutors;
import com.davinci.tuagencia.util.SessionManager;
import com.davinci.tuagencia.util.ValidationUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

/**
 * Pantalla de Inicio de Sesión (Login) con persistencia en SharedPreferences
 * y consultas concurrentes a SQLite con Executors (Clase 09 y 11).
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private CheckBox cbRememberMe;
    private MaterialButton btnLogin;
    private ProgressBar pbLoading;
    private TextView tvGoToRegister;

    private UserDAO userDAO;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        userDAO = new UserDAO(this);
        sessionManager = new SessionManager(this);

        initViews();
        setupListeners();
    }

    private void initViews() {
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        cbRememberMe = findViewById(R.id.cbRememberMe);
        btnLogin = findViewById(R.id.btnLogin);
        pbLoading = findViewById(R.id.pbLoginLoading);
        tvGoToRegister = findViewById(R.id.tvGoToRegister);
    }

    private void setupListeners() {
        btnLogin.setOnClickListener(v -> performLogin());

        tvGoToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    private void performLogin() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

        // Validaciones de entrada (Consigna TP)
        if (ValidationUtils.isEmpty(email)) {
            etEmail.setError(getString(R.string.empty_field_error));
            etEmail.requestFocus();
            return;
        }

        if (!ValidationUtils.isValidEmail(email)) {
            etEmail.setError(getString(R.string.error_email_invalid));
            etEmail.requestFocus();
            return;
        }

        if (ValidationUtils.isEmpty(password)) {
            etPassword.setError(getString(R.string.empty_field_error));
            etPassword.requestFocus();
            return;
        }

        setLoading(true);

        // Operación de Base de Datos en Hilo Secundario con Executors (Clase 11)
        AppExecutors.getInstance().diskIO().execute(() -> {
            User user = userDAO.authenticate(email, password);

            AppExecutors.getInstance().mainThread().post(() -> {
                setLoading(false);

                if (user != null) {
                    boolean remember = cbRememberMe.isChecked();
                    sessionManager.createLoginSession(user.getId(), user.getNombre(), user.getEmail(), user.getRol(), remember);

                    Toast.makeText(LoginActivity.this, getString(R.string.login_success), Toast.LENGTH_SHORT).show();

                    Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                    startActivity(intent);
                    finish();
                } else {
                    Snackbar.make(btnLogin, getString(R.string.login_error_credentials), Snackbar.LENGTH_LONG)
                            .setBackgroundTint(getColor(R.color.error))
                            .show();
                }
            });
        });
    }

    private void setLoading(boolean isLoading) {
        pbLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!isLoading);
    }
}
