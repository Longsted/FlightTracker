package dk.livetracker.liveflighttracker.application.dto;

import dk.livetracker.liveflighttracker.domain.Flight;
import java.util.List;
import java.util.Objects;

public record FlightDataSnapshot(List<Flight> flights, FlightDataStatus status) {
  public FlightDataSnapshot {
    flights = List.copyOf(Objects.requireNonNull(flights, "flights must not be null"));
    Objects.requireNonNull(status, "status must not be null");
  }
}
