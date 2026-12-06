package com.example.libertieseventsapp;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class CalendarFragment extends Fragment {

    private final String databaseUrl =
            "https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app";

    private GridLayout calendarGrid;
    private TextView monthTitle;
    private ListView eventList;

    private final ArrayList<Event> allEvents = new ArrayList<>();
    private final ArrayList<Event> selectedEvents = new ArrayList<>();

    private EventAdapter adapter;

    private Calendar currentMonth;
    private Calendar selectedDate;

    private DatabaseReference eventsRef;
    private ValueEventListener eventsListener;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_calendar,
                container,
                false);

        calendarGrid = view.findViewById(R.id.calendarGrid);
        monthTitle = view.findViewById(R.id.textCalendarMonth);
        eventList = view.findViewById(R.id.listCalendarEvents);

        Calendar today = Calendar.getInstance();

        currentMonth = (Calendar) today.clone();
        currentMonth.set(Calendar.DAY_OF_MONTH, 1);

        selectedDate = (Calendar) today.clone();

        adapter = new EventAdapter(
                requireContext(),
                selectedEvents);

        eventList.setAdapter(adapter);

        eventList.setOnItemClickListener((parent, row, position, id) -> {

            Event event = selectedEvents.get(position);

            Intent intent = new Intent(
                    requireContext(),
                    DetailsActivity.class);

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

        view.findViewById(R.id.buttonPreviousMonth)
                .setOnClickListener(v -> {

                    currentMonth.add(Calendar.MONTH, -1);

                    selectedDate = (Calendar) currentMonth.clone();

                    drawCalendar();
                });

        view.findViewById(R.id.buttonNextMonth)
                .setOnClickListener(v -> {

                    currentMonth.add(Calendar.MONTH, 1);

                    selectedDate = (Calendar) currentMonth.clone();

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
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };

        eventsRef.addValueEventListener(eventsListener);
    }

    private void drawCalendar() {

        if (calendarGrid == null) {
            return;
        }

        calendarGrid.removeAllViews();

        SimpleDateFormat monthFormat =
                new SimpleDateFormat("MMMM yyyy", Locale.getDefault());

        monthTitle.setText(monthFormat.format(currentMonth.getTime()));

        String[] weekdays = {
                "M", "T", "W", "T", "F", "S", "S"
        };

        // Add weekday headings.
        for (String day : weekdays) {

            TextView heading = new TextView(requireContext());

            heading.setText(day);
            heading.setGravity(Gravity.CENTER);
            heading.setTextColor(Color.GRAY);
            heading.setTypeface(null, Typeface.BOLD);

            GridLayout.LayoutParams params =
                    new GridLayout.LayoutParams();

            params.width = 0;
            params.height = 42;

            params.columnSpec = GridLayout.spec(
                    GridLayout.UNDEFINED, 1f);

            calendarGrid.addView(heading, params);
        }

        Calendar firstDay = (Calendar) currentMonth.clone();

        firstDay.set(Calendar.DAY_OF_MONTH, 1);

        // Convert Sunday-first Calendar numbering to Monday-first.
        int startingColumn =
                (firstDay.get(Calendar.DAY_OF_WEEK) + 5) % 7;

        int daysInMonth =
                currentMonth.getActualMaximum(Calendar.DAY_OF_MONTH);

        // Empty cells before the first day.
        for (int i = 0; i < startingColumn; i++) {
            addCalendarCell("", null, false);
        }

        // Add all days in the month.
        for (int day = 1; day <= daysInMonth; day++) {

            Calendar date = (Calendar) currentMonth.clone();

            date.set(Calendar.DAY_OF_MONTH, day);

            boolean hasEvents = hasEventOnDate(date);

            addCalendarCell(
                    String.valueOf(day),
                    date,
                    hasEvents);
        }

        showSelectedDateEvents();
    }

    private void addCalendarCell(
            String text,
            Calendar date,
            boolean hasEvents) {

        TextView cell = new TextView(requireContext());

        cell.setText(text);
        cell.setGravity(Gravity.CENTER);
        cell.setTextSize(15);
        cell.setTextColor(Color.rgb(35, 45, 39));

        GridLayout.LayoutParams params =
                new GridLayout.LayoutParams();

        params.width = 0;
        params.height = 48;

        params.columnSpec = GridLayout.spec(
                GridLayout.UNDEFINED, 1f);

        if (date != null) {

            if (isSameDate(date, selectedDate)) {

                cell.setBackgroundColor(
                        Color.rgb(71, 123, 104));

                cell.setTextColor(Color.WHITE);

            } else if (hasEvents) {

                cell.setBackgroundColor(
                        Color.rgb(222, 239, 229));
            }

            cell.setOnClickListener(v -> {

                selectedDate = (Calendar) date.clone();

                drawCalendar();
            });
        }

        calendarGrid.addView(cell, params);

        if (hasEvents && date != null
                && !isSameDate(date, selectedDate)) {

            cell.setTypeface(null, Typeface.BOLD);
        }
    }

    private boolean hasEventOnDate(Calendar date) {

        for (Event event : allEvents) {

            Calendar eventDate = getEventDate(event);

            if (eventDate != null
                    && isSameDate(date, eventDate)) {

                return true;
            }
        }

        return false;
    }

    // Supports date-only and ISO date/time formats.
    private Calendar getEventDate(Event event) {

        if (event == null || event.getStart() == null) {
            return null;
        }

        String start = event.getStart().trim();

        if (start.isEmpty()) {
            return null;
        }

        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mmXXX",
                "yyyy-MM-dd'T'HH:mm:ssX",
                "yyyy-MM-dd'T'HH:mmX",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm'Z'",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm",
                "yyyy-MM-dd"
        };

        for (String pattern : patterns) {

            try {

                SimpleDateFormat format =
                        new SimpleDateFormat(pattern, Locale.US);

                format.setLenient(false);

                if (pattern.contains("'Z'")) {
                    format.setTimeZone(TimeZone.getTimeZone("UTC"));
                }

                ParsePosition position = new ParsePosition(0);

                Date parsedDate = format.parse(start, position);

                if (parsedDate != null
                        && position.getIndex() == start.length()) {

                    Calendar result = Calendar.getInstance();

                    result.setTime(parsedDate);

                    return result;
                }

            } catch (Exception e) {
                // Try the next supported date format.
            }
        }

        return null;
    }

    private boolean isSameDate(Calendar first, Calendar second) {

        if (first == null || second == null) {
            return false;
        }

        return first.get(Calendar.YEAR)
                == second.get(Calendar.YEAR)

                && first.get(Calendar.MONTH)
                == second.get(Calendar.MONTH)

                && first.get(Calendar.DAY_OF_MONTH)
                == second.get(Calendar.DAY_OF_MONTH);
    }

    private void showSelectedDateEvents() {

        if (selectedDate == null || adapter == null) {
            return;
        }

        selectedEvents.clear();

        for (Event event : allEvents) {

            Calendar eventDate = getEventDate(event);

            if (eventDate != null
                    && isSameDate(selectedDate, eventDate)) {

                selectedEvents.add(event);
            }
        }

        adapter.notifyDataSetChanged();

        setListHeight();
    }

    private void setListHeight() {

        if (adapter == null || eventList == null) {
            return;
        }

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

        ViewGroup.LayoutParams params =
                eventList.getLayoutParams();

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

        calendarGrid = null;
        monthTitle = null;
        eventList = null;
        adapter = null;

        super.onDestroyView();
    }
}
