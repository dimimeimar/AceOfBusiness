package com.project.aceofbusiness.ui.fragments;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class BookAppointmentFragment extends Fragment {
    private static final String ARG_BUSINESS_ID = "business_id";
    private static final String ARG_BUSINESS_NAME = "business_name";

    private TextView businessNameTV;
    private Button selectDateBtn, selectTimeBtn, submitAppointmentBtn;
    private EditText descriptionET;
    private TextView selectedDateTV, selectedTimeTV;

    private String businessId;
    private String businessName;
    private Date selectedDate;
    private String selectedTime;

    public BookAppointmentFragment() {
    }

    public static BookAppointmentFragment newInstance(String businessId, String businessName) {
        BookAppointmentFragment fragment = new BookAppointmentFragment();
        Bundle args = new Bundle();
        args.putString(ARG_BUSINESS_ID, businessId);
        args.putString(ARG_BUSINESS_NAME, businessName);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            businessId = getArguments().getString(ARG_BUSINESS_ID);
            businessName = getArguments().getString(ARG_BUSINESS_NAME);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_book_appointment, container, false);
        initializeViews(view);
        setupClickListeners();
        return view;
    }

    private void initializeViews(View view) {
        businessNameTV = view.findViewById(R.id.businessNameTV);
        selectDateBtn = view.findViewById(R.id.selectDateBtn);
        selectTimeBtn = view.findViewById(R.id.selectTimeBtn);
        descriptionET = view.findViewById(R.id.descriptionET);
        selectedDateTV = view.findViewById(R.id.selectedDateTV);
        selectedTimeTV = view.findViewById(R.id.selectedTimeTV);
        submitAppointmentBtn = view.findViewById(R.id.submitAppointmentBtn);
        businessNameTV.setText(businessName);
    }

    private void setupClickListeners() {
        selectDateBtn.setOnClickListener(v -> showDatePicker());
        selectTimeBtn.setOnClickListener(v -> showTimePicker());
        submitAppointmentBtn.setOnClickListener(v -> submitAppointment());
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(
                getContext(),
                R.style.CustomDatePickerTheme,
                (view, year, month, dayOfMonth) -> {
                    Calendar selected = Calendar.getInstance();
                    selected.set(year, month, dayOfMonth);
                    selectedDate = selected.getTime();
                    selectedDateTV.setText(new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selectedDate));
                    selectedDateTV.setVisibility(View.VISIBLE);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        dialog.getDatePicker().setMinDate(System.currentTimeMillis());
        dialog.show();
    }

    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();
        new TimePickerDialog(
                getContext(),
                R.style.CustomTimePickerTheme,
                (view, hourOfDay, minute) -> {
                    selectedTime = String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute);
                    selectedTimeTV.setText(selectedTime);
                    selectedTimeTV.setVisibility(View.VISIBLE);
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
        ).show();
    }

    private void submitAppointment() {
        String description = descriptionET.getText().toString().trim();

        if (selectedDate == null) {
            Toast.makeText(getContext(), getString(R.string.please_select_a_date), Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedTime == null || selectedTime.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.please_select_a_time), Toast.LENGTH_SHORT).show();
            return;
        }
        if (description.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.please_enter_a_description), Toast.LENGTH_SHORT).show();
            return;
        }

        String currentUserId = UserManager.getInstance().getCurrentUserId();
        if (currentUserId == null) {
            Toast.makeText(getContext(), getString(R.string.user_not_authenticated), Toast.LENGTH_SHORT).show();
            return;
        }

        submitAppointmentBtn.setEnabled(false);
        submitAppointmentBtn.setText(getString(R.string.submitting));

        try {
            JSONObject data = new JSONObject();
            data.put("user_id", currentUserId);
            data.put("business_id", businessId);
            data.put("business_name", businessName);
            data.put("requested_date", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault()).format(selectedDate));
            data.put("requested_time", selectedTime);
            data.put("description", description);
            data.put("status", "pending");

            SupabaseManager.getInstance().insert("appointments", data, new SupabaseManager.DbCallback() {
                @Override
                public void onSuccess(JSONObject result) {
                    getActivity().runOnUiThread(() -> {
                        submitAppointmentBtn.setEnabled(true);
                        submitAppointmentBtn.setText(getString(R.string.submit_appointment));
                        Toast.makeText(getContext(), getString(R.string.appointment_submitted_successfully), Toast.LENGTH_LONG).show();
                        getParentFragmentManager().popBackStack();
                    });
                }

                @Override
                public void onError(String error) {
                    getActivity().runOnUiThread(() -> {
                        submitAppointmentBtn.setEnabled(true);
                        submitAppointmentBtn.setText(getString(R.string.submit_appointment));
                    });
                }
            });
        } catch (Exception e) {
            submitAppointmentBtn.setEnabled(true);
            submitAppointmentBtn.setText(getString(R.string.submit_appointment));
            Toast.makeText(getContext(), getString(R.string.error_with_message, e.getMessage()), Toast.LENGTH_SHORT).show();
        }
    }
}