package dk.livetracker.liveflighttracker.application.interfaces;

import dk.livetracker.liveflighttracker.domain.FlightRoute;
import java.util.Optional;

/** Provides access to route data from an external data source. */
public interface FlightRouteProvider {

  /**
   * retrieves route data for the specified callsign from configured data source
   *
   * @param callsign
   * @return FlightRoute dto wrapped in Optional
   */
  Optional<FlightRoute> getRoute(String callsign);
}
