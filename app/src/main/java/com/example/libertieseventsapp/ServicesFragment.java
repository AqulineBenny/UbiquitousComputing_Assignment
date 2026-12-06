package com.example.libertieseventsapp;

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

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class ServicesFragment extends Fragment {

    private final String databaseUrl =
            "https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app";

    private final ArrayList<String> serviceNames = new ArrayList<>();
    private final ArrayList<String> serviceDescriptions = new ArrayList<>();

    private ArrayAdapter<String> adapter;
    private DatabaseReference servicesRef;
    private ValueEventListener servicesListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_services, container, false);

        ListView list = view.findViewById(R.id.listServices);

        adapter = new ArrayAdapter<String>(
                requireContext(),
                android.R.layout.simple_list_item_2,
                android.R.id.text1,
                serviceNames) {

            @NonNull
            @Override
            public View getView(int position,
                                @Nullable View convertView,
                                @NonNull ViewGroup parent) {

                View row = super.getView(position, convertView, parent);

                TextView title = row.findViewById(android.R.id.text1);
                TextView description = row.findViewById(android.R.id.text2);

                title.setText(serviceNames.get(position));
                title.setTextColor(0xFF202A25);
                title.setTextSize(17);
                title.setTypeface(null, android.graphics.Typeface.BOLD);

                description.setText(serviceDescriptions.get(position));
                description.setTextColor(0xFF77817C);
                description.setTextSize(14);

                row.setPadding(16, 16, 16, 16);
                row.setBackgroundResource(R.drawable.bg_card);

                return row;
            }
        };

        list.setAdapter(adapter);

        Button surveys = view.findViewById(R.id.buttonOpenSurveys);

        surveys.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openFragment(
                        new SurveyFragment());
            }
        });

        loadServices();

        return view;
    }

    private void loadServices() {
        servicesRef = FirebaseDatabase.getInstance(databaseUrl)
                .getReference("services");

        servicesListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                serviceNames.clear();
                serviceDescriptions.clear();

                for (DataSnapshot child : snapshot.getChildren()) {
                    String name = child.child("name").getValue(String.class);
                    String description =
                            child.child("description").getValue(String.class);
                    String address =
                            child.child("address").getValue(String.class);

                    if (name == null) name = "Community service";
                    if (description == null) description = "";

                    if (address != null && !address.isEmpty()) {
                        description += "\n📍 " + address;
                    }

                    serviceNames.add(name);
                    serviceDescriptions.add(description);
                }

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };

        servicesRef.addValueEventListener(servicesListener);
    }

    @Override
    public void onDestroyView() {
        if (servicesRef != null && servicesListener != null) {
            servicesRef.removeEventListener(servicesListener);
        }

        super.onDestroyView();
    }
}