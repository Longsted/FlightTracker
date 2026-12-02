package dk.livetracker.liveflighttracker.infrastructure.adsbdb;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import dk.livetracker.liveflighttracker.infrastructure.adsbdb.dto.AdsbdbCallsignResponse;
import dk.livetracker.liveflighttracker.infrastructure.adsbdb.dto.AdsbdbFlightOnlineResponse;
import dk.livetracker.liveflighttracker.infrastructure.exception.FlightDataProviderException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class AdsbdbClientTest {

  private static final String BASE_URL = "https://api.adsbdb.com";
  private static final String CALLSIGN_URL = BASE_URL + "/v0/callsign/SIA304";
  private static final String STATUS_URL = BASE_URL + "/v0/online";
  private static final String CALLSIGN = "SIA304";

  private static final String VALID_ROUTE_JSON =
      """
      {
          "response": {
              "flightroute": {
                  "callsign": "%s",
                  "airline": {
                      "name": "Singapore Airlines"
                  },
                  "origin": {
                      "country_name": "Singapore",
                      "latitude": 1.35019,
                      "longitude": 103.994,
                      "municipality": "Singapore",
                      "name": "Singapore Changi Airport"
                  },
                  "destination": {
                      "country_name": "Belgium",
                      "latitude": 50.9014,
                      "longitude": 4.48444,
                      "municipality": "Brussels",
                      "name": "Brussels Airport"
                  }
              }
          }
      }
      """
          .replace("%s", CALLSIGN);

  private static final String MINIMAL_ROUTE_JSON =
      """
      {
          "response": {
              "flightroute": {
                  "callsign": "%s"
              }
          }
      }
      """
          .replace("%s", CALLSIGN);

  private static final String VALID_STATUS_JSON =
      """
      {
          "response": {
              "api_version": "v2.2",
              "uptime": 123456
          }
      }
      """;

  private static final String RATE_LIMIT_ERROR = "temporary rate limit hit at ADSBDB";

  private static final String ROUTE_ERROR = "Failed to retrieve info from ADSBDB";

  private static final String STATUS_ERROR = "Failed to connect to ADSBDB";

  private static final String EMPTY_ROUTE_ERROR =
      "ADSBDB returned an empty response for callsign:" + CALLSIGN;

  private static final String EMPTY_STATUS_ERROR = "ADSBDB returned empty response for status";

  private MockRestServiceServer mockServer;
  private AdsbdbClient client;

  @BeforeEach
  void setUp() {
    RestClient.Builder restClientBuilder = RestClient.builder();

    mockServer = MockRestServiceServer.bindTo(restClientBuilder).build();

    client = new AdsbdbClient(restClientBuilder);
  }

  @AfterEach
  void teardown() {
    mockServer.verify();
  }

  @Test
  void getRouteInfoShouldReturnResponseWhenApiCallSucceeds() {
    // Given
    mockServer
        .expect(requestTo(CALLSIGN_URL))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess(VALID_ROUTE_JSON, MediaType.APPLICATION_JSON));

    // When
    AdsbdbCallsignResponse response = client.getRouteInfo(CALLSIGN);

    // Then
    assertNotNull(response);
    assertNotNull(response.responseData());
    assertNotNull(response.responseData().flightRoute());

    assertEquals(CALLSIGN, response.responseData().flightRoute().callsign());
    assertEquals("Singapore Airlines", response.responseData().flightRoute().airline().name());
  }

  @Test
  void getRouteInfoShouldNormalizeCallsign() {
    // Given
    mockServer
        .expect(requestTo(CALLSIGN_URL))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess(MINIMAL_ROUTE_JSON, MediaType.APPLICATION_JSON));

    // When
    AdsbdbCallsignResponse response = client.getRouteInfo(" sia304 ");

    // Then
    assertNotNull(response);
    assertEquals(CALLSIGN, response.responseData().flightRoute().callsign());
  }

  @Test
  void getRouteInfoShouldReturnNullWhenCallsignIsNotFound() {
    // Given
    mockServer
        .expect(requestTo(CALLSIGN_URL))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withResourceNotFound());

    // When
    AdsbdbCallsignResponse response = client.getRouteInfo(CALLSIGN);

    // Then
    assertNull(response);
  }

  @Test
  void getRouteInfoShouldThrowFlightDataProviderExceptionWhenRateLimitIsHit() {
    // Given
    mockServer
        .expect(requestTo(CALLSIGN_URL))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withTooManyRequests());

    // When & Then
    FlightDataProviderException exception =
        assertThrows(FlightDataProviderException.class, () -> client.getRouteInfo(CALLSIGN));

    assertEquals(RATE_LIMIT_ERROR, exception.getMessage());
  }

  @Test
  void getRouteInfoShouldThrowFlightDataProviderExceptionWhenServerReturns500() {
    // Given
    mockServer
        .expect(requestTo(CALLSIGN_URL))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withServerError());

    // When & Then
    FlightDataProviderException exception =
        assertThrows(FlightDataProviderException.class, () -> client.getRouteInfo(CALLSIGN));

    assertEquals(ROUTE_ERROR, exception.getMessage());

    assertInstanceOf(RestClientException.class, exception.getCause());
  }

  @Test
  void getRouteInfoShouldThrowFlightDataProviderExceptionWhenResponseIsEmpty() {
    // Given
    mockServer
        .expect(requestTo(CALLSIGN_URL))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess("", MediaType.APPLICATION_JSON));

    // When & Then
    FlightDataProviderException exception =
        assertThrows(FlightDataProviderException.class, () -> client.getRouteInfo(CALLSIGN));

    assertEquals(EMPTY_ROUTE_ERROR, exception.getMessage());
  }

  @Test
  void getRouteInfoShouldThrowIllegalArgumentExceptionWhenCallsignIsNull() {
    // Given
    String callsign = null;

    // When & Then
    assertThrows(IllegalArgumentException.class, () -> client.getRouteInfo(callsign));
  }

  @Test
  void getRouteInfoShouldThrowIllegalArgumentExceptionWhenCallsignIsBlank() {
    // Given
    String callsign = "   ";

    // When & Then
    assertThrows(IllegalArgumentException.class, () -> client.getRouteInfo(callsign));
  }

  @Test
  void getStatusShouldReturnResponseWhenApiCallSucceeds() {
    // Given
    mockServer
        .expect(requestTo(STATUS_URL))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess(VALID_STATUS_JSON, MediaType.APPLICATION_JSON));

    // When
    AdsbdbFlightOnlineResponse response = client.getStatus();

    // Then
    assertNotNull(response);
    assertNotNull(response.response());
    assertEquals("v2.2", response.response().apiVersion());
    assertEquals(123456L, response.response().uptime());
  }

  @Test
  void getStatusShouldThrowFlightDataProviderExceptionWhenServerReturns500() {
    // Given
    mockServer
        .expect(requestTo(STATUS_URL))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withServerError());

    // When & Then
    FlightDataProviderException exception =
        assertThrows(FlightDataProviderException.class, client::getStatus);

    assertEquals(STATUS_ERROR, exception.getMessage());

    assertInstanceOf(RestClientException.class, exception.getCause());
  }

  @Test
  void getStatusShouldThrowFlightDataProviderExceptionWhenResponseIsEmpty() {
    // Given
    mockServer
        .expect(requestTo(STATUS_URL))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess("", MediaType.APPLICATION_JSON));

    // When & Then
    FlightDataProviderException exception =
        assertThrows(FlightDataProviderException.class, client::getStatus);

    assertEquals(EMPTY_STATUS_ERROR, exception.getMessage());
  }
}
