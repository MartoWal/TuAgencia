package com.davinci.tuagencia.ui.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.AgencyDAO;
import com.davinci.tuagencia.data.UserDAO;
import com.davinci.tuagencia.model.Agency;
import com.davinci.tuagencia.model.User;
import com.davinci.tuagencia.util.AppExecutors;
import com.davinci.tuagencia.util.GeoLocationHelper;
import com.davinci.tuagencia.util.ValidationUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Pantalla de Registro de nuevos usuarios con diferenciación de roles (Particular vs Agencia),
 * validación estricta anti-duplicados y ejecución asíncrona mediante Executors (Clase 09 y 11).
 */
public class RegisterActivity extends AppCompatActivity {

    private RadioGroup rgRole, rgFleetType;
    private RadioButton rbRoleAgencia, rbFleetNew, rbFleetUsed;
    private TextView tvRoleDescription, tvSelectedBrands, tvGoToLogin;
    private LinearLayout layoutAgencyFields;

    private TextInputEditText etName, etEmail, etPhone, etPassword, etConfirmPassword;
    private TextInputEditText etAgencyName, etLegalName, etCuit, etAddress, etCity, etWeb;
    private Spinner spinnerProvince;
    private MaterialButton btnSelectBrands, btnRegister;
    private ProgressBar pbLoading;

    private UserDAO userDAO;
    private AgencyDAO agencyDAO;

    private String[] availableBrands;
    private boolean[] selectedBrandsArray;
    private final List<String> selectedBrandsList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        userDAO = new UserDAO(this);
        agencyDAO = new AgencyDAO(this);

