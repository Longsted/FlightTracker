package dk.livetracker.liveflighttracker.infrastructure.testing;

import dk.livetracker.liveflighttracker.application.interfaces.FlightRouteProvider;
import dk.livetracker.liveflighttracker.domain.Airport;
import dk.livetracker.liveflighttracker.domain.FlightRoute;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("e2e")
public class SimulatedAdsbdbFlightRouteProvider implements FlightRouteProvider {
  @Override
  public Optional<FlightRoute> getRoute(String callsign) {
    if (!"SAS123".equals(callsign)) {
      return Optional.empty();
    }

    Airport origin =
        new Airport("Copenhagen Airport", "Copenhagen", "Denmark", "EKCH", 55.6181, 12.6561);

    Airport destination =
        new Airport(
            "London Heathrow Airport", "London", "United Kingdom", "EGLL", 51.4700, -0.4543);

    return Optional.of(new FlightRoute("SAS123", "Scandinavian Airlines", origin, destination));
  }
}
