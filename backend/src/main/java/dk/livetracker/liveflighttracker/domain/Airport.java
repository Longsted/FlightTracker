package dk.livetracker.liveflighttracker.domain;

public record Airport(
    String name,
    String municipality,
    String country,
    String icaoCode,
    Double latitude,
    Double longitude) {}
