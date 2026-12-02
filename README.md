# Live Flight Tracker

Live Flight Tracker is a web application for visualizing current flight positions on an interactive map using data from the [OpenSky Network](https://opensky-network.org/).

The application consists of a Java Spring Boot backend and a JavaScript frontend. It retrieves flight data from the OpenSky Network API, processes and stores flight information, and presents it through an interactive map-based interface.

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
- Bootstrap provides UI components and styling.
- The frontend communicates with the backend through its REST API.

## System architecture
The diagram below shows the main runtime components and the two external data providers.
 The E2E providers are test-only implementations of the same application interfaces.
```mermaid
 flowchart LR
     subgraph Frontend[Frontend - JavaScript / Alpine.js / Vite]
         Dashboard[Flight dashboard]
         DashboardService[Flight dashboard service]
         FlightApi[Flight API module]
         Map[OpenLayers map]
         Dashboard --> DashboardService
         DashboardService --> FlightApi
         DashboardService --> Map
     end

     subgraph Backend[Backend - Spring Boot]
         Controller[FlightController<br/>REST API]
         Service[FlightService]
         Filtering[FlightFiltering]
         Store[InMemoryFlightDataStore]
         Scheduler[FlightRefreshScheduler]
         FlightProvider[FlightDataProvider]
         RouteProvider[FlightRouteProvider]

         Controller --> Service
         Service --> Filtering
         Service --> Store
         Service --> FlightProvider
         Service --> RouteProvider
         Scheduler --> Service
     end


     OpenSkyProvider[OpenSkyFlightDataProvider]
     OpenSkyClient[OpenSkyClient]
     OpenSky[(OpenSky Network API)]
     AdsbdbProvider[AdsbdbFlightRouteProvider]
     AdsbdbClient[AdsbdbClient]
     Adsbdb[(ADSBDB API)]

     FlightProvider -. implemented by .-> OpenSkyProvider
     OpenSkyProvider --> OpenSkyClient --> OpenSky
     RouteProvider -. implemented by .-> AdsbdbProvider
     AdsbdbProvider --> AdsbdbClient --> Adsbdb

     FlightApi -->|HTTP /api/flights| Controller

     subgraph E2ETests[Backend test source set - infrastructure/testing]
         E2EConfig["E2ETestConfiguration<br/>e2e profile"]
         SimFlight[SimulatedFlightDataProvider]
         SimRoute[SimulatedAdsbdbFlightRouteProvider]
         E2EConfig -. component scans .-> SimFlight
         E2EConfig -. component scans .-> SimRoute
     end
     SimFlight -. alternative implementation .-> FlightProvider
     SimRoute -. alternative implementation .-> RouteProvider
```

## System seqeuence diagram: selecting a flight
```mermaid
sequenceDiagram
    actor User
    participant System as Live Flight Tracker

    User->>System: Open the application
    System-->>User: Display current flights on the map
    User->>System: Select a flight marker
    System-->>User: Display selected flight details
    alt Route information is available
        System-->>User: Display origin, destination and flight route
    else No route information is available or request fails
        System-->>User: Zoom to the selected aircraft
    end
```

## Flight data update sequence
The backend retrieves flight data when the application becomes ready
 and then at the configured refresh interval. The provider isolates the
  application from the external OpenSky API. Successfully retrieved
   flights replace the in-memory snapshot; if a refresh fails,
    the previous snapshot is retained.
```mermaid
sequenceDiagram
    participant Scheduler as FlightRefreshScheduler
    participant Service as FlightService
    participant Provider as OpenSkyFlightDataProvider
    participant Client as OpenSkyClient
    participant API as OpenSky Network API
    participant Store as FlightDataStore

    Scheduler->>Service: refreshFlights()
    Service->>Provider: getCurrentFlights()
    Provider->>Client: getCurrentStates()
    Client->>API: Request current state vectors
    API-->>Client: State vector response
    Client-->>Provider: OpenSky response
    Provider->>Provider: Decode and map state vectors

    alt Refresh succeeds
        Provider-->>Service: List of Flight objects
        Service->>Store: updateSnapshot(flights)
        Service->>Store: recordRefreshSuccess()
        Service-->>Scheduler: Refresh completed
    else Refresh fails
        Provider-->>Service: Throw runtime exception
        Service->>Store: recordRefreshFailure()
        Service-->>Scheduler: Rethrow exception
        Scheduler->>Scheduler: Log error and keep previous snapshot
    end
```
## Flight route retrieval sequence
When a user selects a flight marker, the frontend requests route information using
 the selected flight's callsign. The backend delegates the lookup through
  FlightRouteProvider. In the normal runtime profile this is implemented by
  AdsbdbFlightRouteProvider; under the e2e profile, the simulated provider is used instead.
```mermaid
sequenceDiagram
    actor User
    participant Dashboard as flightDashboard
    participant DashboardService as FlightDashboardService
    participant FlightApi as flightApi
    participant Controller as FlightController
    participant Service as FlightService
    participant Provider as AdsbdbFlightRouteProvider
    participant Client as AdsbdbClient
    participant ADSBDB as ADSBDB API
    participant Map as flightMap

    User->>Dashboard: Select flight marker
    Dashboard->>Dashboard: Handle asset-clicked event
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
        DashboardService->>Map: showFlightRoute(route, flight)
    else Route information is unavailable
        Controller-->>FlightApi: HTTP 204 No Content
        FlightApi-->>DashboardService: null
        DashboardService->>Map: zoomToFlight(flight)
    else Route request fails
        FlightApi-->>DashboardService: Throw HTTP/network error
        DashboardService->>Map: zoomToFlight(flight)
    end

    Map-->>User: Display route or selected aircraft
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
| Frontend testing | Vitest, Playwright |
| Frontend quality | ESLint, Prettier |
| CI/CD | GitHub Actions, Docker, GitHub Container Registry |

## Project structure

```text
flightTracker/
├── .github/
│   └── workflows/
│       ├── ci.yml
│       └── cd.yml
├── backend/
│   ├── src/
│   │   ├── main/
│   │   └── test/
│   ├── build.gradle
│   └── Dockerfile
├── frontend/
│   ├── src/
│   ├── test/
│   │   ├── unit/
│   │   ├── integration/
│   │   └── e2e/
│   ├── package.json
│   └── Dockerfile
└── docker-compose.yml
```

## Requirements

- Java 21
- Node.js 22
- npm

An OpenSky Network account and API credentials are required for retrieving live flight data.

## Getting started

Clone the repository:

```bash
git clone <repository-url>
cd flightTracker
```

### Backend

The backend uses the following environment variables for OpenSky authentication:

```text
OPENSKY_CLIENT_ID
OPENSKY_CLIENT_SECRET
```

Set these variables in your environment before starting the application.

On Windows PowerShell:

```powershell
$env:OPENSKY_CLIENT_ID="your-client-id"
$env:OPENSKY_CLIENT_SECRET="your-client-secret"
```

Build and run the backend:

```powershell
cd backend
.\gradlew.bat clean build
.\gradlew.bat bootRun
```

The backend runs on port `8080` by default.

### Frontend

Open a separate terminal:

```bash
cd frontend
npm ci
npm run dev
```

Vite starts the frontend development server and displays the local URL in the terminal.

## Testing

The project contains automated tests across the backend and frontend.

### Backend tests

Run the complete backend build and quality checks:

```powershell
cd backend
.\gradlew.bat clean build
```

Run additional static analysis and generate a coverage report:

```powershell
.\gradlew.bat check spotbugsMain jacocoTestReport
```

### Frontend tests

Install dependencies:

```bash
cd frontend
npm ci
```

Run unit tests with Vitest:

```bash
npm run test:unit
```

Run integration tests with Playwright:

```bash
npm run test:e2e -- --project=integration
```

Run end-to-end tests:

```bash
npm run test:e2e -- --project=e2e
```

Run all frontend tests:

```bash
npm test
```

### Code quality

Backend:

```powershell
cd backend
.\gradlew.bat check
```

Frontend:

```bash
cd frontend
npm run lint
npm run format:check
npm run build
```

## CI/CD

The project uses GitHub Actions for continuous integration and delivery.

### Continuous Integration

The CI pipeline runs automatically on pushes and pull requests targeting the `main` branch.

It includes:

- Workflow linting with actionlint.
- Backend build, tests and static analysis.
- JaCoCo test coverage reporting.
- Frontend formatting and ESLint checks.
- Frontend unit and integration tests.
- Frontend production build.
- Dedicated end-to-end tests against the backend.
- Docker image builds and vulnerability scanning.

### Continuous Delivery

The CD workflow can be triggered manually through GitHub Actions.

It deploys the backend and frontend Docker images to Render using a specified commit SHA.

Container images are published to GitHub Container Registry (GHCR) when changes are pushed to `main`.

