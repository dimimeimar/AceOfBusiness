package com.project.aceofbusiness.ui.fragments;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.models.Appointment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AppointmentDetailsFragment extends Fragment {
    private static final String ARG_APPOINTMENT_ID = "appointment_id";

    private TextView businessNameTV, requestedDateTV, requestedTimeTV;
    private TextView descriptionTV, statusTV, userEmailTV;
    private LinearLayout actionButtonsLayout, suggestLayout, suggestionInfoLayout;
    private Button acceptBtn, rejectBtn, suggestBtn, cancelAcceptedBtn;
    private Button selectSuggestedDateBtn, selectSuggestedTimeBtn, submitSuggestionBtn;
    private EditText rejectionReasonET;
    private TextView selectedSuggestedDateTV, selectedSuggestedTimeTV;
    private TextView suggestedDateInfoTV, suggestedTimeInfoTV;

    private String appointmentId;
    private Appointment appointment;
    private Date suggestedDate;
    private String suggestedTime;

    public AppointmentDetailsFragment() {
    }

    public static AppointmentDetailsFragment newInstance(String appointmentId) {
        AppointmentDetailsFragment fragment = new AppointmentDetailsFragment();
        Bundle args = new Bundle();
        args.putString(ARG_APPOINTMENT_ID, appointmentId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) appointmentId = getArguments().getString(ARG_APPOINTMENT_ID);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_appointment_details, container, false);
        initializeViews(view);
        loadAppointmentDetails();
        return view;
    }

    private void initializeViews(View view) {
        businessNameTV = view.findViewById(R.id.businessNameTV);
        requestedDateTV = view.findViewById(R.id.requestedDateTV);
        requestedTimeTV = view.findViewById(R.id.requestedTimeTV);
        descriptionTV = view.findViewById(R.id.descriptionTV);
        statusTV = view.findViewById(R.id.statusTV);
        userEmailTV = view.findViewById(R.id.userEmailTV);
        actionButtonsLayout = view.findViewById(R.id.actionButtonsLayout);
        suggestLayout = view.findViewById(R.id.suggestLayout);
        suggestionInfoLayout = view.findViewById(R.id.suggestionInfoLayout);
        acceptBtn = view.findViewById(R.id.acceptBtn);
        rejectBtn = view.findViewById(R.id.rejectBtn);
        suggestBtn = view.findViewById(R.id.suggestBtn);
        cancelAcceptedBtn = view.findViewById(R.id.cancelAcceptedBtn);
        selectSuggestedDateBtn = view.findViewById(R.id.selectSuggestedDateBtn);
        selectSuggestedTimeBtn = view.findViewById(R.id.selectSuggestedTimeBtn);
        submitSuggestionBtn = view.findViewById(R.id.submitSuggestionBtn);
        rejectionReasonET = view.findViewById(R.id.rejectionReasonET);
        selectedSuggestedDateTV = view.findViewById(R.id.selectedSuggestedDateTV);
        selectedSuggestedTimeTV = view.findViewById(R.id.selectedSuggestedTimeTV);
        suggestedDateInfoTV = view.findViewById(R.id.suggestedDateInfoTV);
        suggestedTimeInfoTV = view.findViewById(R.id.suggestedTimeInfoTV);
        setupClickListeners();
    }

    private void setupClickListeners() {
        acceptBtn.setOnClickListener(v -> acceptAppointment());
        rejectBtn.setOnClickListener(v -> toggleRejectLayout());
        suggestBtn.setOnClickListener(v -> toggleSuggestLayout());
        cancelAcceptedBtn.setOnClickListener(v -> cancelAcceptedAppointment());
        selectSuggestedDateBtn.setOnClickListener(v -> showDatePicker());
        selectSuggestedTimeBtn.setOnClickListener(v -> showTimePicker());
        submitSuggestionBtn.setOnClickListener(v -> submitSuggestion());
    }

    private void loadAppointmentDetails() {
        if (appointmentId == null) {
            Toast.makeText(getContext(), getString(R.string.invalid_appointment), Toast.LENGTH_SHORT).show();
            return;
        }

        SupabaseManager.getInstance().select(
                "appointments",
                "id=eq." + appointmentId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (results.length() == 0) {
                            getActivity().runOnUiThread(() ->
                                    Toast.makeText(getContext(), getString(R.string.appointment_not_found), Toast.LENGTH_SHORT).show());
                            return;
                        }
                        try {
                            JSONObject obj = results.getJSONObject(0);
                            appointment = new Appointment();
                            appointment.setId(obj.optString("id"));
                            appointment.setUserId(obj.optString("user_id"));
                            appointment.setBusinessId(obj.optString("business_id"));
                            appointment.setBusinessName(obj.optString("business_name"));
                            appointment.setRequestedTime(obj.optString("requested_time"));
                            appointment.setDescription(obj.optString("description"));
                            appointment.setStatus(obj.optString("status", "pending"));
                            appointment.setSuggestedTime(obj.optString("suggested_time"));
                            appointment.setRejectionReason(obj.optString("rejection_reason"));

                            appointment.setRequestedDate(parseSupabaseDate(obj.optString("requested_date")));
                            appointment.setSuggestedDate(parseSupabaseDate(obj.optString("suggested_date")));

                            getActivity().runOnUiThread(() -> {
                                displayAppointmentDetails();
                                loadUserEmail(appointment.getUserId());
                            });
                        } catch (Exception e) {
                            getActivity().runOnUiThread(() ->
                                    Toast.makeText(getContext(), getString(R.string.failed_to_parse_appointment), Toast.LENGTH_SHORT).show());
                        }
                    }

                    @Override
                    public void onError(String error) {
                        getActivity().runOnUiThread(() ->
                                Toast.makeText(getContext(), getString(R.string.failed_to_load_appointment), Toast.LENGTH_SHORT).show());
                    }
                }
        );
    }

    private void displayAppointmentDetails() {
        if (appointment == null) return;

        businessNameTV.setText(appointment.getBusinessName());

        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        if (appointment.getRequestedDate() != null)
            requestedDateTV.setText(dateFormat.format(appointment.getRequestedDate()));

        requestedTimeTV.setText(appointment.getRequestedTime());
        descriptionTV.setText(appointment.getDescription());
        statusTV.setText(getString(R.string.status_prefix, getStatusLabel(appointment.getStatus())));

        if ("suggested".equals(appointment.getStatus()) && appointment.getSuggestedDate() != null) {
            suggestionInfoLayout.setVisibility(View.VISIBLE);
            suggestedDateInfoTV.setText(getString(R.string.suggested_prefix, dateFormat.format(appointment.getSuggestedDate())));
            suggestedTimeInfoTV.setText(getString(R.string.time_prefix, appointment.getSuggestedTime()));
        }

        actionButtonsLayout.setVisibility("pending".equals(appointment.getStatus()) ? View.VISIBLE : View.GONE);
        cancelAcceptedBtn.setVisibility("accepted".equals(appointment.getStatus()) ? View.VISIBLE : View.GONE);
    }

    private void loadUserEmail(String userId) {
        SupabaseManager.getInstance().select(
                "users",
                "id=eq." + userId + "&select=email",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (results.length() > 0) {
                            try {
                                String email = results.getJSONObject(0).optString("email");
                                getActivity().runOnUiThread(() -> userEmailTV.setText(getString(R.string.user_prefix, email)));
                            } catch (Exception e) {}
                        }
                    }
                    @Override public void onError(String error) {}
                }
        );
    }


    private void cancelAcceptedAppointment() {
        JSONObject data = new JSONObject();
        try {
            data.put("status", "cancelled");
        } catch (Exception e) {
            Toast.makeText(getContext(), getString(R.string.error_with_message, e.getMessage()), Toast.LENGTH_SHORT).show();
            return;
        }

        SupabaseManager.getInstance().update("appointments", "id=eq." + appointmentId, data,
                new SupabaseManager.DbCallback() {
                    @Override
                    public void onSuccess(JSONObject result) {
                        if (getActivity() != null)
                            getActivity().runOnUiThread(() -> {
                                Toast.makeText(getContext(), getString(R.string.appointment_cancelled), Toast.LENGTH_SHORT).show();
                                getParentFragmentManager().popBackStack();
                            });
                    }

                    @Override
                    public void onError(String error) {
                        if (getActivity() != null)
                            getActivity().runOnUiThread(() ->
                                    Toast.makeText(getContext(), getString(R.string.failed_to_cancel_appointment), Toast.LENGTH_SHORT).show());
                    }
                });
    }

    private void acceptAppointment() {
        updateAppointmentStatus("accepted", null, null, null);
    }

    private void toggleRejectLayout() {
        if (rejectionReasonET.getVisibility() == View.VISIBLE) {
            String reason = rejectionReasonET.getText().toString().trim();
            if (!reason.isEmpty()) rejectAppointment(reason);
        } else {
            rejectionReasonET.setVisibility(View.VISIBLE);
            rejectionReasonET.requestFocus();
        }
    }

    private void rejectAppointment(String reason) {
        updateAppointmentStatus("rejected", reason, null, null);
    }

    private void toggleSuggestLayout() {
        suggestLayout.setVisibility(suggestLayout.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        new DatePickerDialog(getContext(),
                (view, year, month, dayOfMonth) -> {
                    Calendar selected = Calendar.getInstance();
                    selected.set(year, month, dayOfMonth);
                    suggestedDate = selected.getTime();
                    selectedSuggestedDateTV.setText(
                            new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(suggestedDate));
                    selectedSuggestedDateTV.setVisibility(View.VISIBLE);
                },
                calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();
        new TimePickerDialog(getContext(),
                (view, hourOfDay, minute) -> {
                    suggestedTime = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute);
                    selectedSuggestedTimeTV.setText(suggestedTime);
                    selectedSuggestedTimeTV.setVisibility(View.VISIBLE);
                },
                calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true
        ).show();
    }

    private void submitSuggestion() {
        if (suggestedDate == null) {
            Toast.makeText(getContext(), getString(R.string.please_select_a_date), Toast.LENGTH_SHORT).show();
            return;
        }
        if (suggestedTime == null || suggestedTime.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.please_select_a_time), Toast.LENGTH_SHORT).show();
            return;
        }
        updateAppointmentStatus("suggested", null, suggestedDate, suggestedTime);
    }

    private void updateAppointmentStatus(String status, String rejectionReason, Date suggestedDate, String suggestedTime) {
        try {
            JSONObject data = new JSONObject();
            data.put("status", status);
            if (rejectionReason != null) data.put("rejection_reason", rejectionReason);
            if (suggestedDate != null) {
                data.put("suggested_date", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault()).format(suggestedDate));
                data.put("suggested_time", suggestedTime);
            }

            SupabaseManager.getInstance().update("appointments", "id=eq." + appointmentId, data,
                    new SupabaseManager.DbCallback() {
                        @Override
                        public void onSuccess(JSONObject result) {
                            getActivity().runOnUiThread(() -> {
                                String message = "";
                                switch (status) {
                                    case "accepted": message = getString(R.string.appointment_accepted); break;
                                    case "rejected": message = getString(R.string.appointment_rejected); break;
                                    case "suggested": message = getString(R.string.alternative_date_suggested_msg); break;
                                }
                                Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
                                getParentFragmentManager().popBackStack();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            getActivity().runOnUiThread(() ->
                                    Toast.makeText(getContext(), getString(R.string.failed_to_update_appointment), Toast.LENGTH_SHORT).show());
                        }
                    });
        } catch (Exception e) {
            Toast.makeText(getContext(), getString(R.string.error_with_message, e.getMessage()), Toast.LENGTH_SHORT).show();
        }
    }

    private Date parseSupabaseDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return null;
        String[] formats = {
                "yyyy-MM-dd HH:mm:ssX",
                "yyyy-MM-dd'T'HH:mm:ssX",
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm:ss"
        };
        for (String format : formats) {
            try {
                return new SimpleDateFormat(format, Locale.getDefault()).parse(dateStr);
            } catch (Exception e) {}
        }
        return null;
    }

    private String getStatusLabel(String status) {
        switch (status) {
            case "accepted": return getString(R.string.status_accepted_label);
            case "rejected": return getString(R.string.status_rejected_label);
            case "suggested": return getString(R.string.status_suggested_label);
            case "cancelled": return getString(R.string.status_cancelled_label);
            default: return getString(R.string.status_pending_label);
        }
    }
}

