package com.example.libertieseventsapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class MyAccountFragment extends Fragment {

    private final String databaseUrl =
            "https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app";

    private TextView nameText;
    private TextView emailText;
    private TextView roleText;
    private Button adminButton;

    private ListView subscriptionList;

    private final ArrayList<String> subscriptions = new ArrayList<>();
    private final ArrayList<String> subscriptionEventIds = new ArrayList<>();

    private ArrayAdapter<String> subscriptionAdapter;

    private DatabaseReference userRef;
    private DatabaseReference subscriptionsRef;

    private ValueEventListener userListener;
    private ValueEventListener subscriptionsListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_account, container, false);

        nameText = view.findViewById(R.id.textAccountName);
        emailText = view.findViewById(R.id.textAccountEmail);
        roleText = view.findViewById(R.id.textAccountRole);
        adminButton = view.findViewById(R.id.buttonAdminDashboard);

        subscriptionList = view.findViewById(R.id.listMySubscriptions);

        subscriptionAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                subscriptions
        );

        subscriptionList.setAdapter(subscriptionAdapter);

        subscriptionList.setOnItemClickListener((parent, itemView, position, id) -> {

            if (position < 0 || position >= subscriptionEventIds.size()) {
                return;
            }

            String eventId = subscriptionEventIds.get(position);

            openSubscribedEvent(eventId);
        });

        FirebaseUser currentUser =
                FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser != null) {
            emailText.setText(currentUser.getEmail());

            loadProfile(currentUser.getUid());
            loadSubscriptions(currentUser.getUid());
        }

        adminButton.setOnClickListener(v ->
                startActivity(new Intent(
                        requireContext(), AdminActivity.class)));

        Button logout = view.findViewById(R.id.buttonLogout);

        logout.setOnClickListener(v -> {

            FirebaseAuth.getInstance().signOut();

            Intent intent = new Intent(
                    requireContext(), LoginActivity.class);

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK);

            startActivity(intent);
        });

        return view;
    }

    private void loadProfile(String uid) {

        userRef = FirebaseDatabase.getInstance(databaseUrl)
                .getReference("users")
                .child(uid);

        userListener = new ValueEventListener() {

            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!isAdded()) {
                    return;
                }

                String name = snapshot.child("name")
                        .getValue(String.class);

                String email = snapshot.child("email")
                        .getValue(String.class);

                String role = snapshot.child("role")
                        .getValue(String.class);

                nameText.setText(
                        name == null ? "Community member" : name);

                if (email != null) {
                    emailText.setText(email);
                }

                roleText.setText(
                        role == null ? "User" : role);

                if ("admin".equalsIgnoreCase(role)) {
                    adminButton.setVisibility(View.VISIBLE);
                } else {
                    adminButton.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };

        userRef.addValueEventListener(userListener);
    }

    private void loadSubscriptions(String uid) {

        subscriptionsRef = FirebaseDatabase.getInstance(databaseUrl)
                .getReference("subscriptions")
                .child(uid);

        subscriptionsListener = new ValueEventListener() {

            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!isAdded()) {
                    return;
                }

                subscriptions.clear();
                subscriptionEventIds.clear();

                if (!snapshot.hasChildren()) {
                    subscriptions.add(
                            "You have not subscribed to any events yet.");

                    subscriptionAdapter.notifyDataSetChanged();
                    return;
                }

                for (DataSnapshot child : snapshot.getChildren()) {

                    String eventId = child.getKey();

                    if (eventId != null) {
                        loadEventName(eventId);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (isAdded()) {
                    Toast.makeText(
                            requireContext(),
                            "Could not load your subscriptions.",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            }
        };

        subscriptionsRef.addValueEventListener(subscriptionsListener);
    }

    private void loadEventName(String eventId) {

        FirebaseDatabase.getInstance(databaseUrl)
                .getReference("events")
                .child(eventId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (!isAdded()) {
                        return;
                    }

                    String title = snapshot.child("title")
                            .getValue(String.class);

                    if (title == null || title.trim().isEmpty()) {
                        title = "Event details unavailable";
                    }

                    subscriptions.add("📅 " + title);
                    subscriptionEventIds.add(eventId);

                    subscriptionAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(error -> {

                    if (!isAdded()) {
                        return;
                    }

                    subscriptions.add("📅 Event details unavailable");
                    subscriptionEventIds.add(eventId);

                    subscriptionAdapter.notifyDataSetChanged();
                });
    }

    private void openSubscribedEvent(String eventId) {

        FirebaseDatabase.getInstance(databaseUrl)
                .getReference("events")
                .child(eventId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (!isAdded()) {
                        return;
                    }

                    if (!snapshot.exists()) {
                        Toast.makeText(
                                requireContext(),
                                "This event is no longer available.",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    String title = snapshot.child("title")
                            .getValue(String.class);

                    String description = snapshot.child("description")
                            .getValue(String.class);

                    String category = snapshot.child("category")
                            .getValue(String.class);

                    String venueName = snapshot.child("venueName")
                            .getValue(String.class);

                    String address = snapshot.child("address")
                            .getValue(String.class);

                    String start = snapshot.child("start")
                            .getValue(String.class);

                    String area = snapshot.child("area")
                            .getValue(String.class);

                    Double latitude = snapshot.child("latitude")
                            .getValue(Double.class);

                    Double longitude = snapshot.child("longitude")
                            .getValue(Double.class);

                    Boolean isFree = snapshot.child("isFree")
                            .getValue(Boolean.class);

                    Intent intent = new Intent(
                            requireContext(),
                            DetailsActivity.class
                    );

                    intent.putExtra("eventId", eventId);
                    intent.putExtra("title", title);
                    intent.putExtra("description", description);
                    intent.putExtra("category", category);
                    intent.putExtra("venueName", venueName);
                    intent.putExtra("address", address);
                    intent.putExtra("start", start);
                    intent.putExtra("area", area);
                    intent.putExtra("latitude",
                            latitude == null ? 0.0 : latitude);
                    intent.putExtra("longitude",
                            longitude == null ? 0.0 : longitude);
                    intent.putExtra("isFree",
                            isFree == null || isFree);

                    startActivity(intent);
                })
                .addOnFailureListener(error -> {

                    if (isAdded()) {
                        Toast.makeText(
                                requireContext(),
                                "Could not open event details.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    @Override
    public void onDestroyView() {

        if (userRef != null && userListener != null) {
            userRef.removeEventListener(userListener);
        }

        if (subscriptionsRef != null && subscriptionsListener != null) {
            subscriptionsRef.removeEventListener(subscriptionsListener);
        }

        super.onDestroyView();
    }
}