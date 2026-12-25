package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.utils.DateUtils;
import com.project.aceofbusiness.utils.JsonUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class NotificationsFragment extends BaseFragment {
    private final List<JSONObject> notifications = new ArrayList<>();
    private LinearLayout notificationsContainer;
    private ProgressBar progressBar;
    private View emptyState;

    public static NotificationsFragment newInstance() {
        return new NotificationsFragment();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_notifications, container, false);
        notificationsContainer = view.findViewById(R.id.notificationsContainer);
        progressBar = view.findViewById(R.id.progressBar);
        emptyState = view.findViewById(R.id.emptyState);
        if (!notifications.isEmpty()) showNotifications();
        loadNotifications();
        return view;
    }

    private String userFilter() {
        return "user_id=eq." + SupabaseManager.getInstance().getCurrentUserId();
    }

    private void loadNotifications() {
        if (SupabaseManager.getInstance().getCurrentUserId() == null) return;
        if (notifications.isEmpty()) progressBar.setVisibility(View.VISIBLE);

        SupabaseManager.getInstance().select("notifications", userFilter() + "&order=created_at.desc",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            progressBar.setVisibility(View.GONE);
                            notifications.clear();
                            for (int i = 0; i < results.length(); i++) {
                                JSONObject row = results.optJSONObject(i);
                                if (row != null) notifications.add(row);
                            }
                            showNotifications();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(getContext(), getString(R.string.no_connection_message), Toast.LENGTH_SHORT).show();
                        });
                    }
                });
    }

    private static boolean isRead(JSONObject notification) {
        return notification.optBoolean("is_read", false);
    }

    private void showNotifications() {
        notificationsContainer.removeAllViews();
        emptyState.setVisibility(notifications.isEmpty() ? View.VISIBLE : View.GONE);
        showSection(false, R.string.notifications_new, R.string.mark_all_as_read, v -> markAsRead(null));
        showSection(true, R.string.notifications_read, R.string.clear, v -> confirmClearRead());
    }

    private void showSection(boolean read, int title, int action, View.OnClickListener listener) {
        boolean headerAdded = false;
        for (JSONObject notification : notifications) {
            if (isRead(notification) != read) continue;
            if (!headerAdded) {
                View header = getLayoutInflater().inflate(R.layout.item_notification_header, notificationsContainer, false);
                ((TextView) header.findViewById(R.id.headerTitleTV)).setText(title);
                Button button = header.findViewById(R.id.headerActionButton);
                button.setText(action);
                button.setOnClickListener(listener);
                notificationsContainer.addView(header);
                headerAdded = true;
            }
            notificationsContainer.addView(createItem(notification, read));
        }
    }

    private View createItem(JSONObject notification, boolean read) {
        View item = getLayoutInflater().inflate(R.layout.item_notification, notificationsContainer, false);
        ImageView icon = item.findViewById(R.id.notificationIcon);
        TextView title = item.findViewById(R.id.notificationTitleTV);
        TextView body = item.findViewById(R.id.notificationBodyTV);
        String bodyText = JsonUtils.string(notification, "body");

        icon.setImageResource(iconFor(notification));
        title.setText(JsonUtils.string(notification, "title"));
        body.setText(bodyText);
        body.setVisibility(bodyText.isEmpty() ? View.GONE : View.VISIBLE);
        ((TextView) item.findViewById(R.id.notificationTimeTV)).setText(DateUtils.timeAgo(requireContext(),
                DateUtils.parseTimestamp(JsonUtils.string(notification, "created_at"))));

        if (read) {
            icon.setBackgroundResource(R.drawable.notification_icon_read);
            icon.setColorFilter(requireContext().getColor(R.color.text_secondary));
            title.setTextColor(requireContext().getColor(R.color.text_secondary));
        } else {
            item.setOnClickListener(v -> markAsRead(notification));
        }
        item.findViewById(R.id.deleteNotificationButton).setOnClickListener(v ->
                delete("&id=eq." + JsonUtils.string(notification, "id")));
        return item;
    }

    private int iconFor(JSONObject notification) {
        String type = JsonUtils.string(notification, "type") + JsonUtils.string(notification, "reference_type");
        if (type.contains("appointment")) return R.drawable.ic_calendar;
        if (type.contains("like")) return R.drawable.ic_heart_outline;
        if (type.contains("follow")) return R.drawable.ic_users;
        if (type.contains("rating")) return R.drawable.ic_star;
        return R.drawable.ic_bell;
    }

    private void markAsRead(JSONObject single) {
        String filter = userFilter() + (single != null
                ? "&id=eq." + JsonUtils.string(single, "id") : "&is_read=eq.false");
        JSONObject data = new JSONObject();
        try {
            data.put("is_read", true);
        } catch (JSONException e) {
            return;
        }

        SupabaseManager.getInstance().update("notifications", filter, data, new SupabaseManager.DbCallback() {
            @Override
            public void onSuccess(JSONObject result) {
                reloadAfterChange();
            }

            @Override
            public void onError(String error) {
                runOnUI(() -> Toast.makeText(getContext(), getString(R.string.no_connection_message), Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void confirmClearRead() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.clear_read)
                .setMessage(R.string.clear_read_question)
                .setPositiveButton(R.string.delete, (dialog, which) -> delete("&is_read=eq.true"))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void delete(String filter) {
        SupabaseManager.getInstance().deleteReturning("notifications", userFilter() + filter,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray deleted) {
                        if (deleted.length() == 0) showDeleteError();
                        reloadAfterChange();
                    }

                    @Override
                    public void onError(String error) {
                        showDeleteError();
                    }
                });
    }

    private void showDeleteError() {
        runOnUI(() -> Toast.makeText(getContext(), getString(R.string.notification_delete_failed), Toast.LENGTH_LONG).show());
    }

    private void reloadAfterChange() {
        runOnUI(() -> {
            loadNotifications();
            if (getActivity() instanceof OnNotificationsReadListener) {
                ((OnNotificationsReadListener) getActivity()).onNotificationsRead();
            }
        });
    }

    public interface OnNotificationsReadListener {
        void onNotificationsRead();
    }
}
