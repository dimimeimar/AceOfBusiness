package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.models.Post;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class StatisticsFragment extends Fragment {
    private TextView totalBusinessesTV, totalPostsTV, totalLikesTV, totalFollowersTV;
    private TextView avgRatingTV, totalRatingsTV, mostLikedPostTV, bestRatedBusinessTV;
    private LinearLayout statsContainer;
    private ProgressBar progressBar;

    private UserManager userManager;
    private List<Business> userBusinesses;
    private List<Post> userPosts;

    public StatisticsFragment() {
    }

    public static StatisticsFragment newInstance() {
        return new StatisticsFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userManager = UserManager.getInstance();
        userBusinesses = new ArrayList<>();
        userPosts = new ArrayList<>();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_statistics, container, false);
        initializeViews(view);
        loadStatistics();
        return view;
    }

    private void initializeViews(View view) {
        totalBusinessesTV = view.findViewById(R.id.totalBusinessesTV);
        totalPostsTV = view.findViewById(R.id.totalPostsTV);
        totalLikesTV = view.findViewById(R.id.totalLikesTV);
        totalFollowersTV = view.findViewById(R.id.totalFollowersTV);
        avgRatingTV = view.findViewById(R.id.avgRatingTV);
        totalRatingsTV = view.findViewById(R.id.totalRatingsTV);
        mostLikedPostTV = view.findViewById(R.id.mostLikedPostTV);
        bestRatedBusinessTV = view.findViewById(R.id.bestRatedBusinessTV);
        statsContainer = view.findViewById(R.id.statsContainer);
        progressBar = view.findViewById(R.id.progressBar);
    }

    private void loadStatistics() {
        String currentUserId = userManager.getCurrentUserId();
        if (currentUserId == null) {
            Toast.makeText(getContext(), getString(R.string.user_not_authenticated), Toast.LENGTH_SHORT).show();
            return;
        }
        showLoading(true);
        loadUserBusinesses(currentUserId);
    }

    private void loadUserBusinesses(String userId) {
        SupabaseManager.getInstance().select(
                "businesses",
                "owner_id=eq." + userId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        userBusinesses.clear();
                        for (int i = 0; i < results.length(); i++) {
                            try {
                                JSONObject obj = results.getJSONObject(i);
                                Business business = new Business();
                                business.setId(obj.optString("id"));
                                business.setName(obj.optString("name"));
                                business.setFollowers(obj.optInt("followers", 0));
                                business.setRating(obj.optInt("rating_sum", 0));
                                business.setRatingCount(obj.optInt("rating_count", 0));
                                userBusinesses.add(business);
                            } catch (Exception e) {}
                        }
                        loadUserPosts(userId);
                    }

                    @Override
                    public void onError(String error) {
                        getActivity().runOnUiThread(() -> {
                            showLoading(false);
                            Toast.makeText(getContext(), getString(R.string.failed_to_load_businesses), Toast.LENGTH_SHORT).show();
                        });
                    }
                }
        );
    }

    private void loadUserPosts(String userId) {
        SupabaseManager.getInstance().select(
                "posts",
                "owner_id=eq." + userId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        userPosts.clear();
                        for (int i = 0; i < results.length(); i++) {
                            try {
                                JSONObject obj = results.getJSONObject(i);
                                Post post = new Post();
                                post.setId(obj.optString("id"));
                                post.setCaption(obj.optString("caption"));
                                post.setLikes(obj.optInt("likes_count", 0));
                                userPosts.add(post);
                            } catch (Exception e) {}
                        }
                        getActivity().runOnUiThread(() -> calculateAndDisplayStatistics());
                    }

                    @Override
                    public void onError(String error) {
                        getActivity().runOnUiThread(() -> {
                            showLoading(false);
                            Toast.makeText(getContext(), getString(R.string.failed_to_load_posts_simple), Toast.LENGTH_SHORT).show();
                        });
                    }
                }
        );
    }

    private void calculateAndDisplayStatistics() {
        int totalLikes = 0, totalFollowers = 0, totalRatingSum = 0, totalRatingCount = 0, maxLikes = 0;
        Post mostLikedPost = null;
        Business bestRatedBusiness = null;
        float bestAvgRating = 0;

        for (Post post : userPosts) {
            totalLikes += post.getLikes();
            if (post.getLikes() > maxLikes) {
                maxLikes = post.getLikes();
                mostLikedPost = post;
            }
        }

        for (Business business : userBusinesses) {
            totalFollowers += business.getFollowers();
            totalRatingSum += business.getRating();
            totalRatingCount += business.getRatingCount();
            if (business.getRatingCount() > 0) {
                float avg = (float) business.getRating() / business.getRatingCount();
                if (avg > bestAvgRating) {
                    bestAvgRating = avg;
                    bestRatedBusiness = business;
                }
            }
        }

        float overallAvgRating = totalRatingCount > 0 ? (float) totalRatingSum / totalRatingCount : 0;

        totalBusinessesTV.setText(String.valueOf(userBusinesses.size()));
        totalPostsTV.setText(String.valueOf(userPosts.size()));
        totalLikesTV.setText(String.valueOf(totalLikes));
        totalFollowersTV.setText(String.valueOf(totalFollowers));
        avgRatingTV.setText(String.format("%.1f ★", overallAvgRating));
        totalRatingsTV.setText(String.valueOf(totalRatingCount));

        if (mostLikedPost != null) {
            String caption = mostLikedPost.getCaption();
            if (caption != null && caption.length() > 30) caption = caption.substring(0, 30) + "...";
            mostLikedPostTV.setText(getString(R.string.caption_with_likes, caption, maxLikes));
        } else {
            mostLikedPostTV.setText(getString(R.string.no_posts_yet));
        }

        if (bestRatedBusiness != null) {
            bestRatedBusinessTV.setText(bestRatedBusiness.getName() + " (" + String.format("%.1f ★", bestAvgRating) + ")");
        } else {
            bestRatedBusinessTV.setText(getString(R.string.no_ratings_yet));
        }

        showLoading(false);
    }

    private void showLoading(boolean show) {
        if (show) {
            progressBar.setVisibility(View.VISIBLE);
            statsContainer.setVisibility(View.GONE);
        } else {
            progressBar.setVisibility(View.GONE);
            statsContainer.setVisibility(View.VISIBLE);
        }
    }
}