import Map from "ol/Map";
import View from "ol/View";
import TileLayer from "ol/layer/Tile";
import VectorLayer from "ol/layer/Vector";
import OSM from "ol/source/OSM";
import VectorSource from "ol/source/Vector";
import Feature from "ol/Feature";
import Point from "ol/geom/Point";
import { fromLonLat } from "ol/proj";
import { Icon, Style, Circle, Fill, Stroke } from "ol/style";
import LineString from "ol/geom/LineString";
import airplaneSvg from "../assets/airplane.svg?raw";
import Attribution from "ol/control/Attribution";
import { getAltitudeColor, headingToRadians } from "./flightStyle.js";

let flightSource;
let routeSource;
let map;

let activeRoute = null;
let highlightedIds = null;
let filteredIds = null;
let previousView = null;

const MAP_CENTER = [10.5, 56.0];
const MAP_INITIAL_ZOOM = 6;
const SEARCH_ZOOM = 9;

const AIRCRAFT_ICON_SCALE = 0.7;
const AIRCRAFT_ICON_ANCHOR = [0.5, 0.5];

function createFlightFeature(flight) {
  const feature = new Feature({
    geometry: new Point(fromLonLat([flight.longitude, flight.latitude])),
  });

  feature.setId(flight.icao24);
  feature.set("flight", flight);
  feature.setStyle(getFeatureStyle(flight));

  return feature;
}
function createAirportFeature(airport) {
  const feature = new Feature({
    geometry: new Point(fromLonLat([airport.longitude, airport.latitude])),
  });
  feature.setId(airport.icaoCode);
  feature.set("airport", airport);
  feature.setStyle(getAirportFeatureStyle(airport));
  return feature;
}
function createRouteFeature(origin, flight, destination) {
  const feature = new Feature({
    geometry: new LineString([
      fromLonLat([origin.longitude, origin.latitude]),
      fromLonLat([flight.longitude, flight.latitude]),
      fromLonLat([destination.longitude, destination.latitude]),
    ]),
  });
  feature.set("isFlightRoute", true);
  feature.setStyle(getRouteFeatureStyle());

  return feature;
}

export function createFlightMap(flights) {
  const features = flights.map(createFlightFeature);

  flightSource = new VectorSource({
    features,
  });
  routeSource = new VectorSource();

  const routeLayer = new VectorLayer({
    source: routeSource,
  });

  const flightLayer = new VectorLayer({
    source: flightSource,
  });

  map = new Map({
    target: "flight-map",
    controls: [
      new Attribution({
        className: "ol-attribution custom-attribution",
      }),
    ],
    layers: [
      new TileLayer({
        source: new OSM(),
      }),
      flightLayer,
      routeLayer,
    ],
    view: new View({
      center: fromLonLat(MAP_CENTER),
      zoom: MAP_INITIAL_ZOOM,
    }),
  });

  if (import.meta.env.MODE === "test") {
    window.__OL_MAP__ = map;
    window.__OL_FROM_LON_LAT__ = fromLonLat;
  }

  // OpenLayers handles map clicks.
  map.on("singleclick", async (event) => {
    const features = await flightLayer.getFeatures(event.pixel);
    const feature = features[0];

    window.dispatchEvent(
      new CustomEvent("asset-clicked", {
        detail: feature ? feature.get("flight") : null,
      }),
    );
  });

  return map;
}

export function updateFlights(flights) {
  if (!flightSource) {
    return;
  }

  if (!Array.isArray(flights)) {
    throw new TypeError("Flights must be an array");
  }

  const newFeatures = [];
  const currentIds = new Set();

  flights.forEach((flight) => {
    const existingFeature = flightSource.getFeatureById(flight.icao24);

    currentIds.add(flight.icao24);

    if (existingFeature) {
      const newCoordinates = fromLonLat([flight.longitude, flight.latitude]);

      const geometry = existingFeature.getGeometry();
      const previousCoordinates = geometry.getCoordinates();

      if (
        previousCoordinates[0] !== newCoordinates[0] ||
        previousCoordinates[1] !== newCoordinates[1]
      ) {
        geometry.setCoordinates(newCoordinates);
      }

      existingFeature.set("flight", flight);
      existingFeature.setStyle(getFeatureStyle(flight));
    } else {
      newFeatures.push(createFlightFeature(flight));
    }
  });

  if (newFeatures.length > 0) {
    flightSource.addFeatures(newFeatures);
  }

  const removedFeatures = flightSource
    .getFeatures()
    .filter((feature) => !currentIds.has(feature.getId()));

  if (removedFeatures.length > 0) {
    flightSource.removeFeatures(removedFeatures);
  }

  // Reapply search highlighting after updating the flight data.
  applyVisibilityRules();
  updateActiveRoute(flights);
}

