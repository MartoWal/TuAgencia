package com.davinci.tuagencia.ui.agency;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.AgencyDAO;
import com.davinci.tuagencia.model.Agency;
import com.davinci.tuagencia.util.AppExecutors;
import com.davinci.tuagencia.util.GeoLocationHelper;
import com.davinci.tuagencia.util.SessionManager;
import com.davinci.tuagencia.util.ValidationUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Pantalla de Alta y Edición de Concesionarias (CRUD).
 * Resuelve y autocompleta automáticamente las coordenadas geográficas a partir
 * de la dirección, localidad y provincia sin requerir ingreso manual por parte del usuario.
 */
public class AddEditAgencyActivity extends AppCompatActivity {

    public static final String EXTRA_AGENCY_ID = "AGENCY_ID";

    private Toolbar toolbar;
    private TextInputEditText etName, etLegalName, etCuit, etAddress, etCity, etPhone, etEmail, etWeb;
    private Spinner spinnerProvince;
    private RadioGroup rgFleetType;
    private RadioButton rbFleetBoth, rbFleetNew, rbFleetUsed;
    private MaterialButton btnSelectBrands, btnSave;
    private TextView tvBrandsSummary;
    private View layoutAgencyRatingInput;
    private RatingBar ratingBar;
    private ProgressBar pbLoading;

    private AgencyDAO agencyDAO;
    private SessionManager sessionManager;
    private int editingAgencyId = -1;
    private Agency editingAgency = null;

