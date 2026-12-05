package com.example.libertieseventsapp;

import android.content.Context;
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

        Event event = getItem(position);

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_event, parent, false);
        }

        TextView title = convertView.findViewById(R.id.textEventTitle);
        TextView category = convertView.findViewById(R.id.textEventCategory);
        TextView date = convertView.findViewById(R.id.textEventDate);
        TextView location = convertView.findViewById(R.id.textEventLocation);

        if (event != null) {
            title.setText(event.getTitle());
            category.setText(event.getCategory());
            date.setText(event.getStart());
            location.setText(event.getVenueName() + ", " + event.getAddress());
        }

        return convertView;
    }
}
