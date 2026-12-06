package com.example.libertieseventsapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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

public class MyAccountFragment extends Fragment {

    private TextView textName;
    private TextView textEmail;
    private TextView textRole;

    private Button adminButton;
    private Button logoutButton;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_account,
                container,
                false
        );

        textName = view.findViewById(R.id.textAccountName);
        textEmail = view.findViewById(R.id.textAccountEmail);
        textRole = view.findViewById(R.id.textAccountRole);

        adminButton = view.findViewById(R.id.buttonAdminDashboard);
        logoutButton = view.findViewById(R.id.buttonLogout);

        adminButton.setVisibility(View.GONE);

        logoutButton.setOnClickListener(v -> logout());

        adminButton.setOnClickListener(v -> {
            startActivity(new Intent(
                    requireContext(),
                    AdminActivity.class
            ));
        });

        loadAccount();

        return view;
    }

    private void loadAccount() {

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            return;
        }

        textEmail.setText("Email: " + user.getEmail());

        DatabaseReference userRef = FirebaseDatabase
                .getInstance("https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app")
                .getReference("users")
                .child(user.getUid());

        userRef.addListenerForSingleValueEvent(new ValueEventListener() {

            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!isAdded()) {
                    return;
                }

                String name = snapshot.child("name")
                        .getValue(String.class);

                String role = snapshot.child("role")
                        .getValue(String.class);

                textName.setText("Name: "
                        + (name == null ? "Not provided" : name));

                textRole.setText("Role: "
                        + (role == null ? "user" : role));

                if ("admin".equalsIgnoreCase(role)) {
                    adminButton.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

                if (isAdded()) {
                    Toast.makeText(
                            requireContext(),
                            "Could not load account information.",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            }
        });
    }

    private void logout() {

        FirebaseAuth.getInstance().signOut();

        Intent intent = new Intent(
                requireContext(),
                LoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
    }
}