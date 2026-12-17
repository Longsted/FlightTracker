# Live Flight Tracker

Live Flight Tracker is a web application for visualizing current flight positions on an interactive map using data from the [OpenSky Network](https://opensky-network.org/)
and [Adsbdb](https://www.adsbdb.com/).

The application consists of a Java Spring Boot backend and a JavaScript frontend. It retrieves flight data from the OpenSky Network API, processes and stores flight information, and presents it through an interactive map-based interface.

## Installation and Getting Started

### Prerequisites

To run the application locally, you need:

- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (includes Docker Compose).
- Java Development Kit (JDK) 21.
- Node.js 22 and npm.
- An internet connection to download dependencies and build the application.
- OpenSky Network API credentials.

### Configuration

Create a file named `.env` in the project root directory, next to `docker-compose.yml`.

Add the following variables:

```env
OPENSKY_CLIENT_ID=your_client_id
OPENSKY_CLIENT_SECRET=your_client_secret
```

Replace the placeholder values with your OpenSky Network credentials.

Docker Compose automatically reads the `.env` file and passes the values to the backend container as environment variables.

**Note:** The `.env` file contains credentials and should not be committed to Git.

### Build the frontend

Open a terminal in the project root directory and navigate to the frontend directory:

```bash
cd frontend
```

Install the frontend dependencies:

```bash
npm ci
```

Build the frontend:

```bash
npm run build
```

This generates the production files in the `dist/` directory, which are used by the Nginx Docker image.

### Build the backend

Navigate to the backend directory:

```bash
cd ../backend
```

Build the backend JAR using the Gradle Wrapper:

**Windows:**
```powershell
.\gradlew.bat clean bootJar
```

**Linux/macOS:**
```bash
./gradlew clean bootJar
```

This generates `build/libs/app.jar`, which is used by the backend Docker image.

### Start the application

Return to the project root directory:

```bash
cd ..
```

Build and start the containers:

```bash
docker compose up --build -d
```

Docker Compose builds the frontend and backend images and starts both services.

The first startup may take a little longer while Docker downloads the required images and dependencies.

### Access the application

Once the containers have started, the application is available at:

- **Frontend:** http://localhost
- **Backend health check:** http://localhost:8080/actuator/health

### Stop the application

To stop and remove the running containers:

```bash
docker compose down
```

The application can be started again using the start command above. The frontend and backend build steps only need to be repeated when their respective source code changes.

## Deploy link
backend container can take a while to start.
https://flighttracker-frontend-jnh7.onrender.com

## Features

- **Live flight visualization** – Displays aircraft positions on an interactive map.
- **Flight details** – Select individual aircraft to inspect their available flight information.
- **Search** – Search for flights using flight identifiers and callsigns.
- **Filtering** – Filter flights based on available flight data, including origin country, flight status and altitude.
- **Automatic updates** – Periodically retrieves updated flight data.
- **Flight data recovery** – Handles temporary API failures and preserves previously retrieved data when fresh data is unavailable.
- **Flight status information** – Communicates the availability and freshness of flight data.

## Architecture

The project is divided into two main applications:

### Backend

The backend is built with Java 21 and Spring Boot.

It follows a layered architecture that separates responsibilities:

- **Presentation layer** – REST controllers exposing the application API.
- **Application layer** – Business logic, services, filtering and application interfaces.
- **Domain layer** – Core flight domain model.
- **Infrastructure layer** – OpenSky API integration, data storage and scheduled data retrieval.

Flight data is retrieved from OpenSky and stored in memory for access by the application.

### Frontend

The frontend is built with JavaScript and Vite.

It is responsible for presenting flight data and handling user interaction:

- Alpine.js manages reactive UI state.
- OpenLayers handles the interactive map and flight visualization.
- The frontend communicates with the backend through its REST API.

## System Architecture

The diagram below shows the main runtime components and the two external data providers. The E2E providers are test-only implementations of the same application interfaces.

```mermaid
flowchart LR
    subgraph Frontend["Frontend - JavaScript / Alpine.js / Vite"]
        Dashboard["Flight dashboard"]
        DashboardService["Flight dashboard service"]
        FlightApi["Flight API module"]
        Map["OpenLayers map"]

        Dashboard --> DashboardService
        DashboardService --> FlightApi
        DashboardService --> Map
    end

    subgraph Backend["Backend - Spring Boot"]
        Controller["FlightController<br/>REST API"]
        Service["FlightService"]
        Filtering["FlightFiltering"]
        Store["InMemoryFlightDataStore"]
        Scheduler["FlightRefreshScheduler"]
        FlightProvider["FlightDataProvider"]
        RouteProvider["FlightRouteProvider"]

        Controller --> Service
        Service --> Filtering
        Service --> Store
        Service --> FlightProvider
        Service --> RouteProvider
        Scheduler --> Service
    end

    OpenSkyProvider["OpenSkyFlightDataProvider"]
    OpenSkyClient["OpenSkyClient"]
    OpenSky[("OpenSky Network API")]
    AdsbdbProvider["AdsbdbFlightRouteProvider"]
    AdsbdbClient["AdsbdbClient"]
    Adsbdb[("ADSBDB API")]

    FlightProvider -. implemented by .-> OpenSkyProvider
    OpenSkyProvider --> OpenSkyClient --> OpenSky
    RouteProvider -. implemented by .-> AdsbdbProvider
    AdsbdbProvider --> AdsbdbClient --> Adsbdb

    FlightApi -->|HTTP /api/flights| Controller

    subgraph E2ETests["Backend test source set - infrastructure/testing"]
        E2EConfig["E2ETestConfiguration<br/>e2e profile"]
        SimFlight["SimulatedFlightDataProvider"]
        SimRoute["SimulatedAdsbdbFlightRouteProvider"]

        E2EConfig -. component scans .-> SimFlight
        E2EConfig -. component scans .-> SimRoute
    end

    SimFlight -. alternative implementation .-> FlightProvider
    SimRoute -. alternative implementation .-> RouteProvider
```

## System Sequence Diagram: us25 - Display flight destination and route

```mermaid

sequenceDiagram
    actor User
    participant System as ":LiveFlightTracker"

    User->>System: 1: openApplication()
    System-->>User: 1.1: displayAvailableFlights(flights)

    User->>System: 2: selectFlight(flight)
    System-->>User: 2.1: displayFlightDetails(flight)

    System->>System: 2.2: retrieveFlightRoute(flight)

    alt Route information is available
        System-->>User: 2.2.1: displayFlightRoute(route)
    else Route information is unavailable or request fails
        System-->>User: 2.2.2: zoomToSelectedFlight(flight)
    end

```

## Flight Data Update Sequence

The backend retrieves flight data when the application becomes ready and then at the configured refresh interval. The provider isolates the application from the external OpenSky API. Successfully retrieved flights replace the in-memory snapshot; if a refresh fails, the previous snapshot is retained.

```mermaid

sequenceDiagram
    box "Live Flight Tracker"
        participant Scheduler as FlightRefreshScheduler
        participant Service as FlightService
        participant Provider as OpenSkyFlightDataProvider
        participant Client as OpenSkyClient
        participant Store as InMemoryFlightDataStore
    end

    box "External System"
        participant API as OpenSky Network API
    end

    Note over Scheduler: Initial refresh ved ApplicationReadyEvent<br/>og periodisk refresh hvert 90. sekund

    Scheduler->>Service: refreshFlights()
    Service->>Provider: getCurrentFlights()
    Note over Service,Provider: Service afhænger af FlightDataProvider-interfacet

    Provider->>Client: getCurrentStates()
    Client->>API: GET /api/states/all
    API-->>Client: OpenSkyStatesResponse
    Client-->>Provider: OpenSkyStatesResponse

    Provider->>Provider: Decode state vectors
    Note over Provider: Ugyldige state vectors springes over
    Provider->>Provider: Map til Flight-objekter
    Provider-->>Service: List<Flight>

    alt Refresh lykkes
        Service->>Store: updateSnapshot(flights)
        Note over Store: Nyt snapshot oprettes<br/>med flights og success-status
        Service-->>Scheduler: Return
        Scheduler->>Scheduler: Log success
    else RuntimeException under refresh
        Service->>Store: recordRefreshFailure()
        Note over Store: Beholder eksisterende flights<br/>og opdaterer failure-status
        Service-->>Scheduler: Rethrow exception
        Scheduler->>Scheduler: Catch exception og log error
    end

```

## Flight Route Retrieval Sequence

When a user selects a flight marker, the frontend requests route information using the selected flight's callsign. The backend delegates the lookup through FlightRouteProvider. In the normal runtime profile this is implemented by AdsbdbFlightRouteProvider; under the e2e profile, the simulated provider is used instead.

```mermaid
sequenceDiagram
    actor User
    participant Map as flightMap
    participant Dashboard as flightDashboard
    participant DashboardService as FlightDashboardService
    participant FlightApi as flightApi
    participant Controller as FlightController
    participant Service as FlightService
    participant Provider as AdsbdbFlightRouteProvider
    participant Client as AdsbdbClient
    participant ADSBDB as ADSBDB API

    User->>Map: Click flight marker
    Map->>Map: Handle singleclick event
    Map->>Map: Find clicked feature
    Map-->>Dashboard: Dispatch asset-clicked event
    Dashboard->>Dashboard: Handle asset-clicked event
    Dashboard->>Dashboard: selectFlight(flight)
    Dashboard->>DashboardService: selectFlight(flight)
    DashboardService->>Map: showFlightRoute(null)
    DashboardService->>FlightApi: flightRoute(callsign)
    FlightApi->>Controller: GET /api/flights/flightRoute?callsign=...
    Controller->>Service: flightRouteInfo(callsign)
    Service->>Provider: getRoute(callsign)
    Provider->>Client: getRouteInfo(callsign)
    Client->>ADSBDB: Request route information
    ADSBDB-->>Client: Route response
    Client-->>Provider: ADSBDB response
    Provider-->>Service: Optional FlightRoute
    Service-->>Controller: Optional FlightRoute

    alt Route information is available
        Controller-->>FlightApi: HTTP 200 with FlightRoute
        FlightApi-->>DashboardService: FlightRoute
        DashboardService->>Map: showFlightRoute(route)
    else Route information is unavailable
        Controller-->>FlightApi: HTTP 204 No Content
        FlightApi-->>DashboardService: null
        DashboardService->>Map: zoomToFlight(flight)
    else Route request fails
        FlightApi-->>DashboardService: Throw HTTP/network error
        DashboardService->>Map: zoomToFlight(flight)
    end
```

## Technologies

| Area | Technologies |
|---|---|
| Backend | Java 21, Spring Boot, Gradle |
| Frontend | JavaScript, Alpine.js, Vite |
| Mapping | OpenLayers, OpenStreetMap |
| Styling | Bootstrap |
| Backend testing | JUnit 5, Mockito |
| Backend quality | JaCoCo, Checkstyle, SpotBugs, Spotless |
| Front
