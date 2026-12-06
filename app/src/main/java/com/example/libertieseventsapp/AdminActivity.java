package com.example.libertieseventsapp;

import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

public class AdminActivity extends AppCompatActivity {

    private DatabaseReference database;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        database = FirebaseDatabase.getInstance(
                "https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app"
        ).getReference();

        Button addEvent = findViewById(R.id.buttonAddEvent);
        Button addService = findViewById(R.id.buttonAddService);
        Button createSurvey = findViewById(R.id.buttonCreateSurvey);
        Button importEvents = findViewById(R.id.buttonImportEvents);

        addEvent.setOnClickListener(v -> showAddEventDialog());
        addService.setOnClickListener(v -> showAddServiceDialog());
        createSurvey.setOnClickListener(v -> showCreateSurveyDialog());

        importEvents.setOnClickListener(v -> {

            new AlertDialog.Builder(this)
                    .setTitle("Import Events")
                    .setMessage("Import the supplied community events into Firebase?")
                    .setPositiveButton("Import", (dialog, which) -> {

                        EventImportHelper.importOriginalJson(
                                this,
                                new EventImportHelper.ImportListener() {

                                    @Override
                                    public void onComplete(int count) {
                                        runOnUiThread(() ->
                                                Toast.makeText(
                                                        AdminActivity.this,
                                                        count + " events imported.",
                                                        Toast.LENGTH_LONG
                                                ).show()
                                        );
                                    }

                                    @Override
                                    public void onError(String message) {
                                        runOnUiThread(() ->
                                                Toast.makeText(
                                                        AdminActivity.this,
                                                        "Import failed: " + message,
                                                        Toast.LENGTH_LONG
                                                ).show()
                                        );
                                    }
                                }
                        );
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        checkAdminPermission();
    }

    private void checkAdminPermission() {

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            finish();
            return;
        }

        database.child("users")
                .child(user.getUid())
                .child("role")
                .addListenerForSingleValueEvent(new ValueEventListener() {

                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {

                        String role = snapshot.getValue(String.class);

                        if (!"admin".equalsIgnoreCase(role)) {
                            Toast.makeText(
                                    AdminActivity.this,
                                    "Administrator access required.",
                                    Toast.LENGTH_LONG
                            ).show();

                            finish();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(
                                AdminActivity.this,
                                "Could not verify administrator access.",
                                Toast.LENGTH_LONG
                        ).show();
                        finish();
                    }
                });
    }

    private EditText createInput(String hint) {

        EditText input = new EditText(this);
        input.setHint(hint);

        return input;
    }

    private void showAddEventDialog() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 10, 40, 10);

        EditText title = createInput("Event title");
        EditText description = createInput("Description");
        EditText category = createInput("Category");
        EditText venue = createInput("Venue name");
        EditText address = createInput("Full address");
        EditText start = createInput("Start date/time (ISO format)");

        EditText latitude = createInput("Latitude (e.g. 53.341)");
        EditText longitude = createInput("Longitude (e.g. -6.277)");

        layout.addView(title);
        layout.addView(description);
        layout.addView(category);
        layout.addView(venue);
        layout.addView(address);
        layout.addView(start);
        layout.addView(latitude);
        layout.addView(longitude);

        new AlertDialog.Builder(this)
                .setTitle("Add Community Event")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {

                    if (title.getText().toString().trim().isEmpty()) {
                        Toast.makeText(
                                this,
                                "Enter an event title.",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    Map<String, Object> event = new HashMap<>();

                    String id = database.child("events").push().getKey();

                    event.put("eventId", id);
                    event.put("title", title.getText().toString().trim());
                    event.put("description", description.getText().toString().trim());
                    event.put("category", category.getText().toString().trim());
                    event.put("venueName", venue.getText().toString().trim());
                    event.put("address", address.getText().toString().trim());
                    event.put("start", start.getText().toString().trim());

                    event.put("area", "Dublin 8");
                    event.put("isFree", true);
                    event.put("createdAt", ServerValue.TIMESTAMP);

                    try {
                        event.put("latitude",
                                Double.parseDouble(latitude.getText().toString()));
                        event.put("longitude",
                                Double.parseDouble(longitude.getText().toString()));
                    } catch (NumberFormatException e) {
                        event.put("latitude", 0.0);
                        event.put("longitude", 0.0);
                    }

                    database.child("events")
                            .child(id)
                            .setValue(event)
                            .addOnSuccessListener(unused ->
                                    Toast.makeText(
                                            this,
                                            "Event added.",
                                            Toast.LENGTH_SHORT
                                    ).show()
                            )
                            .addOnFailureListener(error ->
                                    Toast.makeText(
                                            this,
                                            "Could not add event: " + error.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show()
                            );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showAddServiceDialog() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 10, 40, 10);

        EditText name = createInput("Service name");
        EditText description = createInput("Description");
        EditText address = createInput("Address");

        layout.addView(name);
        layout.addView(description);
        layout.addView(address);

        new AlertDialog.Builder(this)
                .setTitle("Add Community Service")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {

                    if (name.getText().toString().trim().isEmpty()) {
                        Toast.makeText(
                                this,
                                "Enter a service name.",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    String id = database.child("services").push().getKey();

                    Map<String, Object> service = new HashMap<>();

                    service.put("name", name.getText().toString().trim());
                    service.put("description", description.getText().toString().trim());
                    service.put("address", address.getText().toString().trim());
                    service.put("createdAt", ServerValue.TIMESTAMP);

                    database.child("services")
                            .child(id)
                            .setValue(service)
                            .addOnSuccessListener(unused ->
                                    Toast.makeText(
                                            this,
                                            "Service added.",
                                            Toast.LENGTH_SHORT
                                    ).show()
                            )
                            .addOnFailureListener(error ->
                                    Toast.makeText(
                                            this,
                                            "Could not add service.",
                                            Toast.LENGTH_SHORT
                                    ).show()
                            );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showCreateSurveyDialog() {

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 10, 40, 10);

        EditText title = createInput("Survey title");
        EditText question = createInput("Survey question");

        layout.addView(title);
        layout.addView(question);

        new AlertDialog.Builder(this)
                .setTitle("Create Community Survey")
                .setView(layout)
                .setPositiveButton("Create", (dialog, which) -> {

                    if (title.getText().toString().trim().isEmpty()
                            || question.getText().toString().trim().isEmpty()) {

                        Toast.makeText(
                                this,
                                "Enter the survey title and question.",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    String id = database.child("surveys").push().getKey();

                    Map<String, Object> survey = new HashMap<>();

                    survey.put("title", title.getText().toString().trim());
                    survey.put("question", question.getText().toString().trim());
                    survey.put("active", true);
                    survey.put("createdAt", ServerValue.TIMESTAMP);

                    database.child("surveys")
                            .child(id)
                            .setValue(survey)
                            .addOnSuccessListener(unused ->
                                    Toast.makeText(
                                            this,
                                            "Survey created.",
                                            Toast.LENGTH_SHORT
                                    ).show()
                            )
                            .addOnFailureListener(error ->
                                    Toast.makeText(
                                            this,
                                            "Could not create survey.",
                                            Toast.LENGTH_SHORT
                                    ).show()
                            );
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}