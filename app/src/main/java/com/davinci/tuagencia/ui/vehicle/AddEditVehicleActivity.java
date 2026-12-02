package com.davinci.tuagencia.ui.vehicle;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.AgencyDAO;
import com.davinci.tuagencia.data.SupabaseConfig;
import com.davinci.tuagencia.data.SupabaseVehicleService;
import com.davinci.tuagencia.data.VehicleDAO;
import com.davinci.tuagencia.model.Agency;
import com.davinci.tuagencia.model.Vehicle;
import com.davinci.tuagencia.util.AppExecutors;
import com.davinci.tuagencia.util.ImageStorageHelper;
import com.davinci.tuagencia.util.SessionManager;
import com.davinci.tuagencia.util.ValidationUtils;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/**
 * Actividad para la publicación (Alta) y modificación (Edición) de un vehículo
 * del stock comercial por parte de un usuario con rol Agencia.
 */
public class AddEditVehicleActivity extends AppCompatActivity {

    public static final String EXTRA_VEHICLE_ID = "extra_vehicle_id";
    public static final String EXTRA_AGENCY_ID = "extra_agency_id";

    private MaterialToolbar toolbar;
    private MaterialCardView cardUploadPhoto;
    private ImageView ivVehiclePhotoPreview;
    private LinearLayout layoutPhotoPlaceholder;
    private TextView tvPhotoBadge;

    private TextInputLayout tilVehicleBrand, tilVehicleModel, tilVehicleVersion;
    private TextInputLayout tilVehicleYear, tilVehicleMileage, tilVehiclePrice;
    private TextInputLayout tilVehicleFuel, tilVehicleColor, tilVehicleDescription;

    private AutoCompleteTextView actvVehicleBrand, actvVehicleFuel;
    private TextInputEditText etVehicleModel, etVehicleVersion, etVehicleYear;
    private TextInputEditText etVehicleMileage, etVehiclePrice, etVehicleColor, etVehicleDescription;

    private MaterialButtonToggleGroup toggleCondition, toggleCurrency, toggleTransmission, toggleStatus;
    private MaterialButton btnCond0km, btnCondUsado;
    private MaterialButton btnCurrencyArs, btnCurrencyUsd;
    private MaterialButton btnTransAuto, btnTransManual;
    private MaterialButton btnStatusDisponible, btnStatusReservado, btnStatusPausado;
    private MaterialButton btnSaveVehicle;

    private VehicleDAO vehicleDAO;
    private AgencyDAO agencyDAO;
    private SessionManager sessionManager;

    private int vehicleId = -1;
    private int currentAgencyId = -1;
    private Vehicle existingVehicle;
    private String currentPhotoPath = "";

    // Launchers para selección de foto (Android Photo Picker con fallback)
    private ActivityResultLauncher<PickVisualMediaRequest> pickMediaLauncher;
    private ActivityResultLauncher<String> getContentLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_vehicle);

        vehicleDAO = new VehicleDAO(this);
        agencyDAO = new AgencyDAO(this);
        sessionManager = new SessionManager(this);

        initViews();
        setupPhotoLaunchers();
        setupToolbar();
        setupDropdowns();
        setupToggleListeners();

        // Recuperar parámetros de Intent
        vehicleId = getIntent().getIntExtra(EXTRA_VEHICLE_ID, -1);
        currentAgencyId = getIntent().getIntExtra(EXTRA_AGENCY_ID, -1);

        resolveAgencyAndLoadVehicle();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarVehicle);
        cardUploadPhoto = findViewById(R.id.cardUploadPhoto);
        ivVehiclePhotoPreview = findViewById(R.id.ivVehiclePhotoPreview);
        layoutPhotoPlaceholder = findViewById(R.id.layoutPhotoPlaceholder);
        tvPhotoBadge = findViewById(R.id.tvPhotoBadge);

        tilVehicleBrand = findViewById(R.id.tilVehicleBrand);
        tilVehicleModel = findViewById(R.id.tilVehicleModel);
        tilVehicleVersion = findViewById(R.id.tilVehicleVersion);
        tilVehicleYear = findViewById(R.id.tilVehicleYear);
        tilVehicleMileage = findViewById(R.id.tilVehicleMileage);
        tilVehiclePrice = findViewById(R.id.tilVehiclePrice);
        tilVehicleFuel = findViewById(R.id.tilVehicleFuel);
        tilVehicleColor = findViewById(R.id.tilVehicleColor);
        tilVehicleDescription = findViewById(R.id.tilVehicleDescription);

        actvVehicleBrand = findViewById(R.id.actvVehicleBrand);
        actvVehicleFuel = findViewById(R.id.actvVehicleFuel);
        etVehicleModel = findViewById(R.id.etVehicleModel);
        etVehicleVersion = findViewById(R.id.etVehicleVersion);
        etVehicleYear = findViewById(R.id.etVehicleYear);
        etVehicleMileage = findViewById(R.id.etVehicleMileage);
        etVehiclePrice = findViewById(R.id.etVehiclePrice);
        etVehicleColor = findViewById(R.id.etVehicleColor);
        etVehicleDescription = findViewById(R.id.etVehicleDescription);

        toggleCondition = findViewById(R.id.toggleCondition);
        btnCond0km = findViewById(R.id.btnCond0km);
        btnCondUsado = findViewById(R.id.btnCondUsado);

        toggleCurrency = findViewById(R.id.toggleCurrency);
        btnCurrencyArs = findViewById(R.id.btnCurrencyArs);
        btnCurrencyUsd = findViewById(R.id.btnCurrencyUsd);

        toggleTransmission = findViewById(R.id.toggleTransmission);
        btnTransAuto = findViewById(R.id.btnTransAuto);
        btnTransManual = findViewById(R.id.btnTransManual);

        toggleStatus = findViewById(R.id.toggleStatus);
        btnStatusDisponible = findViewById(R.id.btnStatusDisponible);
        btnStatusReservado = findViewById(R.id.btnStatusReservado);
        btnStatusPausado = findViewById(R.id.btnStatusPausado);

        btnSaveVehicle = findViewById(R.id.btnSaveVehicle);

        // Click en la tarjeta de foto para abrir galería
        cardUploadPhoto.setOnClickListener(v -> openPhotoPicker());
        btnSaveVehicle.setOnClickListener(v -> saveVehicle());
    }

    private void setupPhotoLaunchers() {
        // Selector moderno oficial de Google (sin permisos requeridos)
        pickMediaLauncher = registerForActivityResult(
                new ActivityResultContracts.PickVisualMedia(),
                uri -> {
                    if (uri != null) {
                        processSelectedImage(uri);
                    }
                }
        );

        // Fallback genérico GetContent
        getContentLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        processSelectedImage(uri);
                    }
                }
        );
    }

    private void openPhotoPicker() {
        try {
            if (ActivityResultContracts.PickVisualMedia.isPhotoPickerAvailable(this)) {
                pickMediaLauncher.launch(new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
            } else {
                getContentLauncher.launch("image/*");
            }
        } catch (Exception e) {
            getContentLauncher.launch("image/*");
        }
    }

    private void processSelectedImage(Uri uri) {
        tvPhotoBadge.setText("Subiendo foto a la nube...");
        btnSaveVehicle.setEnabled(false);
        AppExecutors.getInstance().diskIO().execute(() -> {
            String savedLocalPath = ImageStorageHelper.saveImageToInternalStorage(AddEditVehicleActivity.this, uri);
            if (savedLocalPath == null || savedLocalPath.isEmpty()) {
                AppExecutors.getInstance().mainThread().post(() -> {
                    btnSaveVehicle.setEnabled(true);
                    Toast.makeText(AddEditVehicleActivity.this, "No se pudo procesar la imagen seleccionada", Toast.LENGTH_SHORT).show();
                    tvPhotoBadge.setText(R.string.label_photo_required);
                });
                return;
            }

            // Vista previa inmediata mientras se sube a Supabase Storage
            AppExecutors.getInstance().mainThread().post(() -> displayVehiclePhoto(savedLocalPath));

            String cloudUrl = SupabaseVehicleService.uploadVehiclePhoto(new File(savedLocalPath));
            final boolean uploadedToCloud = (cloudUrl != null && !cloudUrl.isEmpty());
            final String finalPhotoPath = uploadedToCloud ? cloudUrl : savedLocalPath;

            if (uploadedToCloud) {
                // Liberar archivo temporal local ya que la foto quedó persistida en la nube
                ImageStorageHelper.deleteImage(savedLocalPath);
            }

            AppExecutors.getInstance().mainThread().post(() -> {
                btnSaveVehicle.setEnabled(true);
                currentPhotoPath = finalPhotoPath;
                displayVehiclePhoto(finalPhotoPath);
                tvPhotoBadge.setText(uploadedToCloud ? "Foto guardada en la nube" : getString(R.string.label_photo_loaded));
                tvPhotoBadge.setBackgroundResource(R.drawable.bg_badge_new);
                if (!uploadedToCloud) {
                    Toast.makeText(AddEditVehicleActivity.this,
                            "Sin conexión: foto guardada solo localmente", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void displayVehiclePhoto(String path) {
        ivVehiclePhotoPreview.setVisibility(View.VISIBLE);
        layoutPhotoPlaceholder.setVisibility(View.GONE);

        Object source = SupabaseConfig.isCloudUrl(path) ? path : new File(path);
        Glide.with(this)
                .load(source)
                .centerCrop()
                .placeholder(R.drawable.ic_car)
                .error(R.drawable.ic_car)
                .transition(DrawableTransitionOptions.withCrossFade())
                .into(ivVehiclePhotoPreview);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(vehicleId > 0 ? R.string.title_edit_vehicle : R.string.title_add_vehicle);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupDropdowns() {
        // Combustibles
        String[] fuels = new String[]{"Nafta", "Diésel", "Híbrido", "Eléctrico"};
        ArrayAdapter<String> fuelAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, fuels);
        actvVehicleFuel.setAdapter(fuelAdapter);
        actvVehicleFuel.setText(fuels[0], false);
    }

    private void setupToggleListeners() {
        // Toggle Condición (0km vs Usado)
        toggleCondition.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btnCond0km) {
                    etVehicleMileage.setText("0");
                    tilVehicleMileage.setEnabled(false);
                } else {
                    tilVehicleMileage.setEnabled(true);
                    if ("0".equals(readText(etVehicleMileage))) {
                        etVehicleMileage.setText("");
                    }
                }
            }
        });

        // Año por defecto: año en curso
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        if (etVehicleYear.getText() == null || etVehicleYear.getText().toString().isEmpty()) {
            etVehicleYear.setText(String.valueOf(currentYear));
        }
    }

    private void resolveAgencyAndLoadVehicle() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            if (currentAgencyId <= 0) {
                Agency agency = agencyDAO.getByUserId(sessionManager.getUserId());
                if (agency != null) {
                    currentAgencyId = agency.getId();
                }
            }

            // Cargar marcas sugeridas según la concesionaria
            List<String> brands = new ArrayList<>();
            if (currentAgencyId > 0) {
                Agency a = agencyDAO.getById(currentAgencyId);
                if (a != null && a.getMarcas() != null && !a.getMarcas().isEmpty()) {
                    String[] agencyBrands = a.getMarcas().split(",");
                    for (String b : agencyBrands) {
                        String clean = b.trim();
                        if (!clean.isEmpty() && !brands.contains(clean)) {
                            brands.add(clean);
                        }
                    }
                }
            }
            // Complementar con marcas del array general
            String[] defaultBrands = getResources().getStringArray(R.array.marcas_disponibles);
            for (String db : defaultBrands) {
                if (!brands.contains(db)) {
                    brands.add(db);
                }
            }

            // Si es edición, cargar datos del vehículo
            if (vehicleId > 0) {
                existingVehicle = vehicleDAO.getById(vehicleId);
            }

            AppExecutors.getInstance().mainThread().post(() -> {
                ArrayAdapter<String> brandAdapter = new ArrayAdapter<>(AddEditVehicleActivity.this,
                        android.R.layout.simple_dropdown_item_1line, brands);
                actvVehicleBrand.setAdapter(brandAdapter);
                if (!brands.isEmpty() && actvVehicleBrand.getText().toString().isEmpty()) {
                    actvVehicleBrand.setText(brands.get(0), false);
                }

                if (existingVehicle != null) {
                    populateVehicleData(existingVehicle);
                }
            });
        });
    }

    private void populateVehicleData(Vehicle v) {
        actvVehicleBrand.setText(v.getBrand(), false);
        etVehicleModel.setText(v.getModel());
        etVehicleVersion.setText(v.getVersion() != null ? v.getVersion() : "");
        etVehicleYear.setText(String.valueOf(v.getYear()));
        etVehicleMileage.setText(String.valueOf(v.getMileage()));
        etVehiclePrice.setText(String.valueOf((long) v.getPrice()));
        actvVehicleFuel.setText(v.getFuelType(), false);
        etVehicleColor.setText(v.getColor() != null ? v.getColor() : "");
        etVehicleDescription.setText(v.getDescription() != null ? v.getDescription() : "");

        // Condición
        if (Vehicle.CONDITION_0KM.equalsIgnoreCase(v.getCondition())) {
            toggleCondition.check(R.id.btnCond0km);
            tilVehicleMileage.setEnabled(false);
        } else {
            toggleCondition.check(R.id.btnCondUsado);
            tilVehicleMileage.setEnabled(true);
        }

        // Moneda
        if (Vehicle.CURRENCY_USD.equalsIgnoreCase(v.getCurrency())) {
            toggleCurrency.check(R.id.btnCurrencyUsd);
        } else {
            toggleCurrency.check(R.id.btnCurrencyArs);
        }

        // Transmisión
        if (Vehicle.TRANSMISSION_MANUAL.equalsIgnoreCase(v.getTransmission())) {
            toggleTransmission.check(R.id.btnTransManual);
        } else {
            toggleTransmission.check(R.id.btnTransAuto);
        }

        // Estado
        if (Vehicle.STATUS_RESERVADO.equalsIgnoreCase(v.getStatus())) {
            toggleStatus.check(R.id.btnStatusReservado);
        } else if (Vehicle.STATUS_PAUSADO.equalsIgnoreCase(v.getStatus())) {
            toggleStatus.check(R.id.btnStatusPausado);
        } else {
            toggleStatus.check(R.id.btnStatusDisponible);
        }

        // Foto actual
        if (v.getImagePath() != null && !v.getImagePath().isEmpty()) {
            currentPhotoPath = v.getImagePath();
            displayVehiclePhoto(currentPhotoPath);
            tvPhotoBadge.setText(R.string.label_photo_loaded);
        }

        btnSaveVehicle.setText(R.string.btn_save_vehicle_changes);
    }

    private void saveVehicle() {
        clearErrors();

        String brand = readText(actvVehicleBrand);
        String model = readText(etVehicleModel);
        String version = readText(etVehicleVersion);
        String yearStr = readText(etVehicleYear);
        String mileageStr = readText(etVehicleMileage);
        String priceStr = readText(etVehiclePrice);
        String fuel = readText(actvVehicleFuel);
        String color = readText(etVehicleColor);
        String description = readText(etVehicleDescription);

        // Validaciones obligatorias
        if (currentPhotoPath == null || currentPhotoPath.trim().isEmpty()) {
            Toast.makeText(this, R.string.error_vehicle_photo_required, Toast.LENGTH_LONG).show();
            return;
        }

        if (ValidationUtils.isEmpty(brand)) {
            tilVehicleBrand.setError(getString(R.string.error_vehicle_brand_required));
            return;
        }

        if (ValidationUtils.isEmpty(model)) {
            tilVehicleModel.setError(getString(R.string.error_vehicle_model_required));
            return;
        }

        int year;
        try {
            year = Integer.parseInt(yearStr);
            int maxYear = Calendar.getInstance().get(Calendar.YEAR) + 1;
            if (year < 1990 || year > maxYear) {
                tilVehicleYear.setError(getString(R.string.error_vehicle_year_invalid));
                return;
            }
        } catch (Exception e) {
            tilVehicleYear.setError(getString(R.string.error_vehicle_year_invalid));
            return;
        }

        double price;
        try {
            price = Double.parseDouble(priceStr);
            if (price <= 0) {
                tilVehiclePrice.setError(getString(R.string.error_vehicle_price_invalid));
                return;
            }
        } catch (Exception e) {
            tilVehiclePrice.setError(getString(R.string.error_vehicle_price_invalid));
            return;
        }

        boolean is0km = (toggleCondition.getCheckedButtonId() == R.id.btnCond0km);
        int mileage = 0;
        if (!is0km) {
            try {
                if (!ValidationUtils.isEmpty(mileageStr)) {
                    mileage = Integer.parseInt(mileageStr);
                }
            } catch (Exception ignored) {}
        }

        String condition = is0km ? Vehicle.CONDITION_0KM : Vehicle.CONDITION_USADO;
        String currency = (toggleCurrency.getCheckedButtonId() == R.id.btnCurrencyUsd) ? Vehicle.CURRENCY_USD : Vehicle.CURRENCY_ARS;
        String transmission = (toggleTransmission.getCheckedButtonId() == R.id.btnTransManual) ? Vehicle.TRANSMISSION_MANUAL : Vehicle.TRANSMISSION_AUTOMATICA;

        String status = Vehicle.STATUS_DISPONIBLE;
        int checkedStatusId = toggleStatus.getCheckedButtonId();
        if (checkedStatusId == R.id.btnStatusReservado) {
            status = Vehicle.STATUS_RESERVADO;
        } else if (checkedStatusId == R.id.btnStatusPausado) {
            status = Vehicle.STATUS_PAUSADO;
        }

        btnSaveVehicle.setEnabled(false);

        final Vehicle vehicleToSave = (existingVehicle != null) ? existingVehicle : new Vehicle();
        vehicleToSave.setAgencyId(currentAgencyId);
        vehicleToSave.setBrand(brand);
        vehicleToSave.setModel(model);
        vehicleToSave.setVersion(version);
        vehicleToSave.setYear(year);
        vehicleToSave.setPrice(price);
        vehicleToSave.setCurrency(currency);
        vehicleToSave.setMileage(mileage);
        vehicleToSave.setCondition(condition);
        vehicleToSave.setTransmission(transmission);
        vehicleToSave.setFuelType(fuel);
        vehicleToSave.setColor(color);
        vehicleToSave.setImagePath(currentPhotoPath);
        vehicleToSave.setDescription(description);
        vehicleToSave.setStatus(status);

        AppExecutors.getInstance().diskIO().execute(() -> {
            boolean success;
            if (vehicleId > 0) {
                int rows = vehicleDAO.update(vehicleToSave);
                success = rows > 0;
            } else {
                long id = vehicleDAO.insert(vehicleToSave);
                success = id > 0;
            }

            AppExecutors.getInstance().mainThread().post(() -> {
                btnSaveVehicle.setEnabled(true);
                if (success) {
                    Toast.makeText(AddEditVehicleActivity.this,
                            vehicleId > 0 ? R.string.vehicle_updated_success : R.string.vehicle_saved_success,
                            Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                } else {
                    Toast.makeText(AddEditVehicleActivity.this, R.string.error_occurred, Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void clearErrors() {
        tilVehicleBrand.setError(null);
        tilVehicleModel.setError(null);
        tilVehicleYear.setError(null);
        tilVehiclePrice.setError(null);
    }

    private String readText(TextView tv) {
        return tv.getText() != null ? tv.getText().toString().trim() : "";
    }
}
