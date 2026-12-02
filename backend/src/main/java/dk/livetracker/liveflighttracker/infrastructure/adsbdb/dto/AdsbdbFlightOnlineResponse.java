package dk.livetracker.liveflighttracker.infrastructure.adsbdb.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AdsbdbFlightOnlineResponse(ResponseData response) {

  public record ResponseData(@JsonProperty("api_version") String apiVersion, long uptime) {}
}