    private String[] availableBrands;
    private boolean[] selectedBrandsArray;
    private final List<String> selectedBrandsList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_agency);

        agencyDAO = new AgencyDAO(this);
        sessionManager = new SessionManager(this);

        if (sessionManager.isParticular()) {
            Toast.makeText(this, getString(R.string.error_occurred), Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        setupToolbar();
        setupProvinceSpinner();
        setupBrandsSelector();

        // Verificar si se abrió en modo edición
        if (getIntent().hasExtra(EXTRA_AGENCY_ID)) {
            editingAgencyId = getIntent().getIntExtra(EXTRA_AGENCY_ID, -1);
            if (editingAgencyId > 0) {
                loadExistingAgency();
            }
        }

        btnSave.setOnClickListener(v -> saveAgency());
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarAddEdit);
        etName = findViewById(R.id.etAgencyName);
        etLegalName = findViewById(R.id.etAgencyLegalName);
        etCuit = findViewById(R.id.etAgencyCuit);
        etAddress = findViewById(R.id.etAgencyAddress);
        etCity = findViewById(R.id.etAgencyCity);
        spinnerProvince = findViewById(R.id.spinnerAgencyProvince);
        etPhone = findViewById(R.id.etAgencyPhone);
        etEmail = findViewById(R.id.etAgencyEmail);
        etWeb = findViewById(R.id.etAgencyWeb);
        rgFleetType = findViewById(R.id.rgFleetType);
        rbFleetBoth = findViewById(R.id.rbFleetBoth);
        rbFleetNew = findViewById(R.id.rbFleetNew);
        rbFleetUsed = findViewById(R.id.rbFleetUsed);
        btnSelectBrands = findViewById(R.id.btnSelectBrands);
        tvBrandsSummary = findViewById(R.id.tvSelectedBrandsSummary);
        layoutAgencyRatingInput = findViewById(R.id.layoutAgencyRatingInput);
        ratingBar = findViewById(R.id.ratingBarAgency);
        btnSave = findViewById(R.id.btnSaveAgency);
        pbLoading = findViewById(R.id.pbAddEditLoading);

        // Solo el rol ADMIN puede editar manualmente la calificación de una agencia
        if (layoutAgencyRatingInput != null) {
            layoutAgencyRatingInput.setVisibility(sessionManager.isAdmin() ? View.VISIBLE : View.GONE);
        }
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
            getSupportActionBar().setTitle(editingAgencyId > 0 ? R.string.title_edit_agency : R.string.title_add_agency);
        }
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
            builder.setMultiChoiceItems(availableBrands, selectedBrandsArray, (dialog, which, isChecked) -> {
                selectedBrandsArray[which] = isChecked;
            });

            builder.setPositiveButton(R.string.btn_accept, (dialog, which) -> {
                selectedBrandsList.clear();
                for (int i = 0; i < availableBrands.length; i++) {
                    if (selectedBrandsArray[i]) {
                        selectedBrandsList.add(availableBrands[i]);
                    }
                }
                updateBrandsSummaryText();
            });

            builder.setNegativeButton(R.string.btn_cancel, null);
            builder.show();
        });
    }

    private void updateBrandsSummaryText() {
        if (selectedBrandsList.isEmpty()) {
            tvBrandsSummary.setText("");
        } else {
            String joined = String.join(", ", selectedBrandsList);
            tvBrandsSummary.setText(getString(R.string.selected_brands_prefix, joined));
        }
    }

    private void loadExistingAgency() {
        pbLoading.setVisibility(View.VISIBLE);

        AppExecutors.getInstance().diskIO().execute(() -> {
            editingAgency = agencyDAO.getById(editingAgencyId);

            AppExecutors.getInstance().mainThread().post(() -> {
                pbLoading.setVisibility(View.GONE);
                if (editingAgency != null) {
                    if (getSupportActionBar() != null) {
                        getSupportActionBar().setTitle(R.string.title_edit_agency);
                    }

                    etName.setText(editingAgency.getNombre());
                    etLegalName.setText(editingAgency.getRazonSocial());
                    etCuit.setText(editingAgency.getCuit());
                    etAddress.setText(editingAgency.getDireccion());
                    etCity.setText(editingAgency.getCiudad());
                    etPhone.setText(editingAgency.getTelefono());
                    etEmail.setText(editingAgency.getEmail());
                    etWeb.setText(editingAgency.getWeb());
                    ratingBar.setRating(editingAgency.getCalificacion());

                    // Seleccionar provincia en el spinner
                    String prov = editingAgency.getProvincia();
                    String[] provinces = getResources().getStringArray(R.array.provincias_argentinas);
                    for (int i = 0; i < provinces.length; i++) {
                        if (provinces[i].equalsIgnoreCase(prov)) {
                            spinnerProvince.setSelection(i);
                            break;
                        }
                    }

                    // Seleccionar tipo de flota
                    String tipo = editingAgency.getTipoVehiculos();
                    if (tipo != null && tipo.contains("0km") && !tipo.contains("Usados")) {
                        rbFleetNew.setChecked(true);
                    } else if (tipo != null && tipo.contains("Usados") && !tipo.contains("0km")) {
                        rbFleetUsed.setChecked(true);
                    } else {
                        rbFleetBoth.setChecked(true);
                    }

                    // Pre-seleccionar marcas
                    String savedBrands = editingAgency.getMarcas();
                    if (savedBrands != null) {
                        List<String> list = Arrays.asList(savedBrands.split(", "));
                        selectedBrandsList.clear();
                        for (int i = 0; i < availableBrands.length; i++) {
                            if (list.contains(availableBrands[i])) {
                                selectedBrandsArray[i] = true;
                                selectedBrandsList.add(availableBrands[i]);
                            } else {
                                selectedBrandsArray[i] = false;
                            }
                        }
                        updateBrandsSummaryText();
                    }
                }
            });
        });
    }

    private void saveAgency() {
        String name = etName.getText() != null ? etName.getText().toString().trim() : "";
        String legalName = etLegalName.getText() != null ? etLegalName.getText().toString().trim() : "";
        String cuit = etCuit.getText() != null ? etCuit.getText().toString().trim() : "";
        String address = etAddress.getText() != null ? etAddress.getText().toString().trim() : "";
        String city = etCity.getText() != null ? etCity.getText().toString().trim() : "";
        String province = spinnerProvince.getSelectedItem() != null ? spinnerProvince.getSelectedItem().toString() : "";
        String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String web = etWeb.getText() != null ? etWeb.getText().toString().trim() : "";
        final boolean isAdmin = sessionManager.isAdmin();
        final float adminRating = isAdmin ? ratingBar.getRating() : 0.0f;

        // Validaciones de entrada obligatorias
        if (ValidationUtils.isEmpty(name)) {
            etName.setError(getString(R.string.empty_field_error));
            etName.requestFocus();
            return;
        }

        if (ValidationUtils.isEmpty(address)) {
            etAddress.setError(getString(R.string.empty_field_error));
            etAddress.requestFocus();
            return;
        }

        if (ValidationUtils.isEmpty(city)) {
            etCity.setError(getString(R.string.empty_field_error));
            etCity.requestFocus();
            return;
        }

        if (selectedBrandsList.isEmpty()) {
            Toast.makeText(this, getString(R.string.agency_error_no_brand), Toast.LENGTH_SHORT).show();
            return;
        }

        String brands = String.join(", ", selectedBrandsList);

        // Determinación del tipo de flota
        String fleetType = getString(R.string.radio_type_both);
        int selectedRadioId = rgFleetType.getCheckedRadioButtonId();
        if (selectedRadioId == R.id.rbFleetNew) {
            fleetType = getString(R.string.radio_type_new);
        } else if (selectedRadioId == R.id.rbFleetUsed) {
            fleetType = getString(R.string.radio_type_used);
        }

        pbLoading.setVisibility(View.VISIBLE);
        btnSave.setEnabled(false);

        // Operación Concurrente con Executors (Clase 11)
        final String finalFleetType = fleetType;
        AppExecutors.getInstance().diskIO().execute(() -> {
            // Autocompletado automático de coordenadas geográficas en segundo plano
            double[] coords = GeoLocationHelper.resolveCoordinates(
                    AddEditAgencyActivity.this, address, city, province);

            double lat = coords[0];
            double lng = coords[1];

            boolean success;
            if (editingAgencyId > 0 && editingAgency != null) {
                // Actualizar registro existente (UPDATE)
                editingAgency.setNombre(name);
                editingAgency.setRazonSocial(legalName);
                editingAgency.setCuit(cuit);
                editingAgency.setDireccion(address);
                editingAgency.setCiudad(city);
                editingAgency.setProvincia(province);
                editingAgency.setTelefono(phone);
                editingAgency.setEmail(email);
                editingAgency.setWeb(web);
                editingAgency.setLatitud(lat);
                editingAgency.setLongitud(lng);
                editingAgency.setMarcas(brands);
                editingAgency.setTipoVehiculos(finalFleetType);
                if (isAdmin) {
                    editingAgency.setCalificacion(adminRating);
                }

                int rowsAffected = agencyDAO.update(editingAgency);
                success = (rowsAffected > 0);
            } else {
                // Insertar nuevo registro (CREATE)
                String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
                Agency newAgency = new Agency(name, legalName, cuit, address, city, province,
                        phone, email, web, lat, lng, brands, finalFleetType, adminRating, currentDate,
                        sessionManager.getUserId());

                long newId = agencyDAO.insert(newAgency);
                success = (newId > 0);
            }

            AppExecutors.getInstance().mainThread().post(() -> {
                pbLoading.setVisibility(View.GONE);
                btnSave.setEnabled(true);

                if (success) {
                    Toast.makeText(AddEditAgencyActivity.this, getString(R.string.agency_saved_success), Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(AddEditAgencyActivity.this, getString(R.string.error_occurred), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
