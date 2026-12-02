package dk.livetracker.liveflighttracker.infrastructure.adsbdb.mapper;

import static org.junit.jupiter.api.Assertions.*;

import dk.livetracker.liveflighttracker.domain.FlightRoute;
import dk.livetracker.liveflighttracker.infrastructure.adsbdb.dto.AdsbdbCallsignResponse;
import org.junit.jupiter.api.Test;
import testutil.AdsbdbTestFactory;

class AdsbdbMapperTest {

  private final AirportMapper airportMapper = new AirportMapper();
  private final AdsbdbMapper adsbdbMapper = new AdsbdbMapper(airportMapper);

  @Test
  void flightRouteDetailMapsAllFieldsCorrectly() {
    // Given
    var apiResponse = AdsbdbTestFactory.createFlightRouteResponse();

    // When
    FlightRoute result = adsbdbMapper.flightRouteDetails(apiResponse);

    // Then
    assertNotNull(result);
    assertEquals("SIA304", result.callsign());
    assertEquals("Singapore Airlines", result.airline());

    assertEquals("Singapore Changi Airport", result.origin().name());
    assertEquals("Singapore", result.origin().country());

    assertEquals("Brussels Airport", result.destination().name());
    assertEquals("Belgium", result.destination().country());
  }

  @Test
  void flightRouteDetailsMapsNullAirline() {
    // Given
    var flightRoute = new AdsbdbCallsignResponse.FlightRouteData("SIA304", null, null, null);

    var responseData = new AdsbdbCallsignResponse.ResponseData(flightRoute);
    var apiResponse = new AdsbdbCallsignResponse(responseData);

    // When
    FlightRoute result = adsbdbMapper.flightRouteDetails(apiResponse);

    // Then
    assertNotNull(result);
    assertNull(result.airline());
    assertNull(result.origin());
    assertNull(result.destination());
  }

  @Test
  void flightRouteDetailsThrowsExceptionWhenApiResponseIsNull() {
    // Given
    AdsbdbCallsignResponse apiResponse = null;

    // When & Then
    assertThrows(NullPointerException.class, () -> adsbdbMapper.flightRouteDetails(apiResponse));
  }

  @Test
  void flightRouteDetailsThrowsExceptionWhenResponseDataIsNull() {
    // Given
    var apiResponse = new AdsbdbCallsignResponse(null);

    // When & Then
    assertThrows(NullPointerException.class, () -> adsbdbMapper.flightRouteDetails(apiResponse));
  }

  @Test
  void flightRouteDetailsThrowsExceptionWhenFlightRouteIsNull() {
    // Given
    var responseData = new AdsbdbCallsignResponse.ResponseData(null);
    var apiResponse = new AdsbdbCallsignResponse(responseData);

    // When & Then
    assertThrows(NullPointerException.class, () -> adsbdbMapper.flightRouteDetails(apiResponse));
  }
}
