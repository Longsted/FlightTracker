package dk.livetracker.liveflighttracker.infrastructure.adsbdb;

import dk.livetracker.liveflighttracker.infrastructure.adsbdb.dto.AdsbdbCallsignResponse;
import dk.livetracker.liveflighttracker.infrastructure.adsbdb.dto.AdsbdbFlightOnlineResponse;
import dk.livetracker.liveflighttracker.infrastructure.exception.FlightDataProviderException;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class AdsbdbClient {

  private static final Logger log = LoggerFactory.getLogger(AdsbdbClient.class);

  private final RestClient restClient;

  public AdsbdbClient(RestClient.Builder builder) {
    this.restClient = builder.baseUrl("https://api.adsbdb.com").build();
  }

  public AdsbdbCallsignResponse getRouteInfo(String callsign) {

    if (callsign == null || callsign.isBlank()) {
      throw new IllegalArgumentException("Callsign must not be blank");
    }

    String cleanCallSign = callsign.trim().toUpperCase(Locale.ROOT);

    AdsbdbCallsignResponse response;
    try {
      response =
          restClient
              .get()
              .uri("/v0/callsign/{callsign}", cleanCallSign)
              .retrieve()
              .body(AdsbdbCallsignResponse.class);
    } catch (HttpClientErrorException.NotFound e) {
      log.info("(404) no route found at ADSBDB for callsign {}", cleanCallSign);
      return null;
    } catch (HttpClientErrorException.TooManyRequests e) {
      log.warn("(429) Rate limit hit at ADSBDB for callsign {}", cleanCallSign);
      throw new FlightDataProviderException("temporary rate limit hit at ADSBDB", e);
    } catch (RestClientException e) {
      log.warn("Failed to retrieve callsign: {}", cleanCallSign, e);
      throw new FlightDataProviderException("Failed to retrieve info from ADSBDB", e);
    }

    if (response == null) {
      log.warn("ADSBDB empty response for callsign: {}", cleanCallSign);
      throw new FlightDataProviderException(
          "ADSBDB returned an empty response for callsign:" + cleanCallSign);
    }

    return response;
  }

  // retained for future potential use
  public AdsbdbFlightOnlineResponse getStatus() {

    AdsbdbFlightOnlineResponse response;

    try {
      response =
          restClient.get().uri("/v0/online").retrieve().body(AdsbdbFlightOnlineResponse.class);
    } catch (RestClientException e) {
      log.warn("Failed to retrieve online status for ADSBDB", e);
      throw new FlightDataProviderException("Failed to connect to ADSBDB", e);
    }
    if (response == null) {
      log.warn("empty response on ADSBDB online endpoint");
      throw new FlightDataProviderException("ADSBDB returned empty response for status");
    }
    return response;
  }
}
