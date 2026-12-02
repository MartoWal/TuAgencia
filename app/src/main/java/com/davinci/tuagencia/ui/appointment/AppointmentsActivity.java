package com.davinci.tuagencia.ui.appointment;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.Spinner;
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
import com.davinci.tuagencia.model.Agency;
import com.davinci.tuagencia.model.Appointment;
import com.davinci.tuagencia.ui.agency.DetailAgencyActivity;
import com.davinci.tuagencia.util.AppExecutors;
import com.davinci.tuagencia.util.GeoLocationHelper;
import com.davinci.tuagencia.util.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pantalla de Gestión de Turnos y Visitas Programadas (Clases 03, 08 y 09).
 * Permite a los dueños de agencias revisar, confirmar y gestionar las visitas recibidas,
 * y a los clientes consultar el estado de sus citas agendadas.
 */
public class AppointmentsActivity extends AppCompatActivity implements AppointmentAdapter.OnAppointmentActionListener {

    private Toolbar toolbar;
    private ChipGroup chipGroupStatus;
    private TextView tvAppointmentsCount;
    private MaterialButton btnSortAppointments;
    private ProgressBar pbLoading;
    private RecyclerView rvAppointments;
    private LinearLayout layoutEmpty;
    private TextView tvEmptyTitle, tvEmptyDesc;

    private AppointmentDAO appointmentDAO;
    private AgencyDAO agencyDAO;
    private AgencyRatingDAO agencyRatingDAO;
    private SessionManager sessionManager;
    private AppointmentAdapter adapter;

