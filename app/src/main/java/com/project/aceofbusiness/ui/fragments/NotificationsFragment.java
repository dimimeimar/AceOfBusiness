package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.utils.JsonUtils;
import com.project.aceofbusiness.utils.UiUtils;
import com.project.aceofbusiness.utils.DateUtils;

import org.json.JSONArray;
import org.json.JSONObject;

public class NotificationsFragment extends BaseFragment {

    private LinearLayout notificationsContainer;
    private ProgressBar progressBar;
    private TextView emptyStateTV;
    private View markAllReadBtn;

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

        return view;
    }

    private void loadNotifications() {
        String currentUserId = SupabaseManager.getInstance().getCurrentUserId();
        if (currentUserId == null) return;

        if (notificationsContainer.getChildCount() == 0) progressBar.setVisibility(View.VISIBLE);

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
                                    String id = JsonUtils.string(obj, "id");
                                    String title = JsonUtils.string(obj, "title");
                                    String body = JsonUtils.string(obj, "body");
                                    boolean isRead = obj.optBoolean("is_read", false);
                                    String createdAt = JsonUtils.string(obj, "created_at");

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
        View item = getLayoutInflater().inflate(R.layout.item_notification, notificationsContainer, false);
        TextView titleTV = item.findViewById(R.id.notificationTitleTV);
        titleTV.setText(title);
        titleTV.setTextColor(requireContext().getColor(isRead ? R.color.text_secondary : R.color.text_primary));
        ((TextView) item.findViewById(R.id.notificationBodyTV)).setText(body);
        ((TextView) item.findViewById(R.id.notificationTimeTV)).setText(
                DateUtils.timeAgo(requireContext(), DateUtils.parseTimestamp(createdAt)));
        item.findViewById(R.id.unreadDot).setVisibility(isRead ? View.INVISIBLE : View.VISIBLE);
        if (!isRead) item.setOnClickListener(v -> markAsRead(id));
        return item;
    }

    private void notifyActivity() {
        if (getActivity() instanceof OnNotificationsReadListener) {
            ((OnNotificationsReadListener) getActivity()).onNotificationsRead();
        }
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
                            runOnUI(() -> {
                                loadNotifications();
                                notifyActivity();
                            });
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
                            runOnUI(() -> {
                                loadNotifications();
                                notifyActivity();
                            });
                        }
                        @Override public void onError(String error) {}
                    }
            );
        } catch (Exception e) {}
    }

    public interface OnNotificationsReadListener {
        void onNotificationsRead();
    }
}
