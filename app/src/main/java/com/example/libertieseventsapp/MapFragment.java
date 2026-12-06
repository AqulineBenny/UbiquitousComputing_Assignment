package com.example.libertieseventsapp;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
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

import org.maplibre.android.MapLibre;
import org.maplibre.android.annotations.Marker;
import org.maplibre.android.annotations.MarkerOptions;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.camera.CameraUpdateFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MapFragment extends Fragment {

    private static final int LOCATION_PERMISSION_REQUEST = 101;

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
    private Spinner radiusSpinner;

    private TextView previewTitle;
    private TextView previewLocation;

    private Button detailsButton;
    private Button nearMeButton;

    private Event selectedEvent;

    private LocationManager locationManager;
    private Location currentLocation;
    private LocationListener locationListener;

    private boolean nearMeEnabled = false;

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

    private final String[] distances = {
            "All distances",
            "Within 1 km",
            "Within 5 km",
            "Within 10 km"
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
        radiusSpinner = view.findViewById(R.id.spinnerMapRadius);

        previewTitle = view.findViewById(R.id.textMapEventTitle);
        previewLocation = view.findViewById(R.id.textMapEventLocation);

        detailsButton = view.findViewById(R.id.buttonMapEventDetails);
        nearMeButton = view.findViewById(R.id.buttonMapNearMe);

        locationManager = (LocationManager)
                requireContext().getSystemService(Context.LOCATION_SERVICE);

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                categories
        );

        categoryAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        categorySpinner.setAdapter(categoryAdapter);

        ArrayAdapter<String> radiusAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                distances
        );

        radiusAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        radiusSpinner.setAdapter(radiusAdapter);

        categorySpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View row,
                            int position,
                            long id) {

                        updateMarkers();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }
        );

        radiusSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View row,
                            int position,
                            long id) {

                        updateMarkers();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }
        );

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

        nearMeButton.setOnClickListener(v -> toggleNearMe());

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

                        // Use the Firebase key if eventId was not saved.
                        if (event.getEventId() == null) {
                            event.setEventId(child.getKey());
                        }

                        events.add(event);
                    }
                }

                selectedEvent = null;
                updateMarkers();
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

    // Turn the near-me filter on or off.
    private void toggleNearMe() {

        if (nearMeEnabled) {

            nearMeEnabled = false;
            nearMeButton.setText("Near me");

            updateMarkers();

            Toast.makeText(
                    requireContext(),
                    "Showing events at all distances.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        nearMeEnabled = true;
        nearMeButton.setText("Show all");

        requestCurrentLocation();
    }

    // Request location permission if it has not already been granted.
    private void requestCurrentLocation() {

        if (getContext() == null) {
            return;
        }

        boolean finePermission =
                requireContext().checkSelfPermission(
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarsePermission =
                requireContext().checkSelfPermission(
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (!finePermission && !coarsePermission) {

            requestPermissions(
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_REQUEST
            );

            return;
        }

        getDeviceLocation();
    }

    // Get the device's last known location and request location updates.
    private void getDeviceLocation() {

        if (locationManager == null || getContext() == null) {
            return;
        }

        boolean finePermission =
                requireContext().checkSelfPermission(
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarsePermission =
                requireContext().checkSelfPermission(
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (!finePermission && !coarsePermission) {
            return;
        }

        try {

            List<String> providers = locationManager.getProviders(true);

            Location bestLocation = null;

            for (String provider : providers) {

                Location lastKnown =
                        locationManager.getLastKnownLocation(provider);

                if (lastKnown != null) {

                    if (bestLocation == null
                            || lastKnown.getTime() > bestLocation.getTime()) {

                        bestLocation = lastKnown;
                    }
                }
            }

            if (bestLocation != null) {
                updateCurrentLocation(bestLocation);
            } else {
                previewTitle.setText("Finding your location...");
                previewLocation.setText(
                        "Please wait while your device finds your location."
                );
            }

            startLocationUpdates(providers);

        } catch (SecurityException e) {

            Toast.makeText(
                    requireContext(),
                    "Location permission is required for near-me filtering.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void startLocationUpdates(List<String> providers) {

        if (locationManager == null || getContext() == null) {
            return;
        }

        boolean finePermission =
                requireContext().checkSelfPermission(
                        Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        boolean coarsePermission =
                requireContext().checkSelfPermission(
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED;

        if (!finePermission && !coarsePermission) {
            return;
        }

        locationListener = new LocationListener() {

            @Override
            public void onLocationChanged(@NonNull Location location) {
                updateCurrentLocation(location);
            }

            @Override
            public void onProviderEnabled(@NonNull String provider) {
            }

            @Override
            public void onProviderDisabled(@NonNull String provider) {
            }
        };

        try {

            for (String provider : providers) {

                locationManager.requestLocationUpdates(
                        provider,
                        10000,
                        10,
                        locationListener
                );
            }

        } catch (SecurityException e) {

            Toast.makeText(
                    requireContext(),
                    "Unable to access device location.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void updateCurrentLocation(Location location) {

        currentLocation = location;

        if (map != null) {

            map.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(
                            new LatLng(
                                    location.getLatitude(),
                                    location.getLongitude()
                            ),
                            12.0
                    )
            );
        }

        updateMarkers();
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == LOCATION_PERMISSION_REQUEST) {

            boolean granted = false;

            for (int result : grantResults) {

                if (result == PackageManager.PERMISSION_GRANTED) {
                    granted = true;
                    break;
                }
            }

            if (granted) {
                getDeviceLocation();
            } else {

                nearMeEnabled = false;
                nearMeButton.setText("Near me");

                Toast.makeText(
                        requireContext(),
                        "Location permission was denied. Near-me filtering is unavailable.",
                        Toast.LENGTH_LONG
                ).show();

                updateMarkers();
            }
        }
    }

    private double getSelectedRadiusKm() {

        int position = radiusSpinner.getSelectedItemPosition();

        if (position == 1) {
            return 1.0;
        }

        if (position == 2) {
            return 5.0;
        }

        if (position == 3) {
            return 10.0;
        }

        return 0;
    }

    private void updateMarkers() {

        if (map == null
                || search == null
                || categorySpinner == null
                || radiusSpinner == null) {
            return;
        }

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

        String[] searchWords = query.isEmpty()
                ? new String[0]
                : query.split("\\s+");

        double radiusKm = getSelectedRadiusKm();

        for (Event event : events) {

            String title = safe(event.getTitle());
            String eventCategory = safe(event.getCategory());
            String venue = safe(event.getVenueName());
            String address = safe(event.getAddress());
            String area = safe(event.getArea());

            boolean categoryMatch =
                    category.equals("All categories")
                            || category.equalsIgnoreCase(eventCategory);

            String searchable =
                    title + " "
                            + eventCategory + " "
                            + venue + " "
                            + address + " "
                            + area;

            boolean searchMatch = true;

            for (String word : searchWords) {

                if (!searchable.contains(word)) {
                    searchMatch = false;
                    break;
                }
            }

            boolean hasCoordinates =
                    event.getLatitude() != 0
                            && event.getLongitude() != 0;

            boolean distanceMatch = true;

            if (nearMeEnabled
                    && currentLocation != null
                    && radiusKm > 0) {

                float[] distanceResult = new float[1];

                Location.distanceBetween(
                        currentLocation.getLatitude(),
                        currentLocation.getLongitude(),
                        event.getLatitude(),
                        event.getLongitude(),
                        distanceResult
                );

                double distanceKm = distanceResult[0] / 1000.0;

                distanceMatch = distanceKm <= radiusKm;
            }

            if (categoryMatch
                    && searchMatch
                    && hasCoordinates
                    && distanceMatch) {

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

        // Add a separate marker for the device's location.
        if (currentLocation != null) {

            map.addMarker(
                    new MarkerOptions()
                            .position(new LatLng(
                                    currentLocation.getLatitude(),
                                    currentLocation.getLongitude()
                            ))
                            .title("Your location")
            );
        }

        if (!visibleEvents.isEmpty()) {

            if (selectedEvent == null
                    || !visibleEvents.contains(selectedEvent)) {

                showEventPreview(visibleEvents.get(0));
            }

        } else {

            previewTitle.setText("No matching events");

            if (nearMeEnabled && currentLocation == null) {

                previewLocation.setText(
                        "Waiting for your location. Check that location is enabled on your device."
                );

            } else if (nearMeEnabled && radiusKm > 0) {

                previewLocation.setText(
                        "No events found within "
                                + radiusKm
                                + " km. Try a larger distance."
                );

            } else {

                previewLocation.setText(
                        "Try another search word or category."
                );
            }

            selectedEvent = null;
        }
    }

    private String safe(String value) {

        return value == null
                ? ""
                : value.toLowerCase(Locale.ROOT);
    }

    private void showEventPreview(Event event) {

        selectedEvent = event;

        previewTitle.setText(
                event.getTitle() == null ? "Event" : event.getTitle()
        );

        previewLocation.setText(
                (event.getVenueName() == null ? "" : event.getVenueName())
                        + "\n"
                        + (event.getAddress() == null ? "" : event.getAddress())
        );
    }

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
        intent.putExtra("area", selectedEvent.getArea());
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

        if (locationManager != null && locationListener != null) {
            locationManager.removeUpdates(locationListener);
            locationListener = null;
        }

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
        radiusSpinner = null;

        previewTitle = null;
        previewLocation = null;

        detailsButton = null;
        nearMeButton = null;

        super.onDestroyView();
    }
}