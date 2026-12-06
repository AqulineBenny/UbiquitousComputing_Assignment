
package com.example.libertieseventsapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.maplibre.android.MapLibre;
import org.maplibre.android.annotations.Marker;
import org.maplibre.android.annotations.MarkerOptions;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.camera.CameraUpdateFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MapFragment extends Fragment {

    private final String databaseUrl =
            "https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app";

    private MapView mapView;
    private MapLibreMap map;

    private DatabaseReference eventsRef;
    private ValueEventListener eventsListener;

    private final Map<Marker, Event> markerEvents = new HashMap<>();

    private final ArrayList<Event> events = new ArrayList<>();
    private final ArrayList<Event> visibleEvents = new ArrayList<>();

    private EditText search;
    private Spinner categorySpinner;

    private TextView previewTitle;
    private TextView previewLocation;
    private Button detailsButton;

    private Event selectedEvent;

    private final String[] categories = {
            "All categories",
            "Education & Skills",
            "Environment & Volunteering",
            "Health & Wellbeing",
            "Sustainability & Makers",
            "Arts & Culture",
            "Family & Youth",
            "Advice & Support",
            "Social & Integration"
    };

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        MapLibre.getInstance(requireContext());

        View view = inflater.inflate(
                R.layout.fragment_map,
                container,
                false
        );

        mapView = view.findViewById(R.id.mapView);
        search = view.findViewById(R.id.editMapSearch);
        categorySpinner = view.findViewById(R.id.spinnerMapCategory);

        previewTitle = view.findViewById(R.id.textMapEventTitle);
        previewLocation = view.findViewById(R.id.textMapEventLocation);
        detailsButton = view.findViewById(R.id.buttonMapEventDetails);

        // Set up category dropdown.
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                categories
        );

        spinnerAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        categorySpinner.setAdapter(spinnerAdapter);

        categorySpinner.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View row,
                            int position,
                            long id) {

                        updateMarkers();
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent) {
                    }
                }
        );

        // Search updates the map as the user types.
        search.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count) {

                updateMarkers();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        detailsButton.setOnClickListener(v -> openSelectedEvent());

        mapView.onCreate(savedInstanceState);

        mapView.getMapAsync(mapLibreMap -> {

            map = mapLibreMap;

            map.setStyle(
                    "https://tiles.openfreemap.org/styles/liberty",
                    style -> {

                        map.animateCamera(
                                CameraUpdateFactory.newLatLngZoom(
                                        new LatLng(53.3390, -6.2760),
                                        11.0
                                )
                        );

                        updateMarkers();
                    }
            );

            // Handle event marker clicks.
            map.setOnMarkerClickListener(marker -> {

                Event event = markerEvents.get(marker);

                if (event != null) {
                    showEventPreview(event);
                    return true;
                }

                return false;
            });
        });

        loadEvents();

        return view;
    }

    // Load events from Firebase.
    private void loadEvents() {

        eventsRef = FirebaseDatabase
                .getInstance(databaseUrl)
                .getReference("events");

        eventsListener = new ValueEventListener() {

            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!isAdded()) {
                    return;
                }

                events.clear();

                for (DataSnapshot child : snapshot.getChildren()) {

                    Event event = child.getValue(Event.class);

                    if (event != null) {
                        events.add(event);
                    }
                }

                selectedEvent = null;
                updateMarkers();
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
        };

        eventsRef.addValueEventListener(eventsListener);
    }

    // Filter events using partial words.
    private void updateMarkers() {

        if (map == null
                || search == null
                || categorySpinner == null) {
            return;
        }

        // Remove previous markers.
        map.clear();
        markerEvents.clear();
        visibleEvents.clear();

        String query = search.getText()
                .toString()
                .toLowerCase(Locale.ROOT)
                .trim();

        String category = categorySpinner.getSelectedItem() == null
                ? "All categories"
                : categorySpinner.getSelectedItem().toString();

        // Split search into individual words.
        String[] searchWords = query.isEmpty()
                ? new String[0]
                : query.split("\\s+");

        for (Event event : events) {

            String title = safe(event.getTitle());
            String eventCategory = safe(event.getCategory());
            String venue = safe(event.getVenueName());
            String address = safe(event.getAddress());
            String area = safe(event.getArea());

            // Check selected category.
            boolean categoryMatch =
                    category.equals("All categories")
                            || category.equalsIgnoreCase(eventCategory);

            // Combine searchable event information.
            String searchable =
                    title + " "
                            + eventCategory + " "
                            + venue + " "
                            + address + " "
                            + area;

            // Every typed word must appear somewhere in the event information.
            boolean searchMatch = true;

            for (String word : searchWords) {

                if (!searchable.contains(word)) {
                    searchMatch = false;
                    break;
                }
            }

            // Only display events with valid coordinates.
            boolean hasCoordinates =
                    event.getLatitude() != 0
                            && event.getLongitude() != 0;

            if (categoryMatch && searchMatch && hasCoordinates) {

                visibleEvents.add(event);

                Marker marker = map.addMarker(
                        new MarkerOptions()
                                .position(new LatLng(
                                        event.getLatitude(),
                                        event.getLongitude()
                                ))
                                .title(event.getTitle())
                                .snippet(event.getVenueName())
                );

                markerEvents.put(marker, event);
            }
        }

        // Update the event preview.
        if (!visibleEvents.isEmpty()) {

            if (selectedEvent == null
                    || !visibleEvents.contains(selectedEvent)) {

                showEventPreview(visibleEvents.get(0));
            }

        } else {

            previewTitle.setText("No matching events");

            previewLocation.setText(
                    "Try another search word or category."
            );

            selectedEvent = null;
        }
    }

    // Prevent null values from causing search errors.
    private String safe(String value) {

        return value == null
                ? ""
                : value.toLowerCase(Locale.ROOT);
    }

    // Show selected event information.
    private void showEventPreview(Event event) {

        selectedEvent = event;

        previewTitle.setText(event.getTitle());

        previewLocation.setText(
                event.getVenueName()
                        + "\n"
                        + event.getAddress()
        );
    }

    // Open selected event details.
    private void openSelectedEvent() {

        if (selectedEvent == null) {
            return;
        }

        Intent intent = new Intent(
                requireContext(),
                DetailsActivity.class
        );

        intent.putExtra("eventId", selectedEvent.getEventId());
        intent.putExtra("title", selectedEvent.getTitle());
        intent.putExtra("description", selectedEvent.getDescription());
        intent.putExtra("category", selectedEvent.getCategory());
        intent.putExtra("venueName", selectedEvent.getVenueName());
        intent.putExtra("address", selectedEvent.getAddress());
        intent.putExtra("start", selectedEvent.getStart());
        intent.putExtra("latitude", selectedEvent.getLatitude());
        intent.putExtra("longitude", selectedEvent.getLongitude());

        startActivity(intent);
    }

    @Override
    public void onStart() {
        super.onStart();

        if (mapView != null) {
            mapView.onStart();
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    public void onPause() {

        if (mapView != null) {
            mapView.onPause();
        }

        super.onPause();
    }

    @Override
    public void onStop() {

        if (mapView != null) {
            mapView.onStop();
        }

        super.onStop();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();

        if (mapView != null) {
            mapView.onLowMemory();
        }
    }

    @Override
    public void onDestroyView() {

        if (eventsRef != null && eventsListener != null) {
            eventsRef.removeEventListener(eventsListener);
        }

        if (mapView != null) {
            mapView.onDestroy();
            mapView = null;
        }

        map = null;
        markerEvents.clear();
        visibleEvents.clear();

        search = null;
        categorySpinner = null;
        previewTitle = null;
        previewLocation = null;
        detailsButton = null;

        super.onDestroyView();
    }
}