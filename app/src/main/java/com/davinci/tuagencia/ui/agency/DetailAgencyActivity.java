package com.davinci.tuagencia.ui.agency;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.AgencyDAO;
import com.davinci.tuagencia.data.AgencyRatingDAO;
import com.davinci.tuagencia.data.AppointmentDAO;
import com.davinci.tuagencia.data.VehicleDAO;
import com.davinci.tuagencia.model.Agency;
import com.davinci.tuagencia.model.AgencyRating;
import com.davinci.tuagencia.model.Vehicle;
import com.davinci.tuagencia.ui.appointment.AppointmentsActivity;
import com.davinci.tuagencia.ui.appointment.RequestAppointmentActivity;
import com.davinci.tuagencia.ui.vehicle.AgencyStockActivity;
import com.davinci.tuagencia.ui.vehicle.VehicleAdapter;
import com.davinci.tuagencia.util.AppExecutors;
import com.davinci.tuagencia.util.GeoLocationHelper;
import com.davinci.tuagencia.util.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.Locale;

/**
 * Pantalla de Detalle de Concesionaria (Clase 06).
 * Conecta directamente con la app de Google Maps mediante Intent Implícito,
 * y permite llamadas telefónicas, navegación web, edición y eliminación.
 */
public class DetailAgencyActivity extends AppCompatActivity {

    public static final String EXTRA_AGENCY_ID = "AGENCY_ID";

    private Toolbar toolbar;
    private TextView tvName, tvFleetType, tvRatingText, tvAddress, tvCityProvince;
    private TextView tvPhone, tvEmail, tvWeb, tvBrands, tvLegalInfo;
    private RatingBar ratingBar;
    private MaterialButton btnOpenMapsFull, btnCall, btnEmail, btnWeb, btnEdit, btnDelete;
    private MaterialButton btnRequestAppointment;

    // Sección Stock de la Concesionaria
    private TextView tvDetailStockBadge, tvDetailStockEmpty;
    private RecyclerView rvDetailStockPreview;
    private MaterialButton btnDetailViewFullStock;
    private VehicleAdapter stockPreviewAdapter;

    // Sección Calificación del Cliente
    private View cardRateAgency, layoutRateAgencyControls;
    private TextView tvRateAgencyStatus;
    private RatingBar ratingBarClientInput;
    private MaterialButton btnSubmitClientRating;

    private AgencyDAO agencyDAO;
    private VehicleDAO vehicleDAO;
    private AppointmentDAO appointmentDAO;
    private AgencyRatingDAO agencyRatingDAO;
    private SessionManager sessionManager;
    private int agencyId = -1;
    private Agency currentAgency = null;
    private AgencyRating currentClientRating = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_agency);

        agencyDAO = new AgencyDAO(this);
        vehicleDAO = new VehicleDAO(this);
        appointmentDAO = new AppointmentDAO(this);
        agencyRatingDAO = new AgencyRatingDAO(this);
        sessionManager = new SessionManager(this);
        agencyId = getIntent().getIntExtra(EXTRA_AGENCY_ID, -1);

        initViews();
        setupToolbar();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (agencyId > 0) {
            loadAgencyDetails();
        } else {
            finish();
        }
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarDetail);
        tvName = findViewById(R.id.tvDetailAgencyName);
        tvFleetType = findViewById(R.id.tvDetailFleetType);
        tvRatingText = findViewById(R.id.tvDetailRatingText);
        ratingBar = findViewById(R.id.ratingBarDetail);
        tvAddress = findViewById(R.id.tvDetailAddress);
        tvCityProvince = findViewById(R.id.tvDetailCityProvince);
        tvPhone = findViewById(R.id.tvDetailPhone);
        tvEmail = findViewById(R.id.tvDetailEmail);
        tvWeb = findViewById(R.id.tvDetailWeb);
        tvBrands = findViewById(R.id.tvDetailBrands);
        tvLegalInfo = findViewById(R.id.tvDetailLegalInfo);

        btnOpenMapsFull = findViewById(R.id.btnOpenGoogleMapsFull);
        btnCall = findViewById(R.id.btnCallAgency);
        btnEmail = findViewById(R.id.btnEmailAgency);
        btnWeb = findViewById(R.id.btnWebAgency);
        btnEdit = findViewById(R.id.btnDetailEdit);
        btnDelete = findViewById(R.id.btnDetailDelete);
        btnRequestAppointment = findViewById(R.id.btnRequestAppointment);

        // Sección Stock
        tvDetailStockBadge = findViewById(R.id.tvDetailStockBadge);
        tvDetailStockEmpty = findViewById(R.id.tvDetailStockEmpty);
        rvDetailStockPreview = findViewById(R.id.rvDetailStockPreview);
        btnDetailViewFullStock = findViewById(R.id.btnDetailViewFullStock);

        // Sección Calificación del Cliente
        cardRateAgency = findViewById(R.id.cardRateAgency);
        layoutRateAgencyControls = findViewById(R.id.layoutRateAgencyControls);
        tvRateAgencyStatus = findViewById(R.id.tvRateAgencyStatus);
        ratingBarClientInput = findViewById(R.id.ratingBarClientInput);
        btnSubmitClientRating = findViewById(R.id.btnSubmitClientRating);

        stockPreviewAdapter = new VehicleAdapter(this, new VehicleAdapter.OnVehicleActionListener() {
            @Override
            public void onEdit(Vehicle vehicle) {}

            @Override
            public void onDelete(Vehicle vehicle) {}

            @Override
            public void onChangeStatus(Vehicle vehicle, View anchorView) {}

            @Override
            public void onRequestAppointment(Vehicle vehicle) {
                openRequestAppointmentForVehicle(vehicle);
            }

            @Override
            public void onItemClick(Vehicle vehicle) {
                openRequestAppointmentForVehicle(vehicle);
            }
        });
        stockPreviewAdapter.setClientMode(true);
        rvDetailStockPreview.setLayoutManager(new LinearLayoutManager(this));
        rvDetailStockPreview.setAdapter(stockPreviewAdapter);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
    }

    private void setupListeners() {
        // Conexión principal con Google Maps (Requerimiento especial de la consigna)
        btnOpenMapsFull.setOnClickListener(v -> {
            if (currentAgency != null) {
                GeoLocationHelper.openGoogleMaps(
                        this,
                        currentAgency.getNombre(),
                        currentAgency.getDireccion(),
                        currentAgency.getCiudad(),
                        currentAgency.getProvincia(),
                        currentAgency.getLatitud(),
                        currentAgency.getLongitud()
                );
            }
        });

        // Intent Implícito: Llamada Telefónica (Clase 06)
        btnCall.setOnClickListener(v -> {
            if (currentAgency != null && currentAgency.getTelefono() != null && !currentAgency.getTelefono().isEmpty()) {
                Intent dialIntent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + currentAgency.getTelefono().trim()));
                startActivity(dialIntent);
            } else {
                Toast.makeText(this, getString(R.string.call_error), Toast.LENGTH_SHORT).show();
            }
        });

        // Intent Implícito: Correo Electrónico (Clase 06)
        btnEmail.setOnClickListener(v -> {
            if (currentAgency != null && currentAgency.getEmail() != null && !currentAgency.getEmail().isEmpty()) {
                Intent emailIntent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + currentAgency.getEmail().trim()));
                try {
                    startActivity(emailIntent);
                } catch (Exception e) {
                    Toast.makeText(this, getString(R.string.email_error), Toast.LENGTH_SHORT).show();
                }
            }
        });

        // Intent Implícito: Navegación Web (Clase 06)
        btnWeb.setOnClickListener(v -> {
            if (currentAgency != null && currentAgency.getWeb() != null && !currentAgency.getWeb().isEmpty()) {
                String url = currentAgency.getWeb().trim();
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    url = "https://" + url;
                }
                Intent webIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                try {
                    startActivity(webIntent);
                } catch (Exception e) {
                    Toast.makeText(this, getString(R.string.browser_error), Toast.LENGTH_SHORT).show();
                }
            }
        });

        // Botón Modificar / Editar (CRUD)
        btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(DetailAgencyActivity.this, AddEditAgencyActivity.class);
            intent.putExtra(AddEditAgencyActivity.EXTRA_AGENCY_ID, agencyId);
            startActivity(intent);
        });

        // Botón Eliminar con confirmación AlertDialog (CRUD)
        btnDelete.setOnClickListener(v -> confirmDeleteAgency());

        // Botón Apartado: Solicitar Turno / Ver Turnos
        btnRequestAppointment.setOnClickListener(v -> {
            if (currentAgency == null) return;
            boolean isOwner = sessionManager.isAgency() && currentAgency.getUserId() == sessionManager.getUserId();
            if (isOwner) {
                Intent intent = new Intent(DetailAgencyActivity.this, AppointmentsActivity.class);
                startActivity(intent);
            } else {
                Intent intent = new Intent(DetailAgencyActivity.this, RequestAppointmentActivity.class);
                intent.putExtra(RequestAppointmentActivity.EXTRA_AGENCY_ID, currentAgency.getId());
                intent.putExtra(RequestAppointmentActivity.EXTRA_AGENCY_NAME, currentAgency.getNombre());
                startActivity(intent);
            }
        });

        // Botón "Ver todo el stock" (Opción A solicitada por el usuario)
        btnDetailViewFullStock.setOnClickListener(v -> {
            if (currentAgency != null) {
                Intent intent = new Intent(DetailAgencyActivity.this, AgencyStockActivity.class);
                intent.putExtra(AgencyStockActivity.EXTRA_AGENCY_ID, currentAgency.getId());
                intent.putExtra(AgencyStockActivity.EXTRA_AGENCY_NAME, currentAgency.getNombre());
                intent.putExtra(AgencyStockActivity.EXTRA_CLIENT_MODE, true);
                startActivity(intent);
            }
        });

        // Botón Enviar / Actualizar Calificación del Cliente
        btnSubmitClientRating.setOnClickListener(v -> submitClientRating());
    }

    private void loadAgencyDetails() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            currentAgency = agencyDAO.getById(agencyId);

            AppExecutors.getInstance().mainThread().post(() -> {
                if (currentAgency != null) {
                    displayAgencyDetails(currentAgency);
                } else {
                    finish();
                }
            });
        });
    }

    private void displayAgencyDetails(Agency a) {
        tvName.setText(a.getNombre());
        tvFleetType.setText(a.getTipoVehiculos());
        if (a.getCalificacion() <= 0f) {
            ratingBar.setRating(0f);
            tvRatingText.setText(getString(R.string.rating_unrated));
        } else {
            ratingBar.setRating(a.getCalificacion());
            if (a.getCantidadCalificaciones() > 0) {
                tvRatingText.setText(String.format(Locale.getDefault(), "%.1f / 5.0 (%d)",
                        a.getCalificacion(), a.getCantidadCalificaciones()));
            } else {
                tvRatingText.setText(String.format(Locale.getDefault(), "%.1f / 5.0", a.getCalificacion()));
            }
        }

        // Configuración de estilo del Badge
        String tipo = a.getTipoVehiculos();
        if (tipo != null && tipo.contains("0km") && !tipo.contains("Usados")) {
            tvFleetType.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_badge_new));
            tvFleetType.setTextColor(ContextCompat.getColor(this, R.color.badge_new_car_text));
        } else if (tipo != null && tipo.contains("Usados") && !tipo.contains("0km")) {
            tvFleetType.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_badge_used));
            tvFleetType.setTextColor(ContextCompat.getColor(this, R.color.badge_used_car_text));
        } else {
            tvFleetType.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_badge_both));
            tvFleetType.setTextColor(ContextCompat.getColor(this, R.color.badge_both_text));
        }

        tvAddress.setText(a.getDireccion());
        tvCityProvince.setText(String.format("%s, %s", a.getCiudad(), a.getProvincia()));

        tvPhone.setText(a.getTelefono() != null && !a.getTelefono().isEmpty() ? a.getTelefono() : "No especificado");
        btnCall.setVisibility(a.getTelefono() != null && !a.getTelefono().isEmpty() ? View.VISIBLE : View.GONE);

        tvEmail.setText(a.getEmail() != null && !a.getEmail().isEmpty() ? a.getEmail() : "No especificado");
        btnEmail.setVisibility(a.getEmail() != null && !a.getEmail().isEmpty() ? View.VISIBLE : View.GONE);

        tvWeb.setText(a.getWeb() != null && !a.getWeb().isEmpty() ? a.getWeb() : "No especificado");
        btnWeb.setVisibility(a.getWeb() != null && !a.getWeb().isEmpty() ? View.VISIBLE : View.GONE);

        tvBrands.setText(getString(R.string.selected_brands_prefix, a.getMarcas()));

        String legalText = "";
        if (a.getRazonSocial() != null && !a.getRazonSocial().isEmpty()) {
            legalText += "Razón Social: " + a.getRazonSocial();
        }
        if (a.getCuit() != null && !a.getCuit().isEmpty()) {
            if (!legalText.isEmpty()) legalText += "\n";
            legalText += "CUIT: " + a.getCuit();
        }
        tvLegalInfo.setText(legalText.isEmpty() ? "Sin datos societarios adicionales" : legalText);

        boolean isOwnerAgency = sessionManager.isAgency() && a.getUserId() == sessionManager.getUserId();
        if (isOwnerAgency) {
            btnRequestAppointment.setText(R.string.btn_view_agency_appointments);
        } else {
            btnRequestAppointment.setText(R.string.btn_schedule_appointment);
        }
        boolean canEdit = sessionManager.isAdmin() || isOwnerAgency;
        btnEdit.setVisibility(canEdit ? View.VISIBLE : View.GONE);
        btnDelete.setVisibility(sessionManager.isAdmin() ? View.VISIBLE : View.GONE);

        // Cargar vista previa del Stock de Vehículos de la Concesionaria
        loadAgencyStockPreview(a.getId());

        // Cargar sección de calificación para clientes particulares
        loadClientRatingSection(a.getId());
    }

    private void loadClientRatingSection(int targetAgencyId) {
        if (!sessionManager.isParticular()) {
            cardRateAgency.setVisibility(View.GONE);
            return;
        }

        cardRateAgency.setVisibility(View.VISIBLE);
        int clientUserId = sessionManager.getUserId();

        AppExecutors.getInstance().diskIO().execute(() -> {
            boolean eligible = appointmentDAO.hasPastConfirmedAppointment(clientUserId, targetAgencyId);
            AgencyRating existing = eligible ? agencyRatingDAO.getByAgencyAndClient(targetAgencyId, clientUserId) : null;

            AppExecutors.getInstance().mainThread().post(() -> {
                currentClientRating = existing;
                if (eligible) {
                    layoutRateAgencyControls.setVisibility(View.VISIBLE);
                    if (existing != null) {
                        ratingBarClientInput.setRating(existing.getRating());
                        tvRateAgencyStatus.setText(getString(R.string.rating_already_rated_prompt, existing.getRating()));
                        btnSubmitClientRating.setText(R.string.btn_update_rating);
                    } else {
                        ratingBarClientInput.setRating(0f);
                        tvRateAgencyStatus.setText(R.string.rating_eligible_prompt);
                        btnSubmitClientRating.setText(R.string.btn_submit_rating);
                    }
                } else {
                    layoutRateAgencyControls.setVisibility(View.GONE);
                    tvRateAgencyStatus.setText(R.string.rating_not_eligible_msg);
                }
            });
        });
    }

    private void submitClientRating() {
        if (currentAgency == null || !sessionManager.isParticular()) return;
        float selectedStars = ratingBarClientInput.getRating();
        if (selectedStars < 1.0f) {
            Toast.makeText(this, getString(R.string.rating_error_min_stars), Toast.LENGTH_SHORT).show();
            return;
        }

        final boolean wasUpdate = (currentClientRating != null);
        final int targetAgencyId = currentAgency.getId();
        final int clientUserId = sessionManager.getUserId();
        btnSubmitClientRating.setEnabled(false);

        AppExecutors.getInstance().diskIO().execute(() -> {
            // Revalidar elegibilidad antes de persistir
            boolean eligible = appointmentDAO.hasPastConfirmedAppointment(clientUserId, targetAgencyId);
            boolean saved = eligible && agencyRatingDAO.saveOrUpdateRating(targetAgencyId, clientUserId, selectedStars);

            AppExecutors.getInstance().mainThread().post(() -> {
                btnSubmitClientRating.setEnabled(true);
                if (saved) {
                    Toast.makeText(this,
                            getString(wasUpdate ? R.string.rating_updated_toast : R.string.rating_saved_toast),
                            Toast.LENGTH_SHORT).show();
                    loadAgencyDetails();
                } else {
                    Toast.makeText(this, getString(R.string.error_occurred), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void loadAgencyStockPreview(int agencyId) {
        AppExecutors.getInstance().diskIO().execute(() -> {
            vehicleDAO.syncAgencyVehiclesFromCloud(agencyId);
            List<Vehicle> stock = vehicleDAO.getByAgencyId(agencyId);
            AppExecutors.getInstance().mainThread().post(() -> {
                int totalCount = stock.size();
                tvDetailStockBadge.setText(totalCount + " en stock");

                if (totalCount == 0) {
                    rvDetailStockPreview.setVisibility(View.GONE);
                    tvDetailStockEmpty.setVisibility(View.VISIBLE);
                    btnDetailViewFullStock.setVisibility(View.GONE);
                } else {
                    tvDetailStockEmpty.setVisibility(View.GONE);
                    rvDetailStockPreview.setVisibility(View.VISIBLE);
                    btnDetailViewFullStock.setVisibility(View.VISIBLE);
                    btnDetailViewFullStock.setText(getString(R.string.detail_btn_view_full_stock, totalCount));

                    List<Vehicle> preview = stock.size() > 2 ? stock.subList(0, 2) : stock;
                    stockPreviewAdapter.setVehicles(preview);
                }
            });
        });
    }

    private void openRequestAppointmentForVehicle(Vehicle vehicle) {
        if (currentAgency == null || vehicle == null) return;
        Intent intent = new Intent(DetailAgencyActivity.this, RequestAppointmentActivity.class);
        intent.putExtra(RequestAppointmentActivity.EXTRA_AGENCY_ID, currentAgency.getId());
        intent.putExtra(RequestAppointmentActivity.EXTRA_AGENCY_NAME, currentAgency.getNombre());
        intent.putExtra(RequestAppointmentActivity.EXTRA_VEHICLE_ID, vehicle.getId());
        intent.putExtra(RequestAppointmentActivity.EXTRA_VEHICLE_INFO, vehicle.getFullTitle());
        intent.putExtra(RequestAppointmentActivity.EXTRA_VEHICLE_YEAR, vehicle.getYear());
        intent.putExtra(RequestAppointmentActivity.EXTRA_VEHICLE_PRICE, vehicle.getFormattedPrice());
        intent.putExtra(RequestAppointmentActivity.EXTRA_VEHICLE_IMAGE, vehicle.getImagePath());
        startActivity(intent);
    }

    private void confirmDeleteAgency() {
        if (currentAgency == null) return;

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirm_title)
                .setMessage(getString(R.string.dialog_delete_agency_msg, currentAgency.getNombre()))
                .setPositiveButton(R.string.btn_delete, (dialog, which) -> {
                    AppExecutors.getInstance().diskIO().execute(() -> {
                        int rows = agencyDAO.delete(agencyId);
                        AppExecutors.getInstance().mainThread().post(() -> {
                            if (rows > 0) {
                                Toast.makeText(this, getString(R.string.agency_deleted_success), Toast.LENGTH_SHORT).show();
                                finish();
                            } else {
                                Toast.makeText(this, getString(R.string.error_occurred), Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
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
