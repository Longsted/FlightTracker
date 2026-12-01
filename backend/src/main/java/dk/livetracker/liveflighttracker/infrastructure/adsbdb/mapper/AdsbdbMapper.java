package dk.livetracker.liveflighttracker.infrastructure.adsbdb.mapper;

import dk.livetracker.liveflighttracker.domain.FlightRoute;
import dk.livetracker.liveflighttracker.infrastructure.adsbdb.dto.AdsbdbCallsignResponse;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class AdsbdbMapper {
  private final AirportMapper airportMapper;

  public AdsbdbMapper(AirportMapper airportMapper) {
    this.airportMapper = airportMapper;
  }

  public FlightRoute flightRouteDetails(AdsbdbCallsignResponse apiResponse) {
    Objects.requireNonNull(apiResponse, "apiResponse must not be null");
    var responseData =
        Objects.requireNonNull(apiResponse.responseData(), "response data must not be null");

    var route = Objects.requireNonNull(responseData.flightRoute(), "flightRoute must not be null");
    return new FlightRoute(
        route.callsign(),
        route.airline() != null ? route.airline().name() : null,
        airportMapper.toDomain(route.origin()),
        airportMapper.toDomain(route.destination()));
  }
}