export function highlightFlights(icao24s) {
  if (!map || !flightSource) {
    return;
  }

  // Save the current map view only when entering search mode.
  if (highlightedIds === null) {
    const view = map.getView();

    previousView = {
      center: view.getCenter(),
      zoom: view.getZoom(),
    };
  }

  highlightedIds = new Set(icao24s);
  applyVisibilityRules();
}

export function clearFlightHighlights() {
  if (!map || !flightSource) {
    return;
  }

  highlightedIds = null;
  applyVisibilityRules();

  if (previousView) {
    const view = map.getView();

    view.animate({
      center: previousView.center,
      zoom: previousView.zoom,
      duration: 500,
    });

    previousView = null;
  }
}

export function zoomToFlight(flight) {
  if (!map || !flight || flight.longitude == null || flight.latitude == null) {
    return;
  }

  map.getView().animate({
    center: fromLonLat([flight.longitude, flight.latitude]),
    zoom: Math.max(map.getView().getZoom(), SEARCH_ZOOM),
    duration: 500,
  });
}

export function showFlightRoute(route, flight) {
  if (!route?.origin || !route?.destination) {
    routeSource.clear();
    return;
  }
  if (!flight || flight.longitude == null || flight.latitude == null) {
    routeSource.clear();
    return;
  }
  activeRoute = {
    origin: route.origin,
    destination: route.destination,
    icao24: flight.icao24,
  };

  const originFeature = createAirportFeature(route.origin);
  const destinationFeature = createAirportFeature(route.destination);
  const routeFeature = createRouteFeature(
    route.origin,
    flight,
    route.destination,
  );

  routeSource.clear();
  routeSource.addFeatures([originFeature, destinationFeature, routeFeature]);

  const extent = routeSource.getExtent();
  map.getView().fit(extent, {
    padding: [60, 60, 60, 60],
    duration: 500,
    maxZoom: 8,
  });
}

function applyVisibilityRules() {
  if (!flightSource) {
    return;
  }

  flightSource.getFeatures().forEach((feature) => {
    const flight = feature.get("flight");

    const matchesSearch =
      highlightedIds === null || highlightedIds.has(flight.icao24);

    const matchesFilters =
      filteredIds === null || filteredIds.has(flight.icao24);

    const isVisible = matchesSearch && matchesFilters;

    const opacity = isVisible ? 1 : 0;

    feature.setStyle(getFeatureStyle(flight, opacity));
  });
}
export function filterFlights(icao24s) {
  if (!flightSource) {
    return;
  }

  filteredIds = new Set(icao24s);
  applyVisibilityRules();
}

function updateActiveRoute(flights) {
  if (!activeRoute || !routeSource) {
    return;
  }

  const flight = flights.find((flight) => flight.icao24 === activeRoute.icao24);

  if (!flight) {
    routeSource.clear();
    activeRoute = null;
    return;
  }

  const routeFeature = routeSource
    .getFeatures()
    .find((feature) => feature.get("isFlightRoute"));

  if (!routeFeature) {
    return;
  }

  routeFeature
    .getGeometry()
    .setCoordinates([
      fromLonLat([activeRoute.origin.longitude, activeRoute.origin.latitude]),
      fromLonLat([flight.longitude, flight.latitude]),
      fromLonLat([
        activeRoute.destination.longitude,
        activeRoute.destination.latitude,
      ]),
    ]);
}

export function clearFlightFilters() {
  if (!flightSource) {
    return;
  }

  filteredIds = null;
  applyVisibilityRules();
}

function getFeatureStyle(flight, opacity = 1) {
  const color = getAltitudeColor(flight);
  const coloredSvg = airplaneSvg.replace("#0d6efd", color);
  const svgUrl = `data:image/svg+xml,${encodeURIComponent(coloredSvg)}`;

  return new Style({
    image: new Icon({
      src: svgUrl,
      anchor: AIRCRAFT_ICON_ANCHOR,
      rotation: headingToRadians(flight.heading),
      scale: AIRCRAFT_ICON_SCALE,
      opacity,
    }),
  });
}
function getAirportFeatureStyle() {
  return new Style({
    image: new Circle({
      radius: 7,
      fill: new Fill({
        color: "rgba(13, 110, 253, 0.75)",
      }),
      stroke: new Stroke({
        color: "rgba(255, 255, 255, 0.85)",
        width: 2,
      }),
    }),
  });
}
function getRouteFeatureStyle() {
  return new Style({
    stroke: new Stroke({
      color: "#0d6efd",
      width: 3,
    }),
  });
}
