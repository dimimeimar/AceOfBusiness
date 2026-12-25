package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
import java.util.Date;
import java.util.Locale;

public class UserAppointmentDetailsFragment extends Fragment {
    private static final String ARG_APPOINTMENT_ID = "appointment_id";

    private TextView businessNameTV, requestedDateTV, requestedTimeTV;
    private TextView descriptionTV, statusTV;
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
                            if (getActivity() != null)
                                getActivity().runOnUiThread(() ->
                                        Toast.makeText(getContext(), getString(R.string.appointment_not_found), Toast.LENGTH_SHORT).show());
                            return;
                        }
                        try {
                            JSONObject obj = results.getJSONObject(0);
                            appointment = new Appointment();
                            appointment.setId(obj.optString("id"));
                            appointment.setBusinessId(obj.optString("business_id"));
                            appointment.setBusinessName(obj.optString("business_name"));
                            appointment.setRequestedTime(obj.optString("requested_time"));
                            appointment.setDescription(obj.optString("description"));
                            appointment.setStatus(obj.optString("status", "pending"));
                            appointment.setSuggestedTime(obj.optString("suggested_time"));

                            appointment.setRequestedDate(parseSupabaseDate(obj.optString("requested_date")));
                            appointment.setSuggestedDate(parseSupabaseDate(obj.optString("suggested_date")));

                            if (getActivity() != null)
                                getActivity().runOnUiThread(() -> displayAppointmentDetails());
                        } catch (Exception e) {
                            if (getActivity() != null)
                                getActivity().runOnUiThread(() ->
                                        Toast.makeText(getContext(), getString(R.string.failed_to_parse_appointment), Toast.LENGTH_SHORT).show());
                        }
                    }

                    @Override
                    public void onError(String error) {
                        if (getActivity() != null)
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

        if (appointment.getRequestedDate() != null) {
            requestedDateTV.setText(getString(R.string.requested_date_prefix, dateFormat.format(appointment.getRequestedDate())));
        } else {
            requestedDateTV.setText(getString(R.string.requested_date_prefix, getString(R.string.date_placeholder_dash)));
        }

        requestedTimeTV.setText(getString(R.string.requested_time_prefix, appointment.getRequestedTime()));
        descriptionTV.setText(appointment.getDescription());

        String status = appointment.getStatus();
        statusTV.setText(getString(R.string.status_prefix, getStatusLabel(status)));

        if ("suggested".equals(status) && appointment.getSuggestedDate() != null) {
            suggestedDateLayout.setVisibility(View.VISIBLE);
            suggestedDateInfoTV.setText(getString(R.string.suggested_date_prefix, dateFormat.format(appointment.getSuggestedDate())));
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
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault());
            JSONObject data = new JSONObject();
            data.put("status", "accepted");
            data.put("requested_date", sdf.format(appointment.getSuggestedDate()));
            data.put("requested_time", appointment.getSuggestedTime());
            data.put("suggested_date", JSONObject.NULL);
            data.put("suggested_time", JSONObject.NULL);

            SupabaseManager.getInstance().update("appointments", "id=eq." + appointmentId, data,
                    new SupabaseManager.DbCallback() {
                        @Override
                        public void onSuccess(JSONObject result) {
                            if (getActivity() != null)
                                getActivity().runOnUiThread(() -> {
                                    Toast.makeText(getContext(), getString(R.string.suggested_date_accepted), Toast.LENGTH_SHORT).show();
                                    getParentFragmentManager().popBackStack();
                                });
                        }

                        @Override
                        public void onError(String error) {
                            if (getActivity() != null)
                                getActivity().runOnUiThread(() ->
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
        } catch (Exception e) {
            Toast.makeText(getContext(), getString(R.string.error_with_message, e.getMessage()), Toast.LENGTH_SHORT).show();
        }
    }


    private void notifyBusinessOwnerOfCancellation() {
        if (appointment == null) return;

        final String notifTitle = getString(R.string.appointment_cancelled_notification_title);
        final String notifBody = getString(R.string.appointment_cancelled_notification_body, appointment.getBusinessName());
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
                            String ownerId = results.getJSONObject(0).optString("owner_id");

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
        String accessToken = SupabaseManager.getInstance().getAccessToken();

        new Thread(() -> {
            try {
                JSONObject data = new JSONObject();
                data.put("user_id", userId);
                data.put("title", title);
                data.put("body", body);
                data.put("type", "appointment_status");
                data.put("reference_id", appointmentId);
                data.put("reference_type", "appointment");

                okhttp3.Request request = new okhttp3.Request.Builder()
                        .url("https://ycoylrscbbnrmbgrsjtg.supabase.co/functions/v1/send-push-notification")
                        .addHeader("Authorization", "Bearer " + accessToken)
                        .addHeader("Content-Type", "application/json")
                        .post(okhttp3.RequestBody.create(data.toString(),
                                okhttp3.MediaType.parse("application/json")))
                        .build();

                okhttp3.OkHttpClient client = new okhttp3.OkHttpClient();
                okhttp3.Response response = client.newCall(request).execute();
                response.close();
            } catch (Exception e) {}
        }).start();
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