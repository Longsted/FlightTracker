package dk.livetracker.liveflighttracker.application.interfaces;

import dk.livetracker.liveflighttracker.application.dto.FlightDataSnapshot;
import dk.livetracker.liveflighttracker.domain.Flight;
import java.util.List;

/** Provides access to the latest snapshot of flight data and its retrieval status. */
public interface FlightDataStore {

  /**
   * Retrieves the latest stored flight snapshot, including its retrieval status.
   *
   * @return the latest flight data snapshot and its status
   */
  FlightDataSnapshot getState();

  /**
   * Replaces the currently stored snapshot and records a successful refresh.
   *
   * @param flights the new snapshot of flights
   */
  void updateSnapshot(List<Flight> flights);

  /** Records a failed flight data refresh while preserving the previous snapshot. */
  void recordRefreshFailure();
}
