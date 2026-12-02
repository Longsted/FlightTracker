package dk.livetracker.liveflighttracker.infrastructure.adsbdb;

import dk.livetracker.liveflighttracker.application.interfaces.FlightRouteProvider;
import dk.livetracker.liveflighttracker.domain.FlightRoute;
import dk.livetracker.liveflighttracker.infrastructure.adsbdb.mapper.AdsbdbMapper;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!e2e")
public class AdsbdbFlightRouteProvider implements FlightRouteProvider {

  private final AdsbdbClient client;
  private final AdsbdbMapper mapper;

  public AdsbdbFlightRouteProvider(AdsbdbClient client, AdsbdbMapper mapper) {
    this.client = client;
    this.mapper = mapper;
  }

  @Override
  public Optional<FlightRoute> getRoute(String callsign) {
    var response = client.getRouteInfo(callsign);

    if (response == null) {
      return Optional.empty();
    }
    return Optional.of(mapper.flightRouteDetails(response));
  }
}
