package com.example.libertieseventsapp;

import android.content.Context;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

public class EventImportHelper {

    public interface ImportListener {

        void onComplete(int count);

        void onError(String message);
    }

    public static void importOriginalJson(
            Context context,
            ImportListener listener) {

        Context appContext = context.getApplicationContext();

        new Thread(() -> {

            try {

                InputStream input = appContext.getAssets()
                        .open("community_events.json");

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(input)
                );

                StringBuilder jsonText = new StringBuilder();

                String line;

                while ((line = reader.readLine()) != null) {
                    jsonText.append(line);
                }

                reader.close();

                JSONArray eventsArray =
                        new JSONArray(jsonText.toString());

                Map<String, Object> importedEvents = new HashMap<>();

                for (int i = 0; i < eventsArray.length(); i++) {

                    JSONObject original =
                            eventsArray.getJSONObject(i);

                    String eventId =
                            original.getString("event_id");

                    JSONObject partner =
                            original.optJSONObject("partner_organization");

                    JSONObject datetime =
                            original.optJSONObject("datetime");

                    JSONObject location =
                            original.optJSONObject("location");

                    JSONObject coordinates = location == null
                            ? null
                            : location.optJSONObject("coordinates");

                    Map<String, Object> event = new HashMap<>();

                    event.put("eventId", eventId);
                    event.put("title", original.optString("title"));
                    event.put("description", original.optString("description"));
                    event.put("category", original.optString("category"));

                    event.put("partnerName",
                            partner == null ? "" : partner.optString("name"));

                    event.put("partnerEmail",
                            partner == null ? "" : partner.optString("contact_email"));

                    event.put("start",
                            datetime == null ? "" : datetime.optString("start"));

                    event.put("end",
                            datetime == null ? "" : datetime.optString("end"));

                    event.put("recurrence",
                            datetime == null ? "" : datetime.optString("recurrence"));

                    event.put("venueName",
                            location == null ? "" : location.optString("venue_name"));

                    event.put("address",
                            location == null ? "" : location.optString("address"));

                    event.put("eircode",
                            location == null ? "" : location.optString("eircode"));

                    event.put("area",
                            location == null ? "" : location.optString("area"));

                    event.put("latitude",
                            coordinates == null
                                    ? 0.0
                                    : coordinates.optDouble("lat"));

                    event.put("longitude",
                            coordinates == null
                                    ? 0.0
                                    : coordinates.optDouble("lng"));

                    event.put("capacity", original.optInt("capacity"));

                    event.put("isFree", original.optBoolean("is_free"));

                    JSONArray accessibility =
                            original.optJSONArray("accessibility");

                    StringBuilder accessibilityText =
                            new StringBuilder();

                    if (accessibility != null) {

                        for (int j = 0; j < accessibility.length(); j++) {

                            if (j > 0) {
                                accessibilityText.append(", ");
                            }

                            accessibilityText.append(
                                    accessibility.optString(j)
                            );
                        }
                    }

                    event.put(
                            "accessibility",
                            accessibilityText.toString()
                    );

                    importedEvents.put(eventId, event);
                }

                DatabaseReference eventsRef = FirebaseDatabase
                        .getInstance(
                                "https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app"
                        )
                        .getReference("events");

                eventsRef.updateChildren(importedEvents)
                        .addOnSuccessListener(unused -> {

                            if (listener != null) {
                                listener.onComplete(importedEvents.size());
                            }

                        })
                        .addOnFailureListener(error -> {

                            if (listener != null) {
                                listener.onError(error.getMessage());
                            }

                        });

            } catch (Exception e) {

                if (listener != null) {
                    listener.onError(e.getMessage());
                }
            }

        }).start();
    }
}