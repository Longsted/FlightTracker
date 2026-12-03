const DEFAULT_POLL_INTERVAL_MS = 90_000;
export default class FlightDashboardService {
  constructor(flightApi, flightMap) {
    this.flightApi = flightApi;
    this.flightMap = flightMap;
    this.filterAbortController = null;
    this.pollInterval = null;
    this.visibilityHandler = null;
  }

  startAutoRefresh(onRefresh, intervalMs = DEFAULT_POLL_INTERVAL_MS) {
    this.stopAutoRefresh();

    const startTimer = () => {
      clearInterval(this.pollInterval);
      this.pollInterval = setInterval(() => {
        if (!document.hidden) {
          onRefresh();
        }
      }, intervalMs);
    };

    this.visibilityHandler = () => {
      if (document.hidden) {
        clearInterval(this.pollInterval);
        this.pollInterval = null;
      } else {
        onRefresh();
        startTimer();
      }
    };

    document.addEventListener("visibilitychange", this.visibilityHandler);

    if (!document.hidden) {
      startTimer();
    }
  }

  stopAutoRefresh() {
    if (this.pollInterval) {
      clearInterval(this.pollInterval);
      this.pollInterval = null;
    }
    if (this.visibilityHandler) {
      document.removeEventListener("visibilitychange", this.visibilityHandler);
      this.visibilityHandler = null;
    }
  }

  async refreshFlights(selectedFlight, mapInitialized) {
    const flights = await this.flightApi.getFlights();

    let flightStatus = null;

    if (!mapInitialized) {
      this.flightMap.createFlightMap(flights);
      mapInitialized = true;
    } else {
      this.flightMap.updateFlights(flights);
    }
    try {
      flightStatus = await this.flightApi.getFlightStatus();
    } catch (error) {
      console.warn("Failed to retrieve flight data status", error);
    }

    if (selectedFlight) {
      selectedFlight =
        flights.find((flight) => flight.icao24 === selectedFlight.icao24) ??
        null;
    }

    let statusMessage;

    if (flightStatus && !flightStatus.available) {
      if (flightStatus.lastSuccessfulUpdate) {
        statusMessage =
          "Unable to retrieve latest flight data. Showing previous data.";
      } else {
        statusMessage = "Flight data is currently unavailable";
      }
    } else if (flights.length === 0) {
      statusMessage = "No flights currently available";
    } else {
      statusMessage = `Showing ${flights.length} flights`;
    }

    return {
      flights,
      selectedFlight,
      mapInitialized,
      statusMessage,
    };
  }

  async refreshFlightsWithRetry(selectedFlight, mapInitialized) {
    const retryDelays = [5000, 10000, 15000, 20000, 30000];

    for (let attempt = 0; attempt <= retryDelays.length; attempt++) {
      try {
        return await this.refreshFlights(selectedFlight, mapInitialized);
      } catch (error) {
        if (attempt === retryDelays.length) {
          throw error;
        }

        console.warn(
          `Flight data request failed. Retrying in ${retryDelays[attempt] / 1000} seconds.`,
          error,
        );

        await new Promise((resolve) =>
          setTimeout(resolve, retryDelays[attempt]),
        );
      }
    }
  }

  async searchFlights(query) {
    const results = await this.flightApi.searchFlights(query);

    this.flightMap.highlightFlights(results.map((flight) => flight.icao24));

    return results;
  }

  async filterFlights(rawFilters) {
    this.filterAbortController?.abort();

    const controller = new AbortController();
    this.filterAbortController = controller;

    const normalizedFilters = {
      ...rawFilters,
      ...(typeof rawFilters.onGround === "string" &&
        rawFilters.onGround !== "" && {
          onGround: rawFilters.onGround === "true",
        }),
    };

    try {
      const results = await this.flightApi.filterFlights(
        normalizedFilters,
        controller.signal,
      );

      if (this.filterAbortController !== controller) {
        return null;
      }

      const flightIds = results.map((flight) => flight.icao24);
      this.flightMap.filterFlights(flightIds);
      return results;
    } catch (error) {
      if (error.name === "AbortError") {
        return null;
      }

      throw error;
    } finally {
      if (this.filterAbortController === controller) {
        this.filterAbortController = null;
      }
    }
  }

  async getFlightRoute(callsign) {
    return this.flightApi.getFlightRoute(callsign);
  }

  clearFilters() {
    this.filterAbortController?.abort();
    this.filterAbortController = null;

    this.flightMap.clearFlightFilters();
  }

  clearSearch() {
    this.filterAbortController?.abort();
    this.filterAbortController = null;
    this.flightMap.clearFlightHighlights();
  }

  async selectFlight(flight) {
    this.flightMap.showFlightRoute(null);
    try {
      const route = await this.getFlightRoute(flight.callsign);
      if (route === null) {
        this.flightMap.zoomToFlight(flight);
      } else {
        this.flightMap.showFlightRoute(route, flight);
      }
    } catch (error) {
      console.warn("could not access external data source", error);
      this.flightMap.zoomToFlight(flight);
    }
  }

  clearSelectedFlight() {
    this.flightMap.showFlightRoute(null);
  }

  getAvailableCountries(flights) {
    return [
      ...new Set(
        flights
          .map((flight) => flight.originCountry)
          .filter((country) => country),
      ),
    ].sort();
  }
}
