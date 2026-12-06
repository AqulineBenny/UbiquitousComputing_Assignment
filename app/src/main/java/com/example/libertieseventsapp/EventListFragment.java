package com.example.libertieseventsapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.TextView;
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

public class EventListFragment extends Fragment {

    private String screenTitle;
    private ListView listEvents;
    private EventAdapter adapter;

    private final ArrayList<Event> allEvents = new ArrayList<>();
    private DatabaseReference eventsRef;
    private ValueEventListener eventsListener;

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
        listEvents = view.findViewById(R.id.listEvents);

        title.setText(screenTitle);

        adapter = new EventAdapter(requireContext(), allEvents);
        listEvents.setAdapter(adapter);

        eventsRef = FirebaseDatabase
                .getInstance("https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app")
                .getReference("events");

        listEvents.setOnItemClickListener((parent, row, position, id) -> {

            if (position >= allEvents.size()) {
                return;
            }

            Event event = allEvents.get(position);

            if ("Event Locations".equals(screenTitle)) {
                openMap(event);
            } else {
                openDetails(event);
            }
        });

        loadEvents();

        return view;
    }

    private void loadEvents() {

        eventsListener = new ValueEventListener() {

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

                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

                if (isAdded()) {
                    Toast.makeText(
                            requireContext(),
                            "Could not load events: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }
        };

        eventsRef.addValueEventListener(eventsListener);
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

    @Override
    public void onDestroyView() {

        if (eventsRef != null && eventsListener != null) {
            eventsRef.removeEventListener(eventsListener);
        }

        listEvents = null;
        adapter = null;

        super.onDestroyView();
    }
}