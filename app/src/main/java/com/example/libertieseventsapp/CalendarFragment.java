package com.example.libertieseventsapp;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.GridLayout;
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

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

public class CalendarFragment extends Fragment {

    private final String databaseUrl =
            "https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app";

    private GridLayout calendarGrid;
    private TextView monthTitle;
    private ListView eventList;

    private final ArrayList<Event> allEvents = new ArrayList<>();
    private final ArrayList<Event> selectedEvents = new ArrayList<>();

    private EventAdapter adapter;
    private YearMonth currentMonth = YearMonth.now();
    private LocalDate selectedDate = LocalDate.now();

    private DatabaseReference eventsRef;
    private ValueEventListener eventsListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_calendar, container, false);

        calendarGrid = view.findViewById(R.id.calendarGrid);
        monthTitle = view.findViewById(R.id.textCalendarMonth);
        eventList = view.findViewById(R.id.listCalendarEvents);

        adapter = new EventAdapter(requireContext(), selectedEvents);
        eventList.setAdapter(adapter);

        eventList.setOnItemClickListener((parent, row, position, id) -> {
            Event event = selectedEvents.get(position);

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

        view.findViewById(R.id.buttonPreviousMonth).setOnClickListener(v -> {
            currentMonth = currentMonth.minusMonths(1);
            drawCalendar();
        });

        view.findViewById(R.id.buttonNextMonth).setOnClickListener(v -> {
            currentMonth = currentMonth.plusMonths(1);
            drawCalendar();
        });

        loadEvents();
        drawCalendar();

        return view;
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

                drawCalendar();
                showSelectedDateEvents();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };

        eventsRef.addValueEventListener(eventsListener);
    }

    private void drawCalendar() {
        if (calendarGrid == null) return;

        calendarGrid.removeAllViews();

        monthTitle.setText(currentMonth.format(
                DateTimeFormatter.ofPattern("MMMM yyyy")));

        String[] weekdays = {"M", "T", "W", "T", "F", "S", "S"};

        for (String day : weekdays) {
            TextView heading = new TextView(requireContext());
            heading.setText(day);
            heading.setGravity(Gravity.CENTER);
            heading.setTextColor(Color.GRAY);
            heading.setTypeface(null, Typeface.BOLD);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = 42;
            params.columnSpec = GridLayout.spec(
                    GridLayout.UNDEFINED, 1f);

            calendarGrid.addView(heading, params);
        }

        LocalDate firstDay = currentMonth.atDay(1);
        int startingColumn = firstDay.getDayOfWeek().getValue() - 1;
        int daysInMonth = currentMonth.lengthOfMonth();

        for (int i = 0; i < startingColumn; i++) {
            addCalendarCell("", null, false);
        }

        for (int day = 1; day <= daysInMonth; day++) {
            LocalDate date = currentMonth.atDay(day);
            boolean hasEvents = hasEventOnDate(date);

            addCalendarCell(
                    String.valueOf(day),
                    date,
                    hasEvents);
        }

        showSelectedDateEvents();
    }

    private void addCalendarCell(
            String text, LocalDate date, boolean hasEvents) {

        TextView cell = new TextView(requireContext());
        cell.setText(text);
        cell.setGravity(Gravity.CENTER);
        cell.setTextSize(15);
        cell.setTextColor(Color.rgb(35, 45, 39));

        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.width = 0;
        params.height = 48;
        params.columnSpec = GridLayout.spec(
                GridLayout.UNDEFINED, 1f);

        if (date != null) {
            if (date.equals(selectedDate)) {
                cell.setBackgroundColor(Color.rgb(71, 123, 104));
                cell.setTextColor(Color.WHITE);
            } else if (hasEvents) {
                cell.setBackgroundColor(Color.rgb(222, 239, 229));
            }

            cell.setOnClickListener(v -> {
                selectedDate = date;
                drawCalendar();
            });
        }

        calendarGrid.addView(cell, params);

        if (hasEvents && date != null && !date.equals(selectedDate)) {
            cell.setTypeface(null, Typeface.BOLD);
        }
    }

    private boolean hasEventOnDate(LocalDate date) {
        for (Event event : allEvents) {
            LocalDate eventDate = getEventDate(event);

            if (date.equals(eventDate)) {
                return true;
            }
        }

        return false;
    }

    private LocalDate getEventDate(Event event) {
        try {
            return Instant.parse(event.getStart())
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate();
        } catch (Exception e) {
            return null;
        }
    }

    private void showSelectedDateEvents() {
        if (selectedDate == null || adapter == null) return;

        selectedEvents.clear();

        for (Event event : allEvents) {
            if (selectedDate.equals(getEventDate(event))) {
                selectedEvents.add(event);
            }
        }

        adapter.notifyDataSetChanged();
        setListHeight();
    }

    private void setListHeight() {
        int totalHeight = 0;

        for (int i = 0; i < adapter.getCount(); i++) {
            View item = adapter.getView(i, null, eventList);
            item.measure(
                    View.MeasureSpec.makeMeasureSpec(
                            eventList.getWidth(),
                            View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.UNSPECIFIED);

            totalHeight += item.getMeasuredHeight();
        }

        ViewGroup.LayoutParams params = eventList.getLayoutParams();
        params.height = totalHeight
                + eventList.getDividerHeight()
                * Math.max(0, adapter.getCount() - 1);

        eventList.setLayoutParams(params);
    }

    @Override
    public void onDestroyView() {
        if (eventsRef != null && eventsListener != null) {
            eventsRef.removeEventListener(eventsListener);
        }

        super.onDestroyView();
    }
}