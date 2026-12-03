package dk.livetracker.liveflighttracker.infrastructure.flightdatasnapshot;

import dk.livetracker.liveflighttracker.application.dto.FlightDataSnapshot;
import dk.livetracker.liveflighttracker.application.dto.FlightDataStatus;
import dk.livetracker.liveflighttracker.application.interfaces.FlightDataStore;
import dk.livetracker.liveflighttracker.domain.Flight;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class InMemoryFlightDataStore implements FlightDataStore {

  private volatile FlightDataSnapshot state =
      new FlightDataSnapshot(List.of(), FlightDataStatus.initial());

  @Override
  public FlightDataSnapshot getState() {
    return state;
  }

  @Override
  public void updateSnapshot(List<Flight> flights) {
    state =
        new FlightDataSnapshot(
            Objects.requireNonNull(flights, "flights must not be null"),
            FlightDataStatus.success(Instant.now()));
  }

  @Override
  public void recordRefreshFailure() {
    FlightDataSnapshot current = state;

    state = new FlightDataSnapshot(current.flights(), current.status().withFailure(Instant.now()));
  }
}
