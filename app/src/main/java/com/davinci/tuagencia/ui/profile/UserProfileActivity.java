package com.davinci.tuagencia.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.AgencyDAO;
import com.davinci.tuagencia.data.AppointmentDAO;
import com.davinci.tuagencia.data.UserDAO;
import com.davinci.tuagencia.model.User;
import com.davinci.tuagencia.ui.appointment.AppointmentsActivity;
import com.davinci.tuagencia.ui.auth.LoginActivity;
import com.davinci.tuagencia.util.AppExecutors;
import com.davinci.tuagencia.util.SessionManager;
import com.davinci.tuagencia.util.ValidationUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

/**
 * Módulo de Gestión de Perfil de Usuario (CRUD Usuarios - Consigna TP).
 * Permite consultar datos, editar perfil, cambiar contraseña y eliminar cuenta de usuario.
 */
public class UserProfileActivity extends AppCompatActivity {

    private Toolbar toolbar;
    private TextView tvEmailHeader, tvProfileRole, tvRegisteredDate;
    private TextInputEditText etName, etPhone;
    private MaterialButton btnUpdateProfile, btnChangePassword, btnLogout, btnDeleteAccount;
    private ProgressBar pbLoading;

    // Componentes para acceso a Mis Turnos
    private MaterialCardView cardProfileAppointments;
    private TextView tvProfileAppointmentsDesc, tvProfileAppointmentsBadge;
    private MaterialButton btnProfileAppointments;

