package dk.livetracker.liveflighttracker.infrastructure.adsbdb.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AdsbdbCallsignResponse(@JsonProperty("response") ResponseData responseData) {

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record ResponseData(@JsonProperty("flightroute") FlightRouteData flightRoute) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record FlightRouteData(
      String callsign, Airline airline, Airport origin, Airport destination) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Airline(String name) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Airport(
      @JsonProperty("country_name") String country,
      Double latitude,
      Double longitude,
      String municipality,
      String name,
      @JsonProperty("icao_code") String icaoCode) {}
}
