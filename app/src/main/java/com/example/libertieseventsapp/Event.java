package com.example.libertieseventsapp;

public class Event {

    private String eventId;
    private String title;
    private String description;
    private String category;
    private String venueName;
    private String address;
    private String area;
    private String start;
    private String end;
    private int capacity;
    private boolean isFree;
    private double latitude;
    private double longitude;

    // Required empty constructor for Firebase
    public Event() {
    }

    public Event(String eventId, String title, String description,
                 String category, String venueName, String address,
                 String area, String start, String end, int capacity,
                 boolean isFree, double latitude, double longitude) {

        this.eventId = eventId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.venueName = venueName;
        this.address = address;
        this.area = area;
        this.start = start;
        this.end = end;
        this.capacity = capacity;
        this.isFree = isFree;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getVenueName() {
        return venueName;
    }

    public void setVenueName(String venueName) {
        this.venueName = venueName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getStart() {
        return start;
    }

    public void setStart(String start) {
        this.start = start;
    }

    public String getEnd() {
        return end;
    }

    public void setEnd(String end) {
        this.end = end;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public boolean isFree() {
        return isFree;
    }

    public void setFree(boolean free) {
        isFree = free;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }
}
