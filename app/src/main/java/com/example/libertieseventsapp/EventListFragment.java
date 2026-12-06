package com.example.libertieseventsapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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
import java.util.List;

public class EventListFragment extends Fragment {

    private String screenTitle;
    private ListView listEvents;
    private EditText editSearch;
    private EventAdapter adapter;

    private final ArrayList<Event> allEvents = new ArrayList<>();
    private final ArrayList<Event> displayedEvents = new ArrayList<>();

    private DatabaseReference eventsRef;

    public EventListFragment() {
        this("Community Events");
    }

    public EventListFragment(String title) {
        screenTitle = title;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_event_list,
                container,
                false
        );

        TextView title = view.findViewById(R.id.textScreenTitle);
        editSearch = view.findViewById(R.id.editSearch);
        listEvents = view.findViewById(R.id.listEvents);

        title.setText(screenTitle);

        adapter = new EventAdapter(
                requireContext(),
                displayedEvents
        );

        listEvents.setAdapter(adapter);

        eventsRef = FirebaseDatabase
                .getInstance("https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app")
                .getReference("events");

        listEvents.setOnItemClickListener((parent, row, position, id) -> {

            if (position >= displayedEvents.size()) {
                return;
            }

            Event event = displayedEvents.get(position);

            if ("Event Locations".equals(screenTitle)) {
                openMap(event);
            } else {
                openDetails(event);
            }
        });

        editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                filterEvents(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        loadEvents();

        return view;
    }

    private void loadEvents() {

        eventsRef.addValueEventListener(new ValueEventListener() {

            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!isAdded()) {
                    return;
                }

                allEvents.clear();

                for (DataSnapshot child : snapshot.getChildren()) {

                    Event event = child.getValue(Event.class);

                    if (event != null) {
                        allEvents.add(event);
                    }
                }

                filterEvents(editSearch.getText().toString());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (isAdded()) {
                    android.widget.Toast.makeText(
                            requireContext(),
                            "Could not load events: " + error.getMessage(),
                            android.widget.Toast.LENGTH_LONG
                    ).show();
                }
            }
        });
    }

    private void filterEvents(String searchText) {

        displayedEvents.clear();

        String search = searchText.toLowerCase().trim();

        for (Event event : allEvents) {

            String title = safe(event.getTitle());
            String category = safe(event.getCategory());
            String venue = safe(event.getVenueName());
            String address = safe(event.getAddress());

            if (title.contains(search)
                    || category.contains(search)
                    || venue.contains(search)
                    || address.contains(search)) {

                displayedEvents.add(event);
            }
        }

        adapter.notifyDataSetChanged();
    }

    private String safe(String value) {
        return value == null ? "" : value.toLowerCase();
    }

    private void openDetails(Event event) {

        Intent intent = new Intent(
                requireContext(),
                DetailsActivity.class
        );

        intent.putExtra("eventId", event.getEventId());
        intent.putExtra("title", event.getTitle());
        intent.putExtra("description", event.getDescription());
        intent.putExtra("category", event.getCategory());
        intent.putExtra("venueName", event.getVenueName());
        intent.putExtra("address", event.getAddress());
        intent.putExtra("start", event.getStart());
        intent.putExtra("latitude", event.getLatitude());
        intent.putExtra("longitude", event.getLongitude());

        startActivity(intent);
    }

    private void openMap(Event event) {

        Uri location = Uri.parse(
                "geo:" + event.getLatitude()
                        + "," + event.getLongitude()
                        + "?q=" + Uri.encode(
                        event.getVenueName() + ", " + event.getAddress()
                )
        );

        Intent intent = new Intent(Intent.ACTION_VIEW, location);

        startActivity(intent);
    }
}
