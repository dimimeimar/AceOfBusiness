package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.models.Appointment;
import com.project.aceofbusiness.utils.DateUtils;
import com.project.aceofbusiness.utils.JsonUtils;

import org.json.JSONArray;
import org.json.JSONObject;

public class UserAppointmentDetailsFragment extends BaseFragment {
    private static final String ARG_APPOINTMENT_ID = "appointment_id";

    private TextView businessNameTV, requestedDateTV, requestedTimeTV;
    private TextView descriptionTV, statusTV, rejectionReasonTV;
    private LinearLayout suggestedDateLayout;
    private TextView suggestedDateInfoTV, suggestedTimeInfoTV;
    private Button acceptSuggestedDateBtn, cancelAppointmentBtn;

    private String appointmentId;
    private Appointment appointment;

    public UserAppointmentDetailsFragment() {
    }

    public static UserAppointmentDetailsFragment newInstance(String appointmentId) {
        UserAppointmentDetailsFragment fragment = new UserAppointmentDetailsFragment();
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
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_user_appointment_details, container, false);
        initializeViews(view);
        setupClickListeners();
        loadAppointmentDetails();
        return view;
    }

    private void initializeViews(View view) {
        businessNameTV = view.findViewById(R.id.businessNameTV);
        requestedDateTV = view.findViewById(R.id.requestedDateTV);
        requestedTimeTV = view.findViewById(R.id.requestedTimeTV);
        descriptionTV = view.findViewById(R.id.descriptionTV);
        statusTV = view.findViewById(R.id.statusTV);
        rejectionReasonTV = view.findViewById(R.id.rejectionReasonTV);
        suggestedDateLayout = view.findViewById(R.id.suggestedDateLayout);
        suggestedDateInfoTV = view.findViewById(R.id.suggestedDateInfoTV);
        suggestedTimeInfoTV = view.findViewById(R.id.suggestedTimeInfoTV);
        acceptSuggestedDateBtn = view.findViewById(R.id.acceptSuggestedDateBtn);
        cancelAppointmentBtn = view.findViewById(R.id.cancelAppointmentBtn);
    }

    private void setupClickListeners() {
        acceptSuggestedDateBtn.setOnClickListener(v -> acceptSuggestedDate());
        cancelAppointmentBtn.setOnClickListener(v -> cancelAppointment());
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
                            runOnUI(() ->
                                    Toast.makeText(getContext(), getString(R.string.appointment_not_found), Toast.LENGTH_SHORT).show());
                            return;
                        }
                        try {
                            JSONObject obj = results.getJSONObject(0);
                            appointment = new Appointment();
                            appointment.setId(JsonUtils.string(obj, "id"));
                            appointment.setBusinessId(JsonUtils.string(obj, "business_id"));
                            appointment.setBusinessName(JsonUtils.string(obj, "business_name"));
                            appointment.setRequestedTime(JsonUtils.string(obj, "requested_time"));
                            appointment.setDescription(JsonUtils.string(obj, "description"));
                            appointment.setStatus(JsonUtils.string(obj, "status", "pending"));
                            appointment.setRejectionReason(JsonUtils.string(obj, "rejection_reason"));
                            appointment.setSuggestedTime(JsonUtils.string(obj, "suggested_time"));

                            appointment.setRequestedDate(DateUtils.parseDay(JsonUtils.string(obj, "requested_date")));
                            appointment.setSuggestedDate(DateUtils.parseDay(JsonUtils.string(obj, "suggested_date")));

                            runOnUI(() -> displayAppointmentDetails());
                        } catch (Exception e) {
                            runOnUI(() ->
                                    Toast.makeText(getContext(), getString(R.string.failed_to_parse_appointment), Toast.LENGTH_SHORT).show());
                        }
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() ->
                                Toast.makeText(getContext(), getString(R.string.failed_to_load_appointment), Toast.LENGTH_SHORT).show());
                    }
                }
        );
    }

    private void displayAppointmentDetails() {
        if (appointment == null) return;

        businessNameTV.setText(appointment.getBusinessName());

        if (appointment.getRequestedDate() != null) {
            requestedDateTV.setText(getString(R.string.requested_date_prefix, DateUtils.formatDay(appointment.getRequestedDate())));
        } else {
            requestedDateTV.setText(getString(R.string.requested_date_prefix, getString(R.string.date_placeholder_dash)));
        }

        requestedTimeTV.setText(getString(R.string.requested_time_prefix, appointment.getRequestedTime()));
        descriptionTV.setText(appointment.getDescription());

        String status = appointment.getStatus();
        statusTV.setText(getString(R.string.status_prefix, getStatusLabel(status)));

        String reason = appointment.getRejectionReason();
        boolean showReason = "rejected".equals(status) && reason != null && !reason.isEmpty();
        rejectionReasonTV.setVisibility(showReason ? View.VISIBLE : View.GONE);
        if (showReason) rejectionReasonTV.setText(getString(R.string.rejection_reason_prefix, reason));

        if ("suggested".equals(status) && appointment.getSuggestedDate() != null) {
            suggestedDateLayout.setVisibility(View.VISIBLE);
            suggestedDateInfoTV.setText(getString(R.string.suggested_date_prefix, DateUtils.formatDay(appointment.getSuggestedDate())));
            suggestedTimeInfoTV.setText(getString(R.string.suggested_time_prefix, appointment.getSuggestedTime()));
        } else {
            suggestedDateLayout.setVisibility(View.GONE);
        }

        if ("rejected".equals(status) || "cancelled".equals(status)) {
            cancelAppointmentBtn.setVisibility(View.GONE);
        }
    }

    private void acceptSuggestedDate() {
        if (appointment == null || appointment.getSuggestedDate() == null) {
            Toast.makeText(getContext(), getString(R.string.no_suggested_date_to_accept), Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONObject data = new JSONObject();
            data.put("status", "accepted");
            data.put("requested_date", DateUtils.toWireDay(appointment.getSuggestedDate()));
            data.put("requested_time", appointment.getSuggestedTime());
            data.put("suggested_date", JSONObject.NULL);
            data.put("suggested_time", JSONObject.NULL);

            SupabaseManager.getInstance().update("appointments", "id=eq." + appointmentId, data,
                    new SupabaseManager.DbCallback() {
                        @Override
                        public void onSuccess(JSONObject result) {
                            runOnUI(() -> {
                                Toast.makeText(getContext(), getString(R.string.suggested_date_accepted), Toast.LENGTH_SHORT).show();
                                closeScreen();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            runOnUI(() ->
                                    Toast.makeText(getContext(), getString(R.string.failed_to_accept_suggested_date), Toast.LENGTH_SHORT).show());
                        }
                    });
        } catch (Exception e) {
            Toast.makeText(getContext(), getString(R.string.error_with_message, e.getMessage()), Toast.LENGTH_SHORT).show();
        }
    }

    private void cancelAppointment() {
        if (appointment == null) return;

        try {
            JSONObject data = new JSONObject();
            data.put("status", "cancelled");

            SupabaseManager.getInstance().update("appointments", "id=eq." + appointmentId, data,
                    new SupabaseManager.DbCallback() {
                        @Override
                        public void onSuccess(JSONObject result) {
                            notifyBusinessOwnerOfCancellation();
                            runOnUI(() -> {
                                Toast.makeText(getContext(), getString(R.string.appointment_cancelled), Toast.LENGTH_SHORT).show();
                                closeScreen();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            runOnUI(() ->
                                    Toast.makeText(getContext(), getString(R.string.failed_to_cancel_appointment), Toast.LENGTH_SHORT).show());
                        }
                    });
        } catch (Exception e) {
            Toast.makeText(getContext(), getString(R.string.error_with_message, e.getMessage()), Toast.LENGTH_SHORT).show();
        }
    }

    private void notifyBusinessOwnerOfCancellation() {
        android.content.Context notificationContext = getContext();
        if (appointment == null || notificationContext == null) return;

        final String notifTitle = notificationContext.getString(R.string.appointment_cancelled_notification_title);
        final String notifBody = notificationContext.getString(R.string.appointment_cancelled_notification_body, appointment.getBusinessName());
        final String businessId = appointment.getBusinessId();
        final String appointmentId = appointment.getId();

        SupabaseManager.getInstance().select(
                "businesses",
                "id=eq." + businessId + "&select=owner_id",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (results.length() == 0) return;
                        try {
                            String ownerId = JsonUtils.string(results.getJSONObject(0), "owner_id");

                            JSONObject notifData = new JSONObject();
                            notifData.put("user_id", ownerId);
                            notifData.put("title", notifTitle);
                            notifData.put("body", notifBody);
                            notifData.put("is_read", false);

                            SupabaseManager.getInstance().insert("notifications", notifData, new SupabaseManager.DbCallback() {
                                @Override public void onSuccess(JSONObject result) {}
                                @Override public void onError(String error) {}
                            });

                            sendPushNotification(ownerId, notifTitle, notifBody, appointmentId);
                        } catch (Exception e) {}
                    }

                    @Override
                    public void onError(String error) {}
                }
        );
    }

    private void sendPushNotification(String userId, String title, String body, String appointmentId) {
        try {
            JSONObject data = new JSONObject();
            data.put("user_id", userId);
            data.put("title", title);
            data.put("body", body);
            data.put("type", "appointment_status");
            data.put("reference_id", appointmentId);
            data.put("reference_type", "appointment");

            SupabaseManager.getInstance().invokeFunction("send-push-notification", data, new SupabaseManager.SimpleCallback() {
                @Override public void onSuccess() {}
                @Override public void onError(String error) {}
            });
        } catch (Exception e) {}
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
