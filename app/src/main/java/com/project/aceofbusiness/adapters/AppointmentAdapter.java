package com.project.aceofbusiness.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.models.Appointment;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class AppointmentAdapter extends BaseAdapter {
    private Context context;
    private List<Appointment> appointments;
    private LayoutInflater inflater;
    private OnAppointmentActionListener actionListener;

    public interface OnAppointmentActionListener {
        void onAppointmentAction(Appointment appointment, String action);
    }

    public AppointmentAdapter(Context context, List<Appointment> appointments, OnAppointmentActionListener listener) {
        this.context = context;
        this.appointments = appointments;
        this.inflater = LayoutInflater.from(context);
        this.actionListener = listener;
    }

    @Override
    public int getCount() {
        return appointments.size();
    }

    @Override
    public Object getItem(int position) {
        return appointments.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        if (convertView == null) {
            convertView = inflater.inflate(R.layout.appointment_item, parent, false);
            holder = new ViewHolder();
            holder.businessNameTV = convertView.findViewById(R.id.businessNameTV);
            holder.appointmentDateTV = convertView.findViewById(R.id.appointmentDateTV);
            holder.appointmentTimeTV = convertView.findViewById(R.id.appointmentTimeTV);
            holder.statusTV = convertView.findViewById(R.id.statusTV);
            holder.statusIcon = convertView.findViewById(R.id.statusIcon);
            holder.descriptionTV = convertView.findViewById(R.id.descriptionTV);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Appointment appointment = appointments.get(position);

        holder.businessNameTV.setText(appointment.getBusinessName());

        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        if (appointment.getRequestedDate() != null) {
            holder.appointmentDateTV.setText(dateFormat.format(appointment.getRequestedDate()));
        } else {
            holder.appointmentDateTV.setText(appointment.getRequestedTime() != null ? appointment.getRequestedTime() : "-");
        }
        holder.appointmentTimeTV.setText(appointment.getRequestedTime());

        if (appointment.getDescription() != null && appointment.getDescription().length() > 50) {
            holder.descriptionTV.setText(appointment.getDescription().substring(0, 50) + "...");
        } else {
            holder.descriptionTV.setText(appointment.getDescription());
        }

        String status = appointment.getStatus();

        switch (status.toLowerCase()) {
            case "pending":
                holder.statusTV.setText(context.getString(R.string.status_pending_label));
                holder.statusTV.setTextColor(0xFFFFA500);
                holder.statusIcon.setImageResource(android.R.drawable.ic_menu_info_details);
                break;
            case "accepted":
                holder.statusTV.setText(context.getString(R.string.status_accepted_label));
                holder.statusTV.setTextColor(0xFF4CAF50);
                holder.statusIcon.setImageResource(android.R.drawable.checkbox_on_background);
                break;
            case "rejected":
                holder.statusTV.setText(context.getString(R.string.status_rejected_label));
                holder.statusTV.setTextColor(0xFFF44336);
                holder.statusIcon.setImageResource(android.R.drawable.ic_delete);
                break;
            case "suggested":
                holder.statusTV.setText(context.getString(R.string.status_suggested_label));
                holder.statusTV.setTextColor(0xFF2196F3);
                holder.statusIcon.setImageResource(android.R.drawable.ic_menu_edit);
                break;
            case "cancelled":
                holder.statusTV.setText(context.getString(R.string.status_cancelled_label));
                holder.statusTV.setTextColor(0xFF9E9E9E);
                holder.statusIcon.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
                break;
        }

        convertView.setOnClickListener(v -> {
            if (actionListener != null) {
                actionListener.onAppointmentAction(appointment, "view");
            }
        });

        return convertView;
    }

    public void updateAppointments(List<Appointment> newAppointments) {
        this.appointments = newAppointments;
        notifyDataSetChanged();
    }

    private static class ViewHolder {
        TextView businessNameTV;
        TextView appointmentDateTV;
        TextView appointmentTimeTV;
        TextView statusTV;
        ImageView statusIcon;
        TextView descriptionTV;
    }
}