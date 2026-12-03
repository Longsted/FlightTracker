package dk.livetracker.liveflighttracker.infrastructure.flightdatasnapshot;

import static org.junit.jupiter.api.Assertions.*;
import static testutil.FlightTestDataFactory.createFlight;

import dk.livetracker.liveflighttracker.application.dto.FlightDataSnapshot;
import dk.livetracker.liveflighttracker.domain.Flight;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InMemoryFlightDataStoreTest {

  private InMemoryFlightDataStore snapshotStore;

  @BeforeEach
  void setUp() {
    snapshotStore = new InMemoryFlightDataStore();
  }

  @Test
  void getStateReturnsInitialState() {
    // When
    FlightDataSnapshot state = snapshotStore.getState();

    // Then
    assertTrue(state.flights().isEmpty());
    assertFalse(state.status().available());
    assertNull(state.status().lastAttempt());
    assertNull(state.status().lastSuccessfulUpdate());
  }

  @Test
  void updateSnapshotStoresFlightsAndRecordsSuccess() {
    // Given
    List<Flight> flights = List.of(createFlight());

    // When
    snapshotStore.updateSnapshot(flights);

    // Then
    FlightDataSnapshot state = snapshotStore.getState();

    assertEquals(flights, state.flights());
    assertTrue(state.status().available());
    assertNotNull(state.status().lastAttempt());
    assertEquals(state.status().lastAttempt(), state.status().lastSuccessfulUpdate());
  }

  @Test
  void updateSnapshotStoresEmptyList() {
    // Given
    snapshotStore.updateSnapshot(List.of(createFlight()));

    // When
    snapshotStore.updateSnapshot(List.of());

    // Then
    assertTrue(snapshotStore.getState().flights().isEmpty());
    assertTrue(snapshotStore.getState().status().available());
  }

  @Test
  void updateSnapshotRejectsNullAndPreservesPreviousState() {
    // Given
    snapshotStore.updateSnapshot(List.of(createFlight()));
    FlightDataSnapshot previousState = snapshotStore.getState();

    // When & Then
    assertThrows(NullPointerException.class, () -> snapshotStore.updateSnapshot(null));

    assertEquals(previousState, snapshotStore.getState());
  }

  @Test
  void recordRefreshFailureUpdatesStatusAndPreservesFlights() {
    // Given
    List<Flight> flights = List.of(createFlight());
    snapshotStore.updateSnapshot(flights);
    Instant lastSuccessfulUpdate = snapshotStore.getState().status().lastSuccessfulUpdate();

    // When
    snapshotStore.recordRefreshFailure();

    // Then
    FlightDataSnapshot state = snapshotStore.getState();

    assertEquals(flights, state.flights());
    assertFalse(state.status().available());
    assertEquals(lastSuccessfulUpdate, state.status().lastSuccessfulUpdate());
    assertNotNull(state.status().lastAttempt());
  }

  @Test
  void snapshotFlightsAreImmutable() {
    // Given
    snapshotStore.updateSnapshot(List.of(createFlight()));

    // When & Then
    assertThrows(
        UnsupportedOperationException.class, () -> snapshotStore.getState().flights().clear());
  }
}
