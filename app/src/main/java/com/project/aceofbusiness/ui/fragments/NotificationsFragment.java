package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public class NotificationsFragment extends Fragment {

    private LinearLayout notificationsContainer;
    private ProgressBar progressBar;
    private TextView emptyStateTV;
    private TextView markAllReadBtn;


    public static NotificationsFragment newInstance() {
        return new NotificationsFragment();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_notifications, container, false);

        notificationsContainer = view.findViewById(R.id.notificationsContainer);
        progressBar = view.findViewById(R.id.progressBar);
        emptyStateTV = view.findViewById(R.id.emptyStateTV);
        markAllReadBtn = view.findViewById(R.id.markAllReadBtn);

        markAllReadBtn.setOnClickListener(v -> markAllAsRead());
        loadNotifications();
        if (getActivity() instanceof OnNotificationsReadListener) {
            ((OnNotificationsReadListener) getActivity()).onNotificationsRead();
        }

        return view;
    }

    private void loadNotifications() {
        String currentUserId = SupabaseManager.getInstance().getCurrentUserId();
        if (currentUserId == null) return;

        progressBar.setVisibility(View.VISIBLE);
        notificationsContainer.removeAllViews();

        SupabaseManager.getInstance().select(
                "notifications",
                "user_id=eq." + currentUserId + "&order=created_at.desc",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            progressBar.setVisibility(View.GONE);
                            notificationsContainer.removeAllViews();

                            if (results.length() == 0) {
                                emptyStateTV.setVisibility(View.VISIBLE);
                                markAllReadBtn.setVisibility(View.GONE);
                                return;
                            }

                            emptyStateTV.setVisibility(View.GONE);
                            markAllReadBtn.setVisibility(View.VISIBLE);

                            for (int i = 0; i < results.length(); i++) {
                                try {
                                    JSONObject obj = results.getJSONObject(i);
                                    String id = obj.optString("id");
                                    String title = obj.optString("title");
                                    String body = obj.optString("body");
                                    boolean isRead = obj.optBoolean("is_read", false);
                                    String createdAt = obj.optString("created_at");

                                    View itemView = createNotificationItem(id, title, body, isRead, createdAt);
                                    notificationsContainer.addView(itemView);
                                } catch (Exception e) {}
                            }
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> progressBar.setVisibility(View.GONE));
                    }
                }
        );
    }

    private View createNotificationItem(String id, String title, String body, boolean isRead, String createdAt) {
        LinearLayout item = new LinearLayout(getContext());
        item.setOrientation(LinearLayout.VERTICAL);
        item.setPadding(48, 32, 48, 32);
        item.setBackgroundColor(isRead ? 0xFF0A0A0A : 0xFF1A1A1A);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, 2);
        item.setLayoutParams(params);

        LinearLayout headerRow = new LinearLayout(getContext());
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView titleTV = new TextView(getContext());
        titleTV.setText(title);
        titleTV.setTextColor(isRead ? 0xFFC3BEBE : 0xFFFFFFFF);
        titleTV.setTextSize(15);
        titleTV.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        titleTV.setLayoutParams(titleParams);
        headerRow.addView(titleTV);

        TextView timeTV = new TextView(getContext());
        timeTV.setText(getTimeAgo(createdAt));
        timeTV.setTextColor(0xFF666666);
        timeTV.setTextSize(11);
        timeTV.setGravity(android.view.Gravity.END);
        headerRow.addView(timeTV);

        item.addView(headerRow);

        TextView bodyTV = new TextView(getContext());
        bodyTV.setText(body);
        bodyTV.setTextColor(0xFFC3BEBE);
        bodyTV.setTextSize(13);
        LinearLayout.LayoutParams bodyParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        bodyParams.setMargins(0, 8, 0, 0);
        bodyTV.setLayoutParams(bodyParams);
        item.addView(bodyTV);

        if (!isRead) {
            LinearLayout footerRow = new LinearLayout(getContext());
            footerRow.setOrientation(LinearLayout.HORIZONTAL);
            footerRow.setGravity(android.view.Gravity.END);
            LinearLayout.LayoutParams footerParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            footerParams.setMargins(0, 12, 0, 0);
            footerRow.setLayoutParams(footerParams);

            TextView markReadBtn = new TextView(getContext());
            markReadBtn.setText(getString(R.string.mark_as_read));
            markReadBtn.setTextColor(0xFFC3BEBE);
            markReadBtn.setTextSize(12);
            markReadBtn.setClickable(true);
            markReadBtn.setFocusable(true);
            markReadBtn.setOnClickListener(v -> markAsRead(id));
            footerRow.addView(markReadBtn);

            item.addView(footerRow);
        }

        View divider = new View(getContext());
        divider.setBackgroundColor(0xFF333333);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 1);
        divider.setLayoutParams(dividerParams);

        LinearLayout wrapper = new LinearLayout(getContext());
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        wrapper.addView(item);
        wrapper.addView(divider);

        return wrapper;
    }

    private void markAsRead(String notificationId) {
        try {
            JSONObject data = new JSONObject();
            data.put("is_read", true);

            SupabaseManager.getInstance().update(
                    "notifications",
                    "id=eq." + notificationId,
                    data,
                    new SupabaseManager.DbCallback() {
                        @Override
                        public void onSuccess(JSONObject result) {
                            runOnUI(() -> loadNotifications());
                        }
                        @Override public void onError(String error) {}
                    }
            );
        } catch (Exception e) {}
    }

    private void markAllAsRead() {
        String currentUserId = SupabaseManager.getInstance().getCurrentUserId();
        if (currentUserId == null) return;

        try {
            JSONObject data = new JSONObject();
            data.put("is_read", true);

            SupabaseManager.getInstance().update(
                    "notifications",
                    "user_id=eq." + currentUserId + "&is_read=eq.false",
                    data,
                    new SupabaseManager.DbCallback() {
                        @Override
                        public void onSuccess(JSONObject result) {
                            runOnUI(() -> loadNotifications());
                        }
                        @Override public void onError(String error) {}
                    }
            );
        } catch (Exception e) {}
    }

    private String getTimeAgo(String dateStr) {
        try {
            if (dateStr == null || dateStr.isEmpty()) return "";
            String[] formats = {
                    "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
                    "yyyy-MM-dd'T'HH:mm:ssXXX",
                    "yyyy-MM-dd'T'HH:mm:ss",
                    "yyyy-MM-dd HH:mm:ssX"
            };
            Date date = null;
            for (String format : formats) {
                try {
                    date = new SimpleDateFormat(format, Locale.getDefault()).parse(dateStr);
                    if (date != null) break;
                } catch (Exception e) {}
            }
            if (date == null) return "";
            long diff = System.currentTimeMillis() - date.getTime();
            if (diff < TimeUnit.MINUTES.toMillis(1)) return getString(R.string.just_now);
            else if (diff < TimeUnit.HOURS.toMillis(1)) return TimeUnit.MILLISECONDS.toMinutes(diff) + getString(R.string.time_minutes);
            else if (diff < TimeUnit.DAYS.toMillis(1)) return TimeUnit.MILLISECONDS.toHours(diff) + getString(R.string.time_hours);
            else return TimeUnit.MILLISECONDS.toDays(diff) + getString(R.string.time_days);
        } catch (Exception e) {
            return "";
        }
    }

    private void runOnUI(Runnable action) {
        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(action);
        }
    }

    public interface OnNotificationsReadListener {
        void onNotificationsRead();
    }
}