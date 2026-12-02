package dk.livetracker.liveflighttracker.infrastructure.adsbdb.mapper;

import dk.livetracker.liveflighttracker.domain.Airport;
import dk.livetracker.liveflighttracker.infrastructure.adsbdb.dto.AdsbdbCallsignResponse;
import org.springframework.stereotype.Component;

@Component
public class AirportMapper {

  public Airport toDomain(AdsbdbCallsignResponse.Airport airport) {
    if (airport == null) {
      return null;
    }
    return new Airport(
        airport.name(),
        airport.municipality(),
        airport.country(),
        airport.icaoCode(),
        airport.latitude(),
        airport.longitude());
  }
}