        initViews();
        setupRoleSelector();
        setupProvinceSpinner();
        setupBrandsSelector();
        setupListeners();
    }

    private void initViews() {
        rgRole = findViewById(R.id.rgRegisterRole);
        rbRoleAgencia = findViewById(R.id.rbRoleAgencia);
        tvRoleDescription = findViewById(R.id.tvRoleDescription);
        layoutAgencyFields = findViewById(R.id.layoutRegAgencyFields);

        etName = findViewById(R.id.etRegName);
        etEmail = findViewById(R.id.etRegEmail);
        etPhone = findViewById(R.id.etRegPhone);
        etPassword = findViewById(R.id.etRegPassword);
        etConfirmPassword = findViewById(R.id.etRegConfirmPassword);

        etAgencyName = findViewById(R.id.etRegAgencyName);
        etLegalName = findViewById(R.id.etRegLegalName);
        etCuit = findViewById(R.id.etRegCuit);
        etAddress = findViewById(R.id.etRegAddress);
        etCity = findViewById(R.id.etRegCity);
        spinnerProvince = findViewById(R.id.spinnerRegProvince);
        etWeb = findViewById(R.id.etRegWeb);
        rgFleetType = findViewById(R.id.rgRegFleetType);
        rbFleetNew = findViewById(R.id.rbRegFleetNew);
        rbFleetUsed = findViewById(R.id.rbRegFleetUsed);
        btnSelectBrands = findViewById(R.id.btnRegSelectBrands);
        tvSelectedBrands = findViewById(R.id.tvRegSelectedBrands);

        btnRegister = findViewById(R.id.btnRegister);
        pbLoading = findViewById(R.id.pbRegLoading);
        tvGoToLogin = findViewById(R.id.tvGoToLogin);
    }

    private void setupRoleSelector() {
        rgRole.setOnCheckedChangeListener((group, checkedId) -> {
            boolean isAgency = (checkedId == R.id.rbRoleAgencia);
            layoutAgencyFields.setVisibility(isAgency ? View.VISIBLE : View.GONE);
            tvRoleDescription.setText(isAgency ? R.string.role_agencia_desc : R.string.role_particular_desc);
        });
    }

    private void setupProvinceSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.provincias_argentinas, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerProvince.setAdapter(adapter);
    }

    private void setupBrandsSelector() {
        availableBrands = getResources().getStringArray(R.array.marcas_disponibles);
        selectedBrandsArray = new boolean[availableBrands.length];

        btnSelectBrands.setOnClickListener(v -> {
            MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
            builder.setTitle(R.string.label_brands);
            builder.setMultiChoiceItems(availableBrands, selectedBrandsArray,
                    (dialog, which, isChecked) -> selectedBrandsArray[which] = isChecked);

            builder.setPositiveButton(R.string.btn_accept, (dialog, which) -> {
                selectedBrandsList.clear();
                for (int i = 0; i < availableBrands.length; i++) {
                    if (selectedBrandsArray[i]) {
                        selectedBrandsList.add(availableBrands[i]);
                    }
                }
                tvSelectedBrands.setText(selectedBrandsList.isEmpty()
                        ? ""
                        : getString(R.string.selected_brands_prefix, String.join(", ", selectedBrandsList)));
            });
            builder.setNegativeButton(R.string.btn_cancel, null);
            builder.show();
        });
    }

    private void setupListeners() {
        btnRegister.setOnClickListener(v -> performRegistration());
        tvGoToLogin.setOnClickListener(v -> finish());
    }

    private void performRegistration() {
        String name = readText(etName);
        String email = readText(etEmail);
        String phone = readText(etPhone);
        String password = etPassword.getText() != null ? etPassword.getText().toString() : "";
        String confirmPassword = etConfirmPassword.getText() != null ? etConfirmPassword.getText().toString() : "";

        if (!validateAccountInputs(name, email, password, confirmPassword)) {
            return;
        }

        boolean isAgencyRole = rbRoleAgencia.isChecked();
        String agencyName = readText(etAgencyName);
        String legalName = readText(etLegalName);
        String cuit = readText(etCuit);
        String address = readText(etAddress);
        String city = readText(etCity);
        String province = spinnerProvince.getSelectedItem() != null
                ? spinnerProvince.getSelectedItem().toString() : "";
        String web = readText(etWeb);

        if (isAgencyRole && !validateAgencyInputs(agencyName, address, city)) {
            return;
        }

        String brands = isAgencyRole ? String.join(", ", selectedBrandsList) : "";
        String fleetType = resolveSelectedFleetType();

        setLoading(true);

        // Operación Concurrente con Executors (Clase 11)
        AppExecutors.getInstance().diskIO().execute(() -> {
            if (userDAO.isEmailTaken(email)) {
                AppExecutors.getInstance().mainThread().post(() -> {
                    setLoading(false);
                    Snackbar.make(btnRegister, getString(R.string.error_email_already_registered), Snackbar.LENGTH_LONG)
                            .setBackgroundTint(getColor(R.color.error))
                            .show();
                    etEmail.setError(getString(R.string.error_email_already_registered));
                    etEmail.requestFocus();
                });
                return;
            }

            String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
            String role = isAgencyRole ? User.ROLE_AGENCIA : User.ROLE_PARTICULAR;

            double[] coords = isAgencyRole
                    ? GeoLocationHelper.resolveCoordinates(RegisterActivity.this, address, city, province)
                    : new double[]{0.0, 0.0};

            User newUser = new User(name, email, password, phone, role, currentDate);
            long newUserId = userDAO.insert(newUser);

            boolean allSaved = newUserId > 0;
            if (allSaved && isAgencyRole) {
                Agency newAgency = new Agency(
                        agencyName, legalName, cuit, address, city, province,
                        phone, email, web, coords[0], coords[1],
                        brands, fleetType, 0.0f, currentDate, (int) newUserId
                );
                long newAgencyId = agencyDAO.insert(newAgency);
                if (newAgencyId <= 0) {
                    userDAO.delete((int) newUserId);
                    allSaved = false;
                }
            }

            final boolean finalSuccess = allSaved;
            AppExecutors.getInstance().mainThread().post(() -> {
                setLoading(false);
                if (finalSuccess) {
                    int successMsg = isAgencyRole ? R.string.register_agency_success : R.string.register_success;
                    Toast.makeText(RegisterActivity.this, getString(successMsg), Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    Snackbar.make(btnRegister, getString(R.string.error_occurred), Snackbar.LENGTH_LONG)
                            .setBackgroundTint(getColor(R.color.error))
                            .show();
                }
            });
        });
    }

    private boolean validateAccountInputs(String name, String email, String password, String confirmPassword) {
        if (ValidationUtils.isEmpty(name)) {
            etName.setError(getString(R.string.empty_field_error));
            etName.requestFocus();
            return false;
        }
        if (ValidationUtils.isEmpty(email)) {
            etEmail.setError(getString(R.string.empty_field_error));
            etEmail.requestFocus();
            return false;
        }
        if (!ValidationUtils.isValidEmail(email)) {
            etEmail.setError(getString(R.string.error_email_invalid));
            etEmail.requestFocus();
            return false;
        }
        if (!ValidationUtils.isValidPassword(password)) {
            etPassword.setError(getString(R.string.error_password_length));
            etPassword.requestFocus();
            return false;
        }
        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError(getString(R.string.error_passwords_dont_match));
            etConfirmPassword.requestFocus();
            return false;
        }
        return true;
    }

    private boolean validateAgencyInputs(String agencyName, String address, String city) {
        if (ValidationUtils.isEmpty(agencyName)) {
            etAgencyName.setError(getString(R.string.empty_field_error));
            etAgencyName.requestFocus();
            return false;
        }
        if (ValidationUtils.isEmpty(address)) {
            etAddress.setError(getString(R.string.empty_field_error));
            etAddress.requestFocus();
            return false;
        }
        if (ValidationUtils.isEmpty(city)) {
            etCity.setError(getString(R.string.empty_field_error));
            etCity.requestFocus();
            return false;
        }
        if (selectedBrandsList.isEmpty()) {
            Toast.makeText(this, getString(R.string.agency_error_no_brand), Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private String resolveSelectedFleetType() {
        if (rbFleetNew.isChecked()) {
            return getString(R.string.radio_type_new);
        }
        if (rbFleetUsed.isChecked()) {
            return getString(R.string.radio_type_used);
        }
        return getString(R.string.radio_type_both);
    }

    private String readText(TextInputEditText input) {
        return input.getText() != null ? input.getText().toString().trim() : "";
    }

    private void setLoading(boolean isLoading) {
        pbLoading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!isLoading);
    }
}
