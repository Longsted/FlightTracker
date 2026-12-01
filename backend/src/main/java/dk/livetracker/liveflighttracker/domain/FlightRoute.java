package dk.livetracker.liveflighttracker.domain;

public record FlightRoute(String callsign, String airline, Airport origin, Airport destination) {}