    private UserDAO userDAO;
    private AgencyDAO agencyDAO;
    private AppointmentDAO appointmentDAO;
    private SessionManager sessionManager;
    private User currentUser = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_profile);

        userDAO = new UserDAO(this);
        agencyDAO = new AgencyDAO(this);
        appointmentDAO = new AppointmentDAO(this);
        sessionManager = new SessionManager(this);

        initViews();
        setupToolbar();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserProfile();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarProfile);
        tvEmailHeader = findViewById(R.id.tvProfileUserEmailHeader);
        tvProfileRole = findViewById(R.id.tvProfileRole);
        tvRegisteredDate = findViewById(R.id.tvProfileRegisteredDate);
        etName = findViewById(R.id.etProfileName);
        etPhone = findViewById(R.id.etProfilePhone);
        btnUpdateProfile = findViewById(R.id.btnUpdateProfile);
        btnChangePassword = findViewById(R.id.btnChangePassword);
        btnLogout = findViewById(R.id.btnLogoutProfile);
        btnDeleteAccount = findViewById(R.id.btnDeleteAccount);
        pbLoading = findViewById(R.id.pbProfileLoading);

        cardProfileAppointments = findViewById(R.id.cardProfileAppointments);
        tvProfileAppointmentsDesc = findViewById(R.id.tvProfileAppointmentsDesc);
        tvProfileAppointmentsBadge = findViewById(R.id.tvProfileAppointmentsBadge);
        btnProfileAppointments = findViewById(R.id.btnProfileAppointments);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
    }

    private void setupListeners() {
        // Actualizar datos de perfil (UPDATE)
        btnUpdateProfile.setOnClickListener(v -> performUpdateProfile());

        // Acceso al módulo Mis Turnos (Solicitados para Clientes / Recibidos para Agencias)
        btnProfileAppointments.setOnClickListener(v -> {
            Intent intent = new Intent(UserProfileActivity.this, AppointmentsActivity.class);
            startActivity(intent);
        });

        cardProfileAppointments.setOnClickListener(v -> {
            Intent intent = new Intent(UserProfileActivity.this, AppointmentsActivity.class);
            startActivity(intent);
        });

        // Cambiar contraseña (UPDATE)
        btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());

        // Cerrar sesión
        btnLogout.setOnClickListener(v -> performLogout());

        // Eliminar cuenta de usuario (DELETE)
        btnDeleteAccount.setOnClickListener(v -> confirmDeleteAccount());
    }

    private void loadUserProfile() {
        int userId = sessionManager.getUserId();
        if (userId <= 0) {
            finish();
            return;
        }

        pbLoading.setVisibility(View.VISIBLE);

        // Operación Concurrente con Executors (Clase 11)
        AppExecutors.getInstance().diskIO().execute(() -> {
            currentUser = userDAO.getById(userId);

            int userTurnosCount = 0;
            int pendingCount = 0;
            if (currentUser != null) {
                boolean isAgency = User.ROLE_AGENCIA.equalsIgnoreCase(currentUser.getRol());
                if (isAgency) {
                    pendingCount = appointmentDAO.getPendingCountByAgencyUserId(userId);
                    userTurnosCount = appointmentDAO.getByAgencyUserId(userId).size();
                } else {
                    userTurnosCount = appointmentDAO.getByClientUserId(userId).size();
                }
            }

            final int finalTurnosCount = userTurnosCount;
            final int finalPendingCount = pendingCount;

            AppExecutors.getInstance().mainThread().post(() -> {
                pbLoading.setVisibility(View.GONE);
                if (currentUser != null) {
                    tvEmailHeader.setText(currentUser.getEmail());
                    tvProfileRole.setText(getString(R.string.label_account_role, formatRoleName(currentUser.getRol())));
                    tvRegisteredDate.setText(getString(R.string.label_registered_date, currentUser.getFechaRegistro()));
                    etName.setText(currentUser.getNombre());
                    etPhone.setText(currentUser.getTelefono());

                    // Adaptación dinámica de la sección de turnos según el rol
                    boolean isAgencyUser = User.ROLE_AGENCIA.equalsIgnoreCase(currentUser.getRol());
                    if (isAgencyUser) {
                        tvProfileAppointmentsDesc.setText(R.string.desc_profile_appointments_agency);
                        btnProfileAppointments.setText(R.string.btn_view_agency_appointments);
                        if (finalTurnosCount > 0) {
                            String badgeText = finalPendingCount > 0
                                    ? (finalPendingCount + " PENDIENTE" + (finalPendingCount == 1 ? "" : "S"))
                                    : (finalTurnosCount + " RECIBIDO" + (finalTurnosCount == 1 ? "" : "S"));
                            tvProfileAppointmentsBadge.setText(badgeText);
                            tvProfileAppointmentsBadge.setVisibility(View.VISIBLE);
                        } else {
                            tvProfileAppointmentsBadge.setVisibility(View.GONE);
                        }
                    } else {
                        // Usuario Cliente (Particular)
                        tvProfileAppointmentsDesc.setText(R.string.desc_profile_appointments_client);
                        btnProfileAppointments.setText(R.string.btn_profile_view_appointments);
                        if (finalTurnosCount > 0) {
                            tvProfileAppointmentsBadge.setText(finalTurnosCount + (finalTurnosCount == 1 ? " TURNO" : " TURNOS"));
                            tvProfileAppointmentsBadge.setVisibility(View.VISIBLE);
                        } else {
                            tvProfileAppointmentsBadge.setVisibility(View.GONE);
                        }
                    }
                } else {
                    finish();
                }
            });
        });
    }

    private void performUpdateProfile() {
        if (currentUser == null) return;

        String name = etName.getText() != null ? etName.getText().toString().trim() : "";
        String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";

        if (ValidationUtils.isEmpty(name)) {
            etName.setError(getString(R.string.empty_field_error));
            etName.requestFocus();
            return;
        }

        pbLoading.setVisibility(View.VISIBLE);
        btnUpdateProfile.setEnabled(false);

        AppExecutors.getInstance().diskIO().execute(() -> {
            currentUser.setNombre(name);
            currentUser.setTelefono(phone);
            int rows = userDAO.update(currentUser);

            AppExecutors.getInstance().mainThread().post(() -> {
                pbLoading.setVisibility(View.GONE);
                btnUpdateProfile.setEnabled(true);

                if (rows > 0) {
                    sessionManager.updateUserName(name);
                    Toast.makeText(this, getString(R.string.profile_updated_success), Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, getString(R.string.error_occurred), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void showChangePasswordDialog() {
        if (currentUser == null) return;

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(R.string.dialog_change_pass_title);

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_change_password, null);
        TextInputEditText etOldPass = dialogView.findViewById(R.id.etDialogOldPassword);
        TextInputEditText etNewPass = dialogView.findViewById(R.id.etDialogNewPassword);
        TextInputEditText etConfirmNewPass = dialogView.findViewById(R.id.etDialogConfirmNewPassword);

        builder.setView(dialogView);
        builder.setPositiveButton(R.string.btn_save, (dialog, which) -> {
            // Se sobreescribe en onShowListener para validar sin cerrar el diálogo si hay error
        });
        builder.setNegativeButton(R.string.btn_cancel, null);

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String oldPass = etOldPass.getText() != null ? etOldPass.getText().toString() : "";
            String newPass = etNewPass.getText() != null ? etNewPass.getText().toString() : "";
            String confirmNewPass = etConfirmNewPass.getText() != null ? etConfirmNewPass.getText().toString() : "";

            if (!oldPass.equals(currentUser.getPassword())) {
                etOldPass.setError(getString(R.string.error_old_password_incorrect));
                etOldPass.requestFocus();
                return;
            }

            if (!ValidationUtils.isValidPassword(newPass)) {
                etNewPass.setError(getString(R.string.error_password_length));
                etNewPass.requestFocus();
                return;
            }

            if (!newPass.equals(confirmNewPass)) {
                etConfirmNewPass.setError(getString(R.string.error_passwords_dont_match));
                etConfirmNewPass.requestFocus();
                return;
            }

            AppExecutors.getInstance().diskIO().execute(() -> {
                int rows = userDAO.updatePassword(currentUser.getId(), newPass);
                AppExecutors.getInstance().mainThread().post(() -> {
                    if (rows > 0) {
                        currentUser.setPassword(newPass);
                        Toast.makeText(UserProfileActivity.this, getString(R.string.password_changed_success), Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    } else {
                        Toast.makeText(UserProfileActivity.this, getString(R.string.error_occurred), Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });
    }

    private void confirmDeleteAccount() {
        if (currentUser == null) return;

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_account_title)
                .setMessage(R.string.dialog_delete_account_msg)
                .setPositiveButton(R.string.btn_delete, (dialog, which) -> {
                    pbLoading.setVisibility(View.VISIBLE);

                    AppExecutors.getInstance().diskIO().execute(() -> {
                        if (User.ROLE_AGENCIA.equalsIgnoreCase(currentUser.getRol())) {
                            agencyDAO.deleteByUserId(currentUser.getId());
                        }
                        int rows = userDAO.delete(currentUser.getId());
                        AppExecutors.getInstance().mainThread().post(() -> {
                            if (rows > 0) {
                                sessionManager.logout();
                                Toast.makeText(UserProfileActivity.this, getString(R.string.account_deleted_success), Toast.LENGTH_SHORT).show();

                                Intent intent = new Intent(UserProfileActivity.this, LoginActivity.class);
                                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(intent);
                                finish();
                            } else {
                                pbLoading.setVisibility(View.GONE);
                                Toast.makeText(UserProfileActivity.this, getString(R.string.error_occurred), Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void performLogout() {
        sessionManager.logout();
        Toast.makeText(this, getString(R.string.menu_logout), Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(UserProfileActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private String formatRoleName(String role) {
        if (User.ROLE_ADMIN.equalsIgnoreCase(role)) {
            return getString(R.string.role_label_admin);
        }
        if (User.ROLE_AGENCIA.equalsIgnoreCase(role)) {
            return getString(R.string.role_label_agencia);
        }
        return getString(R.string.role_label_particular);
    }
}
