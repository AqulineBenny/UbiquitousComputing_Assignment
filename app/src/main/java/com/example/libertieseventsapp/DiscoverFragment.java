package com.example.libertieseventsapp;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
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

import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.OnMapReadyCallback;
import org.maplibre.android.maps.Style;
import org.maplibre.android.annotations.MarkerOptions;

import java.util.ArrayList;
import java.util.Locale;

public class DiscoverFragment extends Fragment {

    private final String databaseUrl =
            "https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app";

    private final ArrayList<Event> allEvents = new ArrayList<>();
    private final ArrayList<Event> displayedEvents = new ArrayList<>();

    private EventAdapter adapter;
    private ListView listEvents;
    private EditText editSearch;
    private LinearLayout categoryContainer;
    private MapView mapView;
    private MapLibreMap homeMap;
    private String selectedCategory = "All";

    private ValueEventListener eventsListener;
    private DatabaseReference eventsRef;

    private final String[] categories = {
            "All",
            "Education & Skills",
            "Health & Wellbeing",
            "Family & Youth",
            "Environment & Volunteering",
            "Arts & Culture",
            "Social & Integration",
            "Advice & Support",
            "Sustainability & Makers"
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        MapLibre.getInstance(requireContext());

        View view = inflater.inflate(
                R.layout.fragment_event_list, container, false);

        listEvents = view.findViewById(R.id.listEvents);
        editSearch = view.findViewById(R.id.editSearch);
        categoryContainer = view.findViewById(R.id.categoryContainer);
        mapView = view.findViewById(R.id.homeMapView);

        adapter = new EventAdapter(
                requireContext(), displayedEvents);

        listEvents.setAdapter(adapter);

        listEvents.setOnItemClickListener((parent, row, position, id) -> {
            Event event = displayedEvents.get(position);

            Intent intent = new Intent(
                    requireContext(), DetailsActivity.class);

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
        });

        createCategoryButtons();

        editSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                filterEvents();
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        Button expandMap = view.findViewById(R.id.buttonExpandMap);
        expandMap.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openFragment(
                        new MapFragment());
            }
        });

        mapView.onCreate(savedInstanceState);
        mapView.getMapAsync(map -> {
            homeMap = map;
            map.setStyle(
                    "https://tiles.openfreemap.org/styles/liberty",
                    style -> {
                        homeMap.setCameraPosition(
                                new CameraPosition.Builder()
                                        .target(new LatLng(
                                                53.3390, -6.2760))
                                        .zoom(10.5)
                                        .build());
                        addHomeMarkers();
                    });
        });

        loadEvents();

        return view;
    }

    private void createCategoryButtons() {
        categoryContainer.removeAllViews();

        for (String category : categories) {
            Button button = new Button(requireContext());
            button.setText(category);
            button.setAllCaps(false);
            button.setTextSize(12);

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT);

            params.setMargins(0, 0, 8, 0);
            button.setLayoutParams(params);

            updateCategoryButton(button, category);

            button.setOnClickListener(v -> {
                selectedCategory = category;

                for (int i = 0; i < categoryContainer.getChildCount(); i++) {
                    Button other = (Button) categoryContainer.getChildAt(i);
                    updateCategoryButton(
                            other, other.getText().toString());
                }

                filterEvents();
            });

            categoryContainer.addView(button);
        }
    }

    private void updateCategoryButton(Button button, String category) {
        if (category.equals(selectedCategory)) {
            button.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.rgb(71, 123, 104)));
            button.setTextColor(Color.WHITE);
        } else {
            button.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.WHITE));
            button.setTextColor(Color.rgb(55, 75, 65));
        }
    }

    private void loadEvents() {
        eventsRef = FirebaseDatabase.getInstance(databaseUrl)
                .getReference("events");

        eventsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allEvents.clear();

                for (DataSnapshot child : snapshot.getChildren()) {
                    Event event = child.getValue(Event.class);

                    if (event != null) {
                        allEvents.add(event);
                    }
                }

                filterEvents();
                addHomeMarkers();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };

        eventsRef.addValueEventListener(eventsListener);
    }

    private void filterEvents() {
        displayedEvents.clear();

        String search = editSearch.getText()
                .toString().toLowerCase(Locale.ROOT).trim();

        for (Event event : allEvents) {
            boolean matchesCategory =
                    selectedCategory.equals("All")
                            || selectedCategory.equals(event.getCategory());

            String searchable =
                    (event.getTitle() + " "
                            + event.getCategory() + " "
                            + event.getVenueName() + " "
                            + event.getAddress() + " "
                            + event.getArea()).toLowerCase(Locale.ROOT);

            if (matchesCategory && searchable.contains(search)) {
                displayedEvents.add(event);
            }
        }

        adapter.notifyDataSetChanged();
        setListViewHeightBasedOnChildren();
    }

    private void setListViewHeightBasedOnChildren() {
        if (adapter == null) return;

        int totalHeight = 0;

        for (int i = 0; i < adapter.getCount(); i++) {
            View item = adapter.getView(i, null, listEvents);
            item.measure(
                    View.MeasureSpec.makeMeasureSpec(
                            listEvents.getWidth(),
                            View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.UNSPECIFIED);
            totalHeight += item.getMeasuredHeight();
        }

        ViewGroup.LayoutParams params = listEvents.getLayoutParams();
        params.height = totalHeight
                + listEvents.getDividerHeight()
                * Math.max(0, adapter.getCount() - 1);
        listEvents.setLayoutParams(params);
    }

    private void addHomeMarkers() {
        if (homeMap == null) return;

        homeMap.clear();

        for (Event event : allEvents) {
            if (event.getLatitude() != 0
                    && event.getLongitude() != 0) {
                homeMap.addMarker(new MarkerOptions()
                        .position(new LatLng(
                                event.getLatitude(),
                                event.getLongitude()))
                        .title(event.getTitle())
                        .snippet(event.getVenueName()));
            }
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        if (mapView != null) mapView.onStart();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
    }

    @Override
    public void onPause() {
        if (mapView != null) mapView.onPause();
        super.onPause();
    }

    @Override
    public void onStop() {
        if (mapView != null) mapView.onStop();
        super.onStop();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        if (mapView != null) mapView.onLowMemory();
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

        super.onDestroyView();
    }
}