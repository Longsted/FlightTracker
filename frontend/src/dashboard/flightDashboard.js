import * as flightMap from "../map/flightMap.js";
import * as flightApi from "./flightApi.js";
import FlightDashboardService from "./flightDashboardService.js";
import leftPanelHtml from "../partials/left-panel.html?raw";
import rightPanelHtml from "../partials/right-panel.html?raw";
import detailsPanelHtml from "../partials/details-panel.html?raw";

export default () => {
  const dashboardService = new FlightDashboardService(flightApi, flightMap);

  return {
    leftPanelHtml,
    rightPanelHtml,
    detailsPanelHtml,

    statusMessage: "Retrieving flight data",
    selectedFlight: null,
    mapInitialized: false,
    flightPanelOpen: true,
    leftPanelOpen: true,
    rightPanelOpen: true,

    // Flight data and search
    flights: [],
    searchQuery: "",
    searchResults: [],
    searchPerformed: false,

    // Flight filters
    originCountry: "",
    minAltitude: "",
    maxAltitude: "",
    minVelocity: "",
    maxVelocity: "",
    onGround: "",
    visibleAreaOnly: false,
    filteredFlights: [],
    filtersApplied: false,
    filterTimeout: null,
    isRefreshing: false,

    get displayedFlights() {
      if (this.searchPerformed) {
        return this.searchResults;
      }
      if (this.filtersApplied) {
        return this.filteredFlights;
      }
      return this.flights;
    },

    get availableCountries() {
      return dashboardService.getAvailableCountries(this.flights);
    },

    get currentFilters() {
      return {
        originCountry: this.originCountry,
        minAltitude: this.minAltitude,
        maxAltitude: this.maxAltitude,
        minVelocity: this.minVelocity,
        maxVelocity: this.maxVelocity,
        onGround: this.onGround,
          visibleAreaOnly: this.visibleAreaOnly,
      };
    },

    async init() {
        this.assetClickHandler = (event) => {
            if (event.detail) {
                this.selectFlight(event.detail);
            } else {
                this.clearSelectedFlight();
            }
            this.flightPanelOpen = true;
        };

      window.addEventListener("asset-clicked", this.assetClickHandler)

      console.info("Flight dashboard initialized");
      dashboardService.startAutoRefresh(() => this.refreshFlights());
      await this.refreshFlights();
    },
      destroy() {
          window.removeEventListener("asset-clicked", this.assetClickHandler);
          clearTimeout(this.filterTimeout);
          dashboardService.stopAutoRefresh();
      },

    async refreshFlights() {
      if (this.isRefreshing) {
        return;
      }
      this.isRefreshing = true;
      console.groupCollapsed("refreshing flight data");
      try {
        const result = await dashboardService.refreshFlightsWithRetry(
          this.selectedFlight,
          this.mapInitialized,
        );

        this.flights = result.flights;
        this.selectedFlight = result.selectedFlight;
        this.mapInitialized = result.mapInitialized;
        this.statusMessage = result.statusMessage;

        console.debug(`Received ${this.flights.length} flights`);
        console.debug("Flight data successfully updated");
      } catch (error) {
        console.groupCollapsed("flight data refresh failed");
        console.error("Failed to retrieve flights", error);
        console.groupEnd();
        this.statusMessage =
          this.flights.length > 0
            ? "Unable to retrieve latest flight data. Showing previous data."
            : "Flight data is currently unavailable";
      } finally {
        this.isRefreshing = false;
        console.groupEnd();
      }
    },

    async searchFlights() {
      const query = this.searchQuery.trim();

      if (!query) {
        this.clearSearch();
        return;
      }

      try {
        this.searchResults = await dashboardService.searchFlights(query);
        this.searchPerformed = true;
        console.groupCollapsed(`Flight search: "${query}"`);
        console.debug(`Found ${this.searchResults.length} matching flights`);
        console.groupEnd();
      } catch (error) {
        console.groupCollapsed(`Flight search failed: "${query}"`);
        console.error("Failed to search flights", error);
        console.groupEnd();
      }
    },

    clearSearch() {
      this.searchQuery = "";
      this.searchResults = [];
      this.searchPerformed = false;

      dashboardService.clearSearch();
    },

    async selectFlight(flight) {
      console.info(
        `Selected flight: ${flight?.callsign?.trim() || flight?.icao24}`,
        flight,
      );
      this.selectedFlight = flight;
      this.flightPanelOpen = true;

      await dashboardService.selectFlight(flight);
    },

    clearSelectedFlight() {
      this.selectedFlight = null;
      dashboardService.clearSelectedFlight();
    },

    scheduleFilterUpdate() {
      clearTimeout(this.filterTimeout);

      this.filterTimeout = setTimeout(() => {
        void this.applyFilters();
      }, 300);
    },

    async applyFilters() {
      clearTimeout(this.filterTimeout);
      this.filterTimeout = null;
      try {
        const results = await dashboardService.filterFlights(
          this.currentFilters,
        );

        if (results !== null) {
          this.filteredFlights = results;
          this.filtersApplied = true;
        }
      } catch (error) {
        console.error("Failed to filter flights", error);
      }
    },

    clearFilters() {
      this.originCountry = "";
      this.minAltitude = "";
      this.maxAltitude = "";
      this.minVelocity = "";
      this.maxVelocity = "";
      this.onGround = "";

      this.visibleAreaOnly = false;
      this.filteredFlights = [];
      this.filtersApplied = false;

      dashboardService.clearFilters();
    },
  };
};
