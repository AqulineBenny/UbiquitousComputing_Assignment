package com.example.libertieseventsapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class DetailsActivity extends AppCompatActivity {

    private final String databaseUrl =
            "https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app";

    private static final int NOTIFICATION_PERMISSION_REQUEST = 102;

    private String eventId;
    private String title;
    private String description;
    private String category;
    private String venueName;
    private String address;
    private String start;

    private double latitude;
    private double longitude;

    private Button subscribeButton;

    private DatabaseReference subscriptionRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_details);

        TextView titleView = findViewById(R.id.textDetailTitle);
        TextView categoryView = findViewById(R.id.textDetailCategory);
        TextView descriptionView = findViewById(R.id.textDetailDescription);
        TextView dateView = findViewById(R.id.textDetailDate);
        TextView locationView = findViewById(R.id.textDetailLocation);

        subscribeButton = findViewById(R.id.buttonSubscribe);
        Button mapButton = findViewById(R.id.buttonOpenMap);

        Intent intent = getIntent();

        eventId = intent.getStringExtra("eventId");
        title = intent.getStringExtra("title");
        description = intent.getStringExtra("description");
        category = intent.getStringExtra("category");
        venueName = intent.getStringExtra("venueName");
        address = intent.getStringExtra("address");
        start = intent.getStringExtra("start");

        latitude = intent.getDoubleExtra("latitude", 0);
        longitude = intent.getDoubleExtra("longitude", 0);

        titleView.setText(title == null ? "Event" : title);

        categoryView.setText(
                "Category: " + (category == null ? "" : category)
        );

        descriptionView.setText(
                description == null ? "" : description
        );

        dateView.setText(
                "Date and time: " + (start == null ? "" : start)
        );

        locationView.setText(
                "Location: "
                        + (venueName == null ? "" : venueName)
                        + "\n"
                        + (address == null ? "" : address)
        );

        requestNotificationPermission();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user != null && eventId != null) {

            subscriptionRef = FirebaseDatabase
                    .getInstance(databaseUrl)
                    .getReference("subscriptions")
                    .child(user.getUid())
                    .child(eventId);

            checkSubscription();
        }

        subscribeButton.setOnClickListener(v -> toggleSubscription());

        mapButton.setOnClickListener(v -> openMap());
    }

    private void requestNotificationPermission() {

        if (Build.VERSION.SDK_INT >= 33) {

            if (checkSelfPermission(
                    Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED) {

                requestPermissions(
                        new String[]{
                                Manifest.permission.POST_NOTIFICATIONS
                        },
                        NOTIFICATION_PERMISSION_REQUEST
                );
            }
        }
    }

    private void checkSubscription() {

        subscriptionRef.addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                        if (snapshot.exists()) {
                            subscribeButton.setText("Unsubscribe from Event");
                        } else {
                            subscribeButton.setText("Subscribe to Event");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {

                        Toast.makeText(
                                DetailsActivity.this,
                                "Could not check subscription.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );
    }

    private void toggleSubscription() {

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null || eventId == null || subscriptionRef == null) {

            Toast.makeText(
                    this,
                    "Please log in to subscribe.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        subscriptionRef.get().addOnSuccessListener(snapshot -> {

            if (snapshot.exists()) {

                subscriptionRef.removeValue()
                        .addOnSuccessListener(unused -> {

                            EventReminderScheduler.cancelReminder(
                                    this,
                                    eventId
                            );

                            subscribeButton.setText("Subscribe to Event");

                            Toast.makeText(
                                    this,
                                    "You have unsubscribed and the reminder was cancelled.",
                                    Toast.LENGTH_LONG
                            ).show();
                        });

            } else {

                Map<String, Object> subscription = new HashMap<>();

                subscription.put("eventId", eventId);
                subscription.put("eventTitle", title);
                subscription.put(
                        "subscribedAt",
                        com.google.firebase.database.ServerValue.TIMESTAMP
                );

                subscriptionRef.setValue(subscription)
                        .addOnSuccessListener(unused -> {

                            boolean reminderScheduled =
                                    EventReminderScheduler.scheduleReminder(
                                            this,
                                            eventId,
                                            title,
                                            start
                                    );

                            subscribeButton.setText("Unsubscribe from Event");

                            if (reminderScheduled) {

                                Toast.makeText(
                                        this,
                                        "You are subscribed. Your event reminder has been scheduled.",
                                        Toast.LENGTH_LONG
                                ).show();

                            } else {

                                Toast.makeText(
                                        this,
                                        "You are subscribed, but a reminder could not be scheduled. Check the event date and time.",
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                        });
            }

        }).addOnFailureListener(error -> {

            Toast.makeText(
                    this,
                    "Subscription failed: " + error.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        });
    }

    private void openMap() {

        Uri location = Uri.parse(
                "geo:" + latitude + "," + longitude
                        + "?q=" + Uri.encode(
                        (venueName == null ? "" : venueName)
                                + ", "
                                + (address == null ? "" : address)
                )
        );

        Intent mapIntent = new Intent(Intent.ACTION_VIEW, location);

        startActivity(mapIntent);
    }
}