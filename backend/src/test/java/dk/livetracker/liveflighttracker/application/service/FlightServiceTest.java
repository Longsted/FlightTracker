package dk.livetracker.liveflighttracker.application.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static testutil.FlightTestDataFactory.*;

import dk.livetracker.liveflighttracker.application.dto.FlightDataStatus;
import dk.livetracker.liveflighttracker.application.dto.FlightFilter;
import dk.livetracker.liveflighttracker.application.filter.FlightFiltering;
import dk.livetracker.liveflighttracker.application.interfaces.FlightDataProvider;
import dk.livetracker.liveflighttracker.application.interfaces.FlightDataStore;
import dk.livetracker.liveflighttracker.application.interfaces.FlightRouteProvider;
import dk.livetracker.liveflighttracker.domain.Flight;
import dk.livetracker.liveflighttracker.domain.FlightRoute;
import dk.livetracker.liveflighttracker.infrastructure.exception.FlightDataProviderException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class FlightServiceTest {

  private FlightDataProvider provider;
  private FlightDataStore snapshotStore;
  private FlightService service;
  private FlightFiltering flightFiltering;
  private FlightRouteProvider flightRouteProvider;

  @BeforeEach
  void setUp() {
    provider = mock(FlightDataProvider.class);
    snapshotStore = mock(FlightDataStore.class);
    flightFiltering = mock(FlightFiltering.class);
    flightRouteProvider = mock(FlightRouteProvider.class);
    service = new FlightService(provider, snapshotStore, flightFiltering, flightRouteProvider);
  }

  @Test
  void getCurrentFlightsReturnsFlightsFromSnapshot() {
    // Given
    Flight flight = createFlight(10.0, 56.0);
    List<Flight> expectedFlights = List.of(flight);

    when(snapshotStore.getSnapshot()).thenReturn(expectedFlights);

    // When
    List<Flight> actualFlights = service.getCurrentFlights();

    // Then
    assertEquals(expectedFlights, actualFlights);
    verify(snapshotStore).getSnapshot();
  }

  @Test
  void getCurrentFlightsExcludesFlightsWithInvalidPosition() {
    // Given
    Flight validFlight = createFlight(10.0, 56.0);
    Flight missingPosition = createFlight(null, null);
    Flight invalidLongitude = createFlight(181.0, 56.0);
    Flight invalidLatitude = createFlight(10.0, 91.0);

    when(snapshotStore.getSnapshot())
        .thenReturn(List.of(validFlight, missingPosition, invalidLongitude, invalidLatitude));

    // When
    List<Flight> actualFlights = service.getCurrentFlights();

    // Then
    assertEquals(List.of(validFlight), actualFlights);
  }

  @Test
  void refreshFlightsFetchesFlightsAndUpdatesSnapshot() {
    // Given
    List<Flight> flights = List.of(createFlight(10.0, 56.0));
    when(provider.getCurrentFlights()).thenReturn(flights);

    // When
    service.refreshFlights();

    // Then
    verify(provider).getCurrentFlights();
    verify(snapshotStore).updateSnapshot(flights);
    verify(snapshotStore).recordRefreshSuccess();
    verify(snapshotStore, never()).recordRefreshFailure();
  }

  @Test
  void refreshFlightsDoesNotUpdateSnapshotWhenProviderFails() {
    // Given
    when(provider.getCurrentFlights()).thenThrow(new RuntimeException("Provider unavailable"));

    // When & Then
    assertThrows(RuntimeException.class, () -> service.refreshFlights());

    verify(snapshotStore).recordRefreshFailure();
    verify(snapshotStore, never()).updateSnapshot(anyList());
    verify(snapshotStore, never()).recordRefreshSuccess();
  }

  @Test
  void searchFlightsTrimsAndMatchesCallsignCaseInsensitively() {
    // Given
    Flight flight = createFlightWithIdentifiers("abc123", "SAS123");
    when(snapshotStore.getSnapshot()).thenReturn(List.of(flight));

    // When
    List<Flight> result = service.searchFlights("  sas  ");

    // Then
    assertEquals(List.of(flight), result);
  }

  @Test
  void searchFlightsMatchesIcao24() {
    // Given
    Flight flight = createFlightWithIdentifiers("4acb58", "SAS123");
    when(snapshotStore.getSnapshot()).thenReturn(List.of(flight));

    // When
    List<Flight> result = service.searchFlights("4ACB");

    // Then
    assertEquals(List.of(flight), result);
  }

  @Test
  void searchFlightsHandlesMissingIdentifiers() {
    // Given
    Flight flightWithMissingCallsign = createFlightWithIdentifiers("4acb58", null);

    Flight flightWithMissingIcao24 = createFlightWithIdentifiers(null, "KLM123");

    when(snapshotStore.getSnapshot())
        .thenReturn(List.of(flightWithMissingCallsign, flightWithMissingIcao24));

    // When
    List<Flight> result = service.searchFlights("4acb");

    // Then
    assertEquals(List.of(flightWithMissingCallsign), result);
  }

  @Test
  void searchFlightsReturnsEmptyWhenNoMatchOrQueryIsBlank() {
    // Given
    Flight flight = createFlightWithIdentifiers("abc123", "SAS123");
    when(snapshotStore.getSnapshot()).thenReturn(List.of(flight));

    // When & Then
    assertTrue(service.searchFlights("NOTFOUND").isEmpty());
    assertTrue(service.searchFlights("").isEmpty());
    assertTrue(service.searchFlights("   ").isEmpty());
    assertTrue(service.searchFlights(null).isEmpty());
  }

  @Test
  void filterFlightsPassesValidFlightsToFlightFiltering() {
    // Given
    Flight validFlight = createFlight(10.0, 56.0);
    Flight invalidFlight = createFlight(181.0, 56.0);

    FlightFilter filter =
        new FlightFilter("Denmark", null, null, null, null, null, null, null, null, null);

    List<Flight> snapshot = List.of(validFlight, invalidFlight);
    List<Flight> expectedFlights = List.of(validFlight);

    when(snapshotStore.getSnapshot()).thenReturn(snapshot);
    when(flightFiltering.filter(expectedFlights, filter)).thenReturn(expectedFlights);

    // When
    List<Flight> result = service.filterFlights(filter);

    // Then
    assertEquals(expectedFlights, result);
    verify(snapshotStore).getSnapshot();
    verify(flightFiltering).filter(expectedFlights, filter);
  }

  @Test
  void getFlightDataStatusReturnsStatusFromStore() {
    // Given
    FlightDataStatus expectedStatus =
        new FlightDataStatus(
            true, Instant.parse("2026-11-17T12:00:00Z"), Instant.parse("2026-11-17T12:00:00Z"));

    when(snapshotStore.getStatus()).thenReturn(expectedStatus);

    // When
    FlightDataStatus actualStatus = service.getFlightDataStatus();

    // Then
    assertEquals(expectedStatus, actualStatus);
    verify(snapshotStore).getStatus();
  }

  @Test
  void flightRouteInfoReturnsRouteWhenProviderReturnsRoute() {
    // Given
    String callsign = "SIA304";
    FlightRoute route = createFlightRoute();
    when(flightRouteProvider.getRoute(callsign)).thenReturn(Optional.of(route));

    // When
    Optional<FlightRoute> result = service.flightRouteInfo(callsign);

    // Then
    assertTrue(result.isPresent());
    assertEquals(route, result.get());
    verify(flightRouteProvider).getRoute(callsign);
  }

  @Test
  void flightRouteInfoReturnsEmptyWhenProviderReturnsEmpty() {
    // Given
    String callsign = "UNKNOWN";
    when(flightRouteProvider.getRoute(callsign)).thenReturn(Optional.empty());

    // When
    Optional<FlightRoute> result = service.flightRouteInfo(callsign);

    // Then
    assertTrue(result.isEmpty());
    verify(flightRouteProvider).getRoute(callsign);
  }

  @ParameterizedTest(name = "[{index}] returns empty optional when callsign is: \"{0}\"")
  @NullAndEmptySource
  @ValueSource(strings = {"   "})
  void flightRouteInfoReturnsEmptyWhenCallsignIsInvalid(String callsign) {
    // When
    Optional<FlightRoute> result = service.flightRouteInfo(callsign);

    // Then
    assertTrue(result.isEmpty());
    verifyNoInteractions(flightRouteProvider);
  }

  @Test
  void flightRouteInfoReturnsEmptyWhenProviderThrowsException() {
    // Given
    String callsign = "SIA304";
    when(flightRouteProvider.getRoute(callsign))
        .thenThrow(new FlightDataProviderException("Provider unavailable"));

    // When
    Optional<FlightRoute> result = service.flightRouteInfo(callsign);

    // Then
    assertTrue(result.isEmpty());
    verify(flightRouteProvider).getRoute(callsign);
  }
}
