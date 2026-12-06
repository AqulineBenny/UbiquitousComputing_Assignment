package com.example.libertieseventsapp;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import java.util.ArrayList;

public class EventAdapter extends ArrayAdapter<Event> {

    public EventAdapter(Context context, ArrayList<Event> events) {
        super(context, 0, events);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        View view = convertView;

        if (view == null) {
            view = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_event, parent, false);
        }

        Event event = getItem(position);

        TextView title = view.findViewById(R.id.textEventTitle);
        TextView category = view.findViewById(R.id.textEventCategory);
        TextView date = view.findViewById(R.id.textEventDate);
        TextView location = view.findViewById(R.id.textEventLocation);
        TextView icon = view.findViewById(R.id.textEventIcon);

        if (event != null) {
            title.setText(event.getTitle());
            category.setText(event.getCategory());
            date.setText(formatDate(event.getStart()));
            location.setText(
                    event.getVenueName() + "\n" + event.getAddress());

            icon.setText(getCategoryIcon(event.getCategory()));
            icon.setBackground(categoryBackground(event.getCategory()));
        }

        return view;
    }

    private String formatDate(String value) {
        if (value == null || value.isEmpty()) {
            return "Date to be confirmed";
        }

        try {
            java.time.Instant instant =
                    java.time.Instant.parse(value);

            java.time.format.DateTimeFormatter formatter =
                    java.time.format.DateTimeFormatter
                            .ofPattern("EEE, d MMM · HH:mm")
                            .withZone(java.time.ZoneId.systemDefault());

            return formatter.format(instant);
        } catch (Exception e) {
            return value;
        }
    }

    private String getCategoryIcon(String category) {
        if (category == null) return "📅";

        if (category.contains("Education")) return "📚";
        if (category.contains("Health")) return "💚";
        if (category.contains("Family")) return "👨‍👩‍👧";
        if (category.contains("Environment")) return "🌱";
        if (category.contains("Arts")) return "🎨";
        if (category.contains("Social")) return "☕";
        if (category.contains("Advice")) return "🤝";
        if (category.contains("Sustainability")) return "🔧";

        return "📅";
    }

    private GradientDrawable categoryBackground(String category) {
        int color = Color.rgb(225, 240, 232);

        if (category != null) {
            if (category.contains("Health")) {
                color = Color.rgb(225, 242, 235);
            } else if (category.contains("Arts")) {
                color = Color.rgb(244, 230, 246);
            } else if (category.contains("Family")) {
                color = Color.rgb(255, 239, 220);
            } else if (category.contains("Environment")) {
                color = Color.rgb(225, 239, 224);
            }
        }

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(24);
        return drawable;
    }
}