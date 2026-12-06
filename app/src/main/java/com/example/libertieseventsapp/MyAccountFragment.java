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

    private final ArrayList<String> subscriptions = new ArrayList<>();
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

        ListView subscriptionList =
                view.findViewById(R.id.listMySubscriptions);

        subscriptionAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                subscriptions);

        subscriptionList.setAdapter(subscriptionAdapter);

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
            public void onCancelled(@NonNull DatabaseError error) {}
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
                subscriptions.clear();

                for (DataSnapshot child : snapshot.getChildren()) {
                    String eventId = child.getKey();

                    if (eventId != null) {
                        loadEventName(eventId);
                    }
                }

                if (!snapshot.hasChildren()) {
                    subscriptions.add("You have not subscribed to any events yet.");
                    subscriptionAdapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };

        subscriptionsRef.addValueEventListener(subscriptionsListener);
    }

    private void loadEventName(String eventId) {
        FirebaseDatabase.getInstance(databaseUrl)
                .getReference("events")
                .child(eventId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    String title = snapshot.child("title")
                            .getValue(String.class);

                    if (title == null) {
                        title = eventId;
                    }

                    subscriptions.add("📅 " + title);
                    subscriptionAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(error -> {
                    subscriptions.add("📅 " + eventId);
                    subscriptionAdapter.notifyDataSetChanged();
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