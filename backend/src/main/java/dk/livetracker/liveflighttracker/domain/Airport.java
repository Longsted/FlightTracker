package dk.livetracker.liveflighttracker.domain;

public record Airport(
    String name, String municipality, String country, Double latitude, Double longitude) {}
