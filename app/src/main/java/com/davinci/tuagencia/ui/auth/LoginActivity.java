package com.davinci.tuagencia.ui.auth;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.SupabaseAuthService;
import com.davinci.tuagencia.data.SupabaseConfig;
import com.davinci.tuagencia.data.UserDAO;
import com.davinci.tuagencia.model.User;
import com.davinci.tuagencia.ui.main.MainActivity;
import com.davinci.tuagencia.util.AppExecutors;
import com.davinci.tuagencia.util.SessionManager;
import com.davinci.tuagencia.util.ValidationUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/**
 * Pantalla de Inicio de Sesión (Login) con persistencia en SharedPreferences,
 * consultas concurrentes a SQLite con Executors (Clase 09 y 11) y
 * autenticación real con cuenta de Google mediante Supabase OAuth.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private CheckBox cbRememberMe;
    private MaterialButton btnLogin, btnGoogleSignIn;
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
        handleOAuthCallbackIfPresent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleOAuthCallbackIfPresent(intent);
    }

    private void initViews() {
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        cbRememberMe = findViewById(R.id.cbRememberMe);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        pbLoading = findViewById(R.id.pbLoginLoading);
        tvGoToRegister = findViewById(R.id.tvGoToRegister);
    }

    private void setupListeners() {
        btnLogin.setOnClickListener(v -> performLogin());
        btnGoogleSignIn.setOnClickListener(v -> startGoogleOAuthLogin());

        tvGoToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    private void startGoogleOAuthLogin() {
        try {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(SupabaseConfig.getGoogleOAuthUrl()));
            startActivity(browserIntent);
        } catch (Exception e) {
            Snackbar.make(btnGoogleSignIn, getString(R.string.browser_error), Snackbar.LENGTH_LONG)
                    .setBackgroundTint(getColor(R.color.error))
                    .show();
        }
    }

    private void handleOAuthCallbackIfPresent(Intent intent) {
        if (intent == null || intent.getData() == null) return;
        Uri data = intent.getData();
        if (!"com.davinci.tuagencia".equalsIgnoreCase(data.getScheme())
                || !"login-callback".equalsIgnoreCase(data.getHost())) {
            return;
        }

        // Limpiar el data del intent para no reprocesarlo
        intent.setData(null);

        Map<String, String> params = SupabaseAuthService.parseCallbackParams(data);
        String errorDesc = params.get("error_description");
        if (errorDesc != null && !errorDesc.isEmpty()) {
            Snackbar.make(btnGoogleSignIn, getString(R.string.google_login_error) + ": " + errorDesc, Snackbar.LENGTH_LONG)
                    .setBackgroundTint(getColor(R.color.error))
                    .show();
            return;
        }

        String accessToken = params.get("access_token");
        if (accessToken == null || accessToken.trim().isEmpty()) {
            Snackbar.make(btnGoogleSignIn, getString(R.string.google_login_error), Snackbar.LENGTH_LONG)
                    .setBackgroundTint(getColor(R.color.error))
                    .show();
            return;
        }

        setLoading(true);
        AppExecutors.getInstance().diskIO().execute(() -> {
            SupabaseAuthService.GoogleUserProfile profile = SupabaseAuthService.fetchGoogleUserProfile(accessToken);
            if (profile == null) {
                AppExecutors.getInstance().mainThread().post(() -> {
                    setLoading(false);
                    Snackbar.make(btnGoogleSignIn, getString(R.string.google_login_error), Snackbar.LENGTH_LONG)
                            .setBackgroundTint(getColor(R.color.error))
                            .show();
                });
                return;
            }

            User existingUser = userDAO.getByEmail(profile.email);
            AppExecutors.getInstance().mainThread().post(() -> {
                setLoading(false);
                if (existingUser != null) {
                    completeUserSession(existingUser);
                } else {
                    showFirstTimeGoogleRoleDialog(profile);
                }
            });
        });
    }

    private void showFirstTimeGoogleRoleDialog(SupabaseAuthService.GoogleUserProfile profile) {
        final String[] options = new String[]{
                getString(R.string.google_role_option_client),
                getString(R.string.google_role_option_agency)
        };
        final int[] selectedIndex = {0};

        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.google_role_dialog_title, profile.fullName))
                .setCancelable(false)
                .setSingleChoiceItems(options, 0, (dialog, which) -> selectedIndex[0] = which)
                .setPositiveButton(R.string.btn_accept, (dialog, which) -> {
                    String chosenRole = (selectedIndex[0] == 1) ? User.ROLE_AGENCIA : User.ROLE_PARTICULAR;
                    registerGoogleUserAndLogin(profile, chosenRole);
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void registerGoogleUserAndLogin(SupabaseAuthService.GoogleUserProfile profile, String role) {
        setLoading(true);
        AppExecutors.getInstance().diskIO().execute(() -> {
            String now = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
            User newUser = new User(profile.fullName, profile.email, "GOOGLE_OAUTH_USER", "", role, now);
            long newId = userDAO.insert(newUser);
            User createdUser = newId > 0 ? userDAO.getById((int) newId) : userDAO.getByEmail(profile.email);

            AppExecutors.getInstance().mainThread().post(() -> {
                setLoading(false);
                if (createdUser != null) {
                    completeUserSession(createdUser);
                } else {
                    Snackbar.make(btnGoogleSignIn, getString(R.string.google_login_error), Snackbar.LENGTH_LONG)
                            .setBackgroundTint(getColor(R.color.error))
                            .show();
                }
            });
        });
    }

    private void completeUserSession(User user) {
        boolean remember = cbRememberMe.isChecked();
        sessionManager.createLoginSession(user.getId(), user.getNombre(), user.getEmail(), user.getRol(), remember);
        Toast.makeText(LoginActivity.this, getString(R.string.google_login_welcome, user.getNombre()), Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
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
        if (btnGoogleSignIn != null) {
            btnGoogleSignIn.setEnabled(!isLoading);
        }
    }
}
