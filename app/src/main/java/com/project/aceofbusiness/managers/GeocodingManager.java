package com.project.aceofbusiness.managers;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class GeocodingManager {

    public interface GeocodingCallback {
        void onSuccess(double latitude, double longitude);
        void onError(String error);
    }

    public static void geocodeAddress(String address, GeocodingCallback callback) {
        new Thread(() -> {
            try {
                String encodedAddress = java.net.URLEncoder.encode(address, "UTF-8");
                String urlStr = "https://nominatim.openstreetmap.org/search?q=" + encodedAddress +
                        "&format=json&limit=1";

                URL url = new URL(urlStr);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.setRequestProperty("User-Agent", "AceOfBusiness/1.0");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
                reader.close();

                JSONArray results = new JSONArray(response.toString());
                if (results.length() == 0) {
                    callback.onError("Address not found");
                    return;
                }

                JSONObject result = results.getJSONObject(0);
                double lat = Double.parseDouble(result.getString("lat"));
                double lon = Double.parseDouble(result.getString("lon"));
                callback.onSuccess(lat, lon);

            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }

    public static double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}