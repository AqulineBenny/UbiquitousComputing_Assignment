package com.example.libertieseventsapp;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class ServicesFragment extends Fragment {

    private ListView listServices;
    private final List<String> serviceNames = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    private DatabaseReference servicesRef;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_services,
                container,
                false
        );

        listServices = view.findViewById(R.id.listServices);
        Button surveysButton = view.findViewById(R.id.buttonOpenSurveys);

        adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                serviceNames
        );

        listServices.setAdapter(adapter);

        servicesRef = FirebaseDatabase
                .getInstance("https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app")
                .getReference("services");

        surveysButton.setOnClickListener(v -> {

            requireActivity()
                    .getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, new SurveyFragment())
                    .addToBackStack(null)
                    .commit();
        });

        loadServices();

        return view;
    }

    private void loadServices() {

        servicesRef.addValueEventListener(new ValueEventListener() {

            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!isAdded()) {
                    return;
                }

                serviceNames.clear();

                for (DataSnapshot child : snapshot.getChildren()) {

                    String name = child.child("name").getValue(String.class);
                    String description = child.child("description").getValue(String.class);
                    String address = child.child("address").getValue(String.class);

                    if (name == null) {
                        name = "Community Service";
                    }

                    serviceNames.add(
                            name + "\n"
                                    + (description == null ? "" : description)
                                    + "\nLocation: "
                                    + (address == null ? "Not specified" : address)
                    );
                }

                if (serviceNames.isEmpty()) {
                    serviceNames.add("No community services available yet.");
                }

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

                if (isAdded()) {
                    Toast.makeText(
                            requireContext(),
                            "Could not load services: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }
        });
    }
}
