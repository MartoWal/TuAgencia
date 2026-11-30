package com.davinci.tuagencia.ui.appointment;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bumptech.glide.Glide;
import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.AgencyDAO;
import com.davinci.tuagencia.data.AppointmentDAO;
import com.davinci.tuagencia.data.UserDAO;
import com.davinci.tuagencia.model.Agency;
import com.davinci.tuagencia.model.Appointment;
import com.davinci.tuagencia.model.User;
import com.davinci.tuagencia.util.AppExecutors;
import com.davinci.tuagencia.util.NotificationHelper;
import com.davinci.tuagencia.util.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Pantalla para Solicitar y Agendar un Turno / Visita Programada a una Concesionaria.
 * Permite a los usuarios seleccionar motivo, fecha, horario y registrar su contacto.
 * Si se solicita por un vehículo específico, bloquea automáticamente el motivo.
 */
public class RequestAppointmentActivity extends AppCompatActivity {

    public static final String EXTRA_AGENCY_ID = "AGENCY_ID";
    public static final String EXTRA_AGENCY_NAME = "AGENCY_NAME";
    public static final String EXTRA_VEHICLE_ID = "EXTRA_VEHICLE_ID";
    public static final String EXTRA_VEHICLE_INFO = "EXTRA_VEHICLE_INFO";
    public static final String EXTRA_VEHICLE_YEAR = "EXTRA_VEHICLE_YEAR";
    public static final String EXTRA_VEHICLE_PRICE = "EXTRA_VEHICLE_PRICE";
    public static final String EXTRA_VEHICLE_IMAGE = "EXTRA_VEHICLE_IMAGE";

    private Toolbar toolbar;
    private TextView tvAgencyName, tvAgencyAddress;
    private Spinner spinnerReason;
    private TextInputEditText etDate, etTime, etClientName, etClientPhone, etClientEmail, etNotes;
    private MaterialButton btnConfirm;

    // Vista previa del vehículo y motivo automático
    private View cardSelectedVehicle;
    private ImageView ivRequestVehiclePhoto;
    private TextView tvRequestVehicleTitle, tvRequestVehiclePrice, tvRequestVehicleYear;
    private View layoutManualReason, layoutLockedReason;
    private TextView tvLockedReason;

    private int agencyId = -1;
    private String agencyName = "";
    private Agency currentAgency;

    private int vehicleId = -1;
    private String vehicleInfo = null;
    private int vehicleYear = 0;
    private String vehiclePrice = null;
    private String vehicleImage = null;
    private String autoFormattedReason = null;

    private AgencyDAO agencyDAO;
    private AppointmentDAO appointmentDAO;
    private UserDAO userDAO;
    private SessionManager sessionManager;

    private Calendar selectedCalendar;
    private String selectedDateStr = "";
    private String selectedTimeStr = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_request_appointment);

        agencyDAO = new AgencyDAO(this);
        appointmentDAO = new AppointmentDAO(this);
        userDAO = new UserDAO(this);
        sessionManager = new SessionManager(this);

        agencyId = getIntent().getIntExtra(EXTRA_AGENCY_ID, -1);
        agencyName = getIntent().getStringExtra(EXTRA_AGENCY_NAME);

        vehicleId = getIntent().getIntExtra(EXTRA_VEHICLE_ID, -1);
        vehicleInfo = getIntent().getStringExtra(EXTRA_VEHICLE_INFO);
        vehicleYear = getIntent().getIntExtra(EXTRA_VEHICLE_YEAR, 0);
        vehiclePrice = getIntent().getStringExtra(EXTRA_VEHICLE_PRICE);
        vehicleImage = getIntent().getStringExtra(EXTRA_VEHICLE_IMAGE);

        selectedCalendar = Calendar.getInstance();

        initViews();
        setupToolbar();
        setupReasonSpinner();
        setupVehicleMode();
        loadData();
        setupPickers();
        setupListeners();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarRequestAppointment);
        tvAgencyName = findViewById(R.id.tvRequestAgencyName);
        tvAgencyAddress = findViewById(R.id.tvRequestAgencyAddress);
        spinnerReason = findViewById(R.id.spinnerAppointmentReason);
        etDate = findViewById(R.id.etAppointmentDate);
        etTime = findViewById(R.id.etAppointmentTime);
        etClientName = findViewById(R.id.etClientName);
        etClientPhone = findViewById(R.id.etClientPhone);
        etClientEmail = findViewById(R.id.etClientEmail);
        etNotes = findViewById(R.id.etAppointmentNotes);
        btnConfirm = findViewById(R.id.btnConfirmAppointment);

        cardSelectedVehicle = findViewById(R.id.cardSelectedVehicle);
        ivRequestVehiclePhoto = findViewById(R.id.ivRequestVehiclePhoto);
        tvRequestVehicleTitle = findViewById(R.id.tvRequestVehicleTitle);
        tvRequestVehiclePrice = findViewById(R.id.tvRequestVehiclePrice);
        tvRequestVehicleYear = findViewById(R.id.tvRequestVehicleYear);
        layoutManualReason = findViewById(R.id.layoutManualReason);
        layoutLockedReason = findViewById(R.id.layoutLockedReason);
        tvLockedReason = findViewById(R.id.tvLockedReason);
    }

    private void setupVehicleMode() {
        if (vehicleInfo != null && !vehicleInfo.trim().isEmpty()) {
            cardSelectedVehicle.setVisibility(View.VISIBLE);
            tvRequestVehicleTitle.setText(vehicleInfo);
            tvRequestVehiclePrice.setText(vehiclePrice != null ? vehiclePrice : "");
            if (vehicleYear > 0) {
                tvRequestVehicleYear.setText(String.format(Locale.getDefault(), "Año %d", vehicleYear));
                tvRequestVehicleYear.setVisibility(View.VISIBLE);
            } else {
                tvRequestVehicleYear.setVisibility(View.GONE);
            }

            if (vehicleImage != null && !vehicleImage.trim().isEmpty()) {
                File file = new File(vehicleImage);
                if (file.exists()) {
                    Glide.with(this)
                            .load(file)
                            .centerCrop()
                            .placeholder(R.drawable.ic_car)
                            .error(R.drawable.ic_car)
                            .into(ivRequestVehiclePhoto);
                } else {
                    Glide.with(this)
                            .load(vehicleImage)
                            .centerCrop()
                            .placeholder(R.drawable.ic_car)
                            .error(R.drawable.ic_car)
                            .into(ivRequestVehiclePhoto);
                }
            } else {
                ivRequestVehiclePhoto.setImageResource(R.drawable.ic_car);
            }

            // Motivo fijado automáticamente para evitar errores humanos y agilizar la reserva
            autoFormattedReason = getString(R.string.appointment_reason_auto_format, vehicleInfo, vehicleYear);
            layoutManualReason.setVisibility(View.GONE);
            layoutLockedReason.setVisibility(View.VISIBLE);
            tvLockedReason.setText(autoFormattedReason);
        } else {
            cardSelectedVehicle.setVisibility(View.GONE);
            layoutManualReason.setVisibility(View.VISIBLE);
            layoutLockedReason.setVisibility(View.GONE);
        }
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
    }

    private void setupReasonSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.motivos_turno, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerReason.setAdapter(adapter);
    }

    private void loadData() {
        if (agencyName != null && !agencyName.isEmpty()) {
            tvAgencyName.setText(agencyName);
        }

        // Prefill datos de la sesión
        etClientName.setText(sessionManager.getUserName());
        etClientEmail.setText(sessionManager.getUserEmail());

        AppExecutors.getInstance().diskIO().execute(() -> {
            if (agencyId > 0) {
                currentAgency = agencyDAO.getById(agencyId);
            }
            User user = userDAO.getById(sessionManager.getUserId());

            AppExecutors.getInstance().mainThread().post(() -> {
                if (currentAgency != null) {
                    tvAgencyName.setText(currentAgency.getNombre());
                    agencyName = currentAgency.getNombre();
                    tvAgencyAddress.setText(String.format("%s · %s, %s",
                            currentAgency.getDireccion(), currentAgency.getCiudad(), currentAgency.getProvincia()));
                }
                if (user != null && user.getTelefono() != null && !user.getTelefono().isEmpty()) {
                    etClientPhone.setText(user.getTelefono());
                }
            });
        });
    }

    private void setupPickers() {
        // Date Picker Dialog
        etDate.setOnClickListener(v -> showDatePicker());

        // Time Picker Dialog
        etTime.setOnClickListener(v -> showTimePicker());
    }

    private void showDatePicker() {
        Calendar today = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedCalendar.set(Calendar.YEAR, year);
                    selectedCalendar.set(Calendar.MONTH, month);
                    selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                    selectedDateStr = sdf.format(selectedCalendar.getTime());

                    SimpleDateFormat displayFormat = new SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", new Locale("es", "AR"));
                    String displayDate = displayFormat.format(selectedCalendar.getTime());
                    // Capitalizar primera letra
                    displayDate = displayDate.substring(0, 1).toUpperCase() + displayDate.substring(1);
                    etDate.setText(displayDate);
                },
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH),
                selectedCalendar.get(Calendar.DAY_OF_MONTH)
        );

        // No permitir seleccionar fechas anteriores al día de hoy
        datePickerDialog.getDatePicker().setMinDate(today.getTimeInMillis());
        datePickerDialog.show();
    }

    private void showTimePicker() {
        int hour = 10;
        int minute = 0;
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minuteOfHour) -> {
                    selectedTimeStr = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minuteOfHour);
                    etTime.setText(String.format(Locale.getDefault(), "%s hs", selectedTimeStr));
                },
                hour,
                minute,
                true
        );
        timePickerDialog.show();
    }

    private void setupListeners() {
        btnConfirm.setOnClickListener(v -> confirmAppointment());
    }

    private void confirmAppointment() {
        if (selectedDateStr.isEmpty()) {
            etDate.setError(getString(R.string.error_select_date));
            Toast.makeText(this, getString(R.string.error_select_date), Toast.LENGTH_SHORT).show();
            return;
        } else {
            etDate.setError(null);
        }

        if (selectedTimeStr.isEmpty()) {
            etTime.setError(getString(R.string.error_select_time));
            Toast.makeText(this, getString(R.string.error_select_time), Toast.LENGTH_SHORT).show();
            return;
        } else {
            etTime.setError(null);
        }

        String clientName = etClientName.getText() != null ? etClientName.getText().toString().trim() : "";
        if (clientName.isEmpty()) {
            etClientName.setError(getString(R.string.empty_field_error));
            etClientName.requestFocus();
            return;
        }

        String clientPhone = etClientPhone.getText() != null ? etClientPhone.getText().toString().trim() : "";
        if (clientPhone.isEmpty()) {
            etClientPhone.setError(getString(R.string.empty_field_error));
            etClientPhone.requestFocus();
            return;
        }

        String clientEmail = etClientEmail.getText() != null ? etClientEmail.getText().toString().trim() : "";
        String reason;
        if (autoFormattedReason != null && !autoFormattedReason.trim().isEmpty()) {
            reason = autoFormattedReason;
        } else {
            reason = spinnerReason.getSelectedItem() != null ? spinnerReason.getSelectedItem().toString() : "Visita comercial";
        }
        String notes = etNotes.getText() != null ? etNotes.getText().toString().trim() : "";

        // Asegurar que agencyName y agencyId sean válidos y no nulos
        if (agencyName == null || agencyName.trim().isEmpty()) {
            if (currentAgency != null && currentAgency.getNombre() != null) {
                agencyName = currentAgency.getNombre();
            } else {
                agencyName = "Concesionaria";
            }
        }
        if (agencyId <= 0 && currentAgency != null) {
            agencyId = currentAgency.getId();
        }
        int effectiveAgencyId = agencyId > 0 ? agencyId : 1;
        int clientUserId = sessionManager.getUserId() > 0 ? sessionManager.getUserId() : 1;

        String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());

        Appointment appointment = new Appointment(
                effectiveAgencyId,
                agencyName,
                clientUserId,
                clientName,
                clientPhone,
                clientEmail,
                reason,
                selectedDateStr,
                selectedTimeStr,
                notes,
                Appointment.STATUS_PENDIENTE,
                currentDate
        );

        btnConfirm.setEnabled(false);

        AppExecutors.getInstance().diskIO().execute(() -> {
            long insertedId = -1;
            try {
                insertedId = appointmentDAO.insert(appointment);
                if (insertedId > 0) {
                    appointment.setId((int) insertedId);
                    try {
                        NotificationHelper.sendAppointmentNotification(RequestAppointmentActivity.this, appointment, agencyName);
                    } catch (Throwable t) {
                        android.util.Log.e("RequestAppointment", "Error enviando notificación", t);
                    }
                }
            } catch (Exception e) {
                android.util.Log.e("RequestAppointment", "Error al insertar turno", e);
            }

            final long finalInsertedId = insertedId;
            AppExecutors.getInstance().mainThread().post(() -> {
                btnConfirm.setEnabled(true);
                if (finalInsertedId > 0) {
                    showSuccessDialog(appointment);
                } else {
                    Toast.makeText(RequestAppointmentActivity.this, getString(R.string.error_occurred), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void showSuccessDialog(Appointment appointment) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("¡Turno Agendado con Éxito!")
                .setMessage(getString(R.string.appointment_success_msg,
                        appointment.getAgencyNombre(), appointment.getFecha(), appointment.getHora()))
                .setPositiveButton(R.string.btn_accept, (dialog, which) -> {
                    setResult(RESULT_OK);
                    finish();
                })
                .setCancelable(false)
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