    private List<Appointment> fullList = new ArrayList<>();
    private Map<Integer, Float> userRatingsByAgency = new HashMap<>();
    private String currentStatusFilter = "ALL";
    private boolean isSortDescending = true; // Por defecto más recientes primero
    private boolean isAgencyView = false;
    private String agencyName = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_appointments);

        appointmentDAO = new AppointmentDAO(this);
        agencyDAO = new AgencyDAO(this);
        agencyRatingDAO = new AgencyRatingDAO(this);
        sessionManager = new SessionManager(this);

        isAgencyView = sessionManager.isAgency() || sessionManager.isAdmin();

        initViews();
        setupToolbar();
        setupRecyclerView();
        setupFilterChips();
        setupSortButton();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAppointments();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarAppointments);
        chipGroupStatus = findViewById(R.id.chipGroupAppointmentStatus);
        tvAppointmentsCount = findViewById(R.id.tvAppointmentsCount);
        btnSortAppointments = findViewById(R.id.btnSortAppointments);
        pbLoading = findViewById(R.id.pbAppointments);
        rvAppointments = findViewById(R.id.rvAppointments);
        layoutEmpty = findViewById(R.id.layoutEmptyAppointments);
        tvEmptyTitle = findViewById(R.id.tvEmptyAppointmentsTitle);
        tvEmptyDesc = findViewById(R.id.tvEmptyAppointmentsDesc);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);

            if (sessionManager.isAgency()) {
                getSupportActionBar().setTitle(R.string.title_agency_appointments);
            } else if (sessionManager.isAdmin()) {
                getSupportActionBar().setTitle("Gestión de Turnos (Admin)");
            } else {
                getSupportActionBar().setTitle(R.string.title_my_appointments);
            }
        }
    }

    private void setupRecyclerView() {
        rvAppointments.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AppointmentAdapter(this, new ArrayList<>(), isAgencyView, this);
        rvAppointments.setAdapter(adapter);
    }

    private void setupFilterChips() {
        chipGroupStatus.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipFilterPending) {
                currentStatusFilter = Appointment.STATUS_PENDIENTE;
            } else if (checkedId == R.id.chipFilterConfirmed) {
                currentStatusFilter = Appointment.STATUS_CONFIRMADO;
            } else if (checkedId == R.id.chipFilterToday) {
                currentStatusFilter = "HOY";
            } else {
                currentStatusFilter = "ALL";
            }
            applyFilter();
        });
    }

    private void setupSortButton() {
        if (btnSortAppointments != null) {
            btnSortAppointments.setText(isSortDescending ? R.string.sort_newest_first : R.string.sort_oldest_first);
            btnSortAppointments.setOnClickListener(v -> showSortSelectionDialog());
        }
    }

    private void showSortSelectionDialog() {
        final String[] options = new String[]{
                getString(R.string.sort_option_newest),
                getString(R.string.sort_option_oldest)
        };
        int checkedItem = isSortDescending ? 0 : 1;

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.sort_dialog_title)
                .setSingleChoiceItems(options, checkedItem, (dialog, which) -> {
                    isSortDescending = (which == 0);
                    if (btnSortAppointments != null) {
                        btnSortAppointments.setText(isSortDescending ? R.string.sort_newest_first : R.string.sort_oldest_first);
                    }
                    applyFilter();
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void loadAppointments() {
        pbLoading.setVisibility(View.VISIBLE);
        int userId = sessionManager.getUserId();

        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Appointment> loaded = new ArrayList<>();
            Map<Integer, Float> ratingsMap = new HashMap<>();
            try {
                if (sessionManager.isAdmin()) {
                    loaded = appointmentDAO.getAll();
                } else if (sessionManager.isAgency()) {
                    Agency ownAgency = agencyDAO.getByUserId(userId);
                    if (ownAgency != null) {
                        agencyName = ownAgency.getNombre();
                        loaded = appointmentDAO.getByAgencyId(ownAgency.getId());
                    }
                    if (loaded == null || loaded.isEmpty()) {
                        loaded = appointmentDAO.getByAgencyUserId(userId);
                    }
                } else {
                    loaded = appointmentDAO.getByClientUserId(userId);
                    ratingsMap = agencyRatingDAO.getUserRatingsMap(userId);
                }
            } catch (Exception e) {
                android.util.Log.e("AppointmentsActivity", "Error en loadAppointments", e);
            }

            final List<Appointment> finalList = loaded != null ? loaded : new ArrayList<>();
            final Map<Integer, Float> finalRatingsMap = ratingsMap;
            AppExecutors.getInstance().mainThread().post(() -> {
                pbLoading.setVisibility(View.GONE);
                if (getSupportActionBar() != null && sessionManager.isAgency() && !agencyName.isEmpty()) {
                    getSupportActionBar().setTitle("Turnos: " + agencyName);
                }
                userRatingsByAgency = finalRatingsMap;
                if (adapter != null) {
                    adapter.setUserRatingsByAgency(userRatingsByAgency);
                }
                fullList = finalList;
                applyFilter();
            });
        });
    }

    private void applyFilter() {
        try {
            List<Appointment> filtered = new ArrayList<>();
            int pendingCount = 0;
            String todayStr = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

            for (Appointment a : fullList) {
                if (a == null) continue;
                if (Appointment.STATUS_PENDIENTE.equalsIgnoreCase(a.getEstado())) {
                    pendingCount++;
                }

                boolean matches = false;
                if ("ALL".equalsIgnoreCase(currentStatusFilter)) {
                    matches = true;
                } else if ("HOY".equalsIgnoreCase(currentStatusFilter)) {
                    matches = a.getFecha() != null && a.getFecha().trim().startsWith(todayStr);
                } else if (a.getEstado() != null && a.getEstado().equalsIgnoreCase(currentStatusFilter)) {
                    matches = true;
                }

                if (matches) {
                    filtered.add(a);
                }
            }

            // Ordenamiento por fecha de solicitud (fechaCreacion con fallback por id)
            Collections.sort(filtered, (a1, a2) -> {
                String fc1 = a1.getFechaCreacion() != null ? a1.getFechaCreacion().trim() : "";
                String fc2 = a2.getFechaCreacion() != null ? a2.getFechaCreacion().trim() : "";
                int cmp = 0;
                if (!fc1.isEmpty() && !fc2.isEmpty()) {
                    cmp = fc1.compareTo(fc2);
                }
                if (cmp == 0) {
                    cmp = Integer.compare(a1.getId(), a2.getId());
                }
                return isSortDescending ? -cmp : cmp;
            });

            if (adapter != null) {
                adapter.updateList(filtered);
            }

            int total = fullList.size();
            if (sessionManager.isAgency()) {
                tvAppointmentsCount.setText(getString(R.string.label_appointments_count, total, pendingCount));
            } else {
                tvAppointmentsCount.setText(String.format(Locale.getDefault(), "Mostrando %d turno(s)", filtered.size()));
            }

            if (filtered.isEmpty()) {
                if ("HOY".equalsIgnoreCase(currentStatusFilter)) {
                    tvEmptyTitle.setText("Sin turnos para hoy");
                    tvEmptyDesc.setText(R.string.empty_appointments_today);
                } else if (sessionManager.isAgency()) {
                    tvEmptyTitle.setText("Sin turnos registrados");
                    tvEmptyDesc.setText(R.string.empty_appointments_agency);
                } else {
                    tvEmptyTitle.setText("Sin turnos registrados");
                    tvEmptyDesc.setText(R.string.empty_appointments_client);
                }
                layoutEmpty.setVisibility(View.VISIBLE);
                rvAppointments.setVisibility(View.GONE);
            } else {
                layoutEmpty.setVisibility(View.GONE);
                rvAppointments.setVisibility(View.VISIBLE);
            }
        } catch (Exception e) {
            android.util.Log.e("AppointmentsActivity", "Error en applyFilter", e);
        }
    }

    @Override
    public void onConfirm(Appointment appointment) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_confirm_turno_title)
                .setMessage(getString(R.string.dialog_confirm_turno_msg,
                        appointment.getClientNombre(), appointment.getFecha(), appointment.getHora()))
                .setPositiveButton(R.string.btn_accept, (dialog, which) -> {
                    AppExecutors.getInstance().diskIO().execute(() -> {
                        appointmentDAO.updateEstado(appointment.getId(), Appointment.STATUS_CONFIRMADO);
                        AppExecutors.getInstance().mainThread().post(() -> {
                            Toast.makeText(this, getString(R.string.turno_confirmed_toast), Toast.LENGTH_SHORT).show();
                            loadAppointments();
                        });
                    });
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    @Override
    public void onCancel(Appointment appointment) {
        if (appointment == null) return;

        final String[] reasons = new String[]{
                "Cambio de planes / Imprevisto",
                "Deseo reprogramar para más adelante",
                "Ya adquirí otro vehículo",
                "Dificultad de traslado o distancia",
                "Otro motivo"
        };

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int padHorizontal = (int) (20 * getResources().getDisplayMetrics().density);
        int padVertical = (int) (12 * getResources().getDisplayMetrics().density);
        container.setPadding(padHorizontal, padVertical, padHorizontal, padVertical);

        final TextView tvPrompt = new TextView(this);
        tvPrompt.setText("Indique el motivo de la cancelación:");
        tvPrompt.setTextSize(14);
        tvPrompt.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        container.addView(tvPrompt);

        final Spinner spinnerReasons = new Spinner(this);
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, reasons);
        spinnerReasons.setAdapter(spinnerAdapter);
        LinearLayout.LayoutParams spinnerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        spinnerParams.topMargin = (int) (10 * getResources().getDisplayMetrics().density);
        spinnerReasons.setLayoutParams(spinnerParams);
        container.addView(spinnerReasons);

        final EditText etCustomReason = new EditText(this);
        etCustomReason.setHint("Detalle adicional (opcional)");
        etCustomReason.setTextSize(13);
        LinearLayout.LayoutParams etParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        etParams.topMargin = (int) (10 * getResources().getDisplayMetrics().density);
        etCustomReason.setLayoutParams(etParams);
        container.addView(etCustomReason);

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_cancel_turno_title)
                .setView(container)
                .setPositiveButton(R.string.btn_cancel_turno, (dialog, which) -> {
                    String selected = (String) spinnerReasons.getSelectedItem();
                    String custom = etCustomReason.getText().toString().trim();
                    String finalReason;
                    if (!custom.isEmpty()) {
                        finalReason = selected + " (" + custom + ")";
                    } else {
                        finalReason = selected;
                    }

                    AppExecutors.getInstance().diskIO().execute(() -> {
                        appointmentDAO.updateCancelacion(appointment.getId(), finalReason);
                        AppExecutors.getInstance().mainThread().post(() -> {
                            Toast.makeText(this, getString(R.string.turno_cancelled_toast), Toast.LENGTH_SHORT).show();
                            loadAppointments();
                        });
                    });
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    @Override
    public void onCall(Appointment appointment) {
        if (appointment == null) return;
        String phoneToCall;
        if (isAgencyView) {
            // La concesionaria llama al cliente solicitante
            phoneToCall = appointment.getClientTelefono();
        } else {
            // El cliente llama a la concesionaria del turno
            phoneToCall = appointment.getAgencyTelefono();
        }

        if (phoneToCall != null && !phoneToCall.trim().isEmpty()) {
            Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phoneToCall.trim()));
            try {
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(this, getString(R.string.call_error), Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "No hay número de teléfono registrado", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onViewMap(Appointment appointment) {
        if (appointment == null) return;
        GeoLocationHelper.openGoogleMaps(
                this,
                appointment.getAgencyNombre(),
                appointment.getAgencyDireccion(),
                "",
                "",
                appointment.getAgencyLatitud(),
                appointment.getAgencyLongitud()
        );
    }

    @Override
    public void onRateAgency(Appointment appointment) {
        if (appointment == null || isAgencyView) return;
        if (!AppointmentDAO.isPastConfirmedAppointment(appointment)) {
            Toast.makeText(this, getString(R.string.rating_not_eligible_msg), Toast.LENGTH_SHORT).show();
            return;
        }

        final int targetAgencyId = appointment.getAgencyId();
        final int clientUserId = sessionManager.getUserId();
        final Float existingRating = userRatingsByAgency.get(targetAgencyId);
        final boolean isUpdate = existingRating != null && existingRating >= 1.0f;

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setGravity(Gravity.CENTER_HORIZONTAL);
        int padH = (int) (24 * getResources().getDisplayMetrics().density);
        int padV = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(padH, padV, padH, padV);

        TextView tvMsg = new TextView(this);
        tvMsg.setText(R.string.dialog_rate_agency_msg);
        tvMsg.setTextSize(14);
        tvMsg.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        tvMsg.setGravity(Gravity.CENTER_HORIZONTAL);
        container.addView(tvMsg);

        RatingBar ratingBar = new RatingBar(this);
        ratingBar.setNumStars(5);
        ratingBar.setStepSize(1.0f);
        ratingBar.setIsIndicator(false);
        ratingBar.setRating(isUpdate ? existingRating : 0f);
        ratingBar.setProgressTintList(ContextCompat.getColorStateList(this, R.color.star_gold));
        LinearLayout.LayoutParams rbParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rbParams.topMargin = (int) (14 * getResources().getDisplayMetrics().density);
        ratingBar.setLayoutParams(rbParams);
        container.addView(ratingBar);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.dialog_rate_agency_title, appointment.getAgencyNombre()))
                .setView(container)
                .setPositiveButton(isUpdate ? R.string.btn_update_rating : R.string.btn_submit_rating, null)
                .setNegativeButton(R.string.btn_cancel, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            float stars = ratingBar.getRating();
            if (stars < 1.0f) {
                Toast.makeText(this, getString(R.string.rating_error_min_stars), Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            AppExecutors.getInstance().diskIO().execute(() -> {
                boolean eligible = appointmentDAO.hasPastConfirmedAppointment(clientUserId, targetAgencyId);
                boolean saved = eligible && agencyRatingDAO.saveOrUpdateRating(targetAgencyId, clientUserId, stars);
                AppExecutors.getInstance().mainThread().post(() -> {
                    if (saved) {
                        Toast.makeText(this,
                                getString(isUpdate ? R.string.rating_updated_toast : R.string.rating_saved_toast),
                                Toast.LENGTH_SHORT).show();
                        loadAppointments();
                    } else {
                        Toast.makeText(this, getString(R.string.error_occurred), Toast.LENGTH_SHORT).show();
                    }
                });
            });
        }));

        dialog.show();
    }

    @Override
    public void onItemClick(Appointment appointment) {
        if (!isAgencyView && appointment.getAgencyId() > 0) {
            Intent intent = new Intent(this, DetailAgencyActivity.class);
            intent.putExtra(DetailAgencyActivity.EXTRA_AGENCY_ID, appointment.getAgencyId());
            startActivity(intent);
        }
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
