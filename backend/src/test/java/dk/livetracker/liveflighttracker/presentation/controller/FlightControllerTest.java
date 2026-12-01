package dk.livetracker.liveflighttracker.presentation.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import dk.livetracker.liveflighttracker.application.service.FlightService;
import dk.livetracker.liveflighttracker.domain.FlightRoute;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class FlightControllerTest {

  private FlightService flightService;
  private FlightController controller;

  @BeforeEach
  void setUp() {
    flightService = mock(FlightService.class);
    controller = new FlightController(flightService);
  }

  @Test
  void getFlightRouteReturnsOkWhenRouteExists() {
    // Given
    String callsign = "SIA304";
    FlightRoute route = new FlightRoute(callsign, "Singapore Airlines", null, null);

    when(flightService.flightRouteInfo(callsign)).thenReturn(Optional.of(route));

    // When
    ResponseEntity<FlightRoute> response = controller.getFlightRoute(callsign);

    // Then
    assertEquals(HttpStatus.OK, response.getStatusCode());
    assertEquals(route, response.getBody());
    verify(flightService).flightRouteInfo(callsign);
  }

  @Test
  void getFlightRouteReturnsNoContentWhenRouteDoesNotExist() {
    // Given
    String callsign = "UNKNOWN";

    when(flightService.flightRouteInfo(callsign)).thenReturn(Optional.empty());

    // When
    ResponseEntity<FlightRoute> response = controller.getFlightRoute(callsign);

    // Then
    assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    assertNull(response.getBody());
    verify(flightService).flightRouteInfo(callsign);
  }
}
