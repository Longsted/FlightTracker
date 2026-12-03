import airplaneSvg from "../assets/airplane.svg?raw";
import { Icon, Style, Circle, Fill, Stroke } from "ol/style";

const DEGREES_IN_HALF_CIRCLE = 180;
const GROUND_FLIGHT_COLOR = "blue";
const UNKNOWN_ALTITUDE_COLOR = "grey";
const ALTITUDE_COLOR_STOPS = [
  { altitude: 0, color: [34, 197, 94] },
  { altitude: 3000, color: [234, 179, 8] },
  { altitude: 6000, color: [249, 115, 22] },
  { altitude: 12000, color: [239, 68, 68] },
];

export function headingToRadians(heading) {
  const degrees = heading ?? 0;
  return (degrees * Math.PI) / DEGREES_IN_HALF_CIRCLE;
}

export function getAltitudeColor(flight) {
  if (flight.onGround) {
    return GROUND_FLIGHT_COLOR;
  }

  const altitude = flight.barometricAltitude;
  if (altitude == null) {
    return UNKNOWN_ALTITUDE_COLOR;
  }

  const lowestStop = ALTITUDE_COLOR_STOPS[0];
  if (altitude <= lowestStop.altitude) {
    return formatRgb(lowestStop.color);
  }
  const highestStop = ALTITUDE_COLOR_STOPS[ALTITUDE_COLOR_STOPS.length - 1];
  if (altitude >= highestStop.altitude) {
    return formatRgb(highestStop.color);
  }

  for (let i = 0; i < ALTITUDE_COLOR_STOPS.length - 1; i++) {
    const lower = ALTITUDE_COLOR_STOPS[i];
    const upper = ALTITUDE_COLOR_STOPS[i + 1];

    if (altitude >= lower.altitude && altitude < upper.altitude) {
      const factor =
        (altitude - lower.altitude) / (upper.altitude - lower.altitude);
      const interpolated = interpolateRgbColor(
        lower.color,
        upper.color,
        factor,
      );
      return formatRgb(interpolated);
    }
  }

  return UNKNOWN_ALTITUDE_COLOR;
}
function interpolateRgbColor(lowerColor, upperColor, factor) {
  return lowerColor.map((value, index) =>
    Math.round(value + (upperColor[index] - value) * factor),
  );
}
function formatRgb(rgb) {
  return `rgb(${rgb.join(", ")})`;
}
const AIRCRAFT_ICON_SCALE = 0.7;
const AIRCRAFT_ICON_ANCHOR = [0.5, 0.5];

const DEFAULT_PRIMARY_COLOR = "#0d6efd";
const AIRPORT_MARKER_RADIUS = 7;
const AIRPORT_FILL_COLOR = "rgba(13, 110, 253, 0.75)";
const AIRPORT_STROKE_COLOR = "rgba(255, 255, 255, 0.85)";
const AIRPORT_STROKE_WIDTH = 2;
const ROUTE_STROKE_WIDTH = 3;
const coloredSvgCache = new Map();

export function getFlightFeatureStyle(flight, opacity = 1) {
  const color = getAltitudeColor(flight);
  const svgUrl = getColoredSvgUrl(color);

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
export function getAirportFeatureStyle() {
  return new Style({
    image: new Circle({
      radius: AIRPORT_MARKER_RADIUS,
      fill: new Fill({ color: AIRPORT_FILL_COLOR }),
      stroke: new Stroke({
        color: AIRPORT_STROKE_COLOR,
        width: AIRPORT_STROKE_WIDTH,
      }),
    }),
  });
}
export function getRouteFeatureStyle() {
  return new Style({
    stroke: new Stroke({
      color: DEFAULT_PRIMARY_COLOR,
      width: ROUTE_STROKE_WIDTH,
    }),
  });
}
function getColoredSvgUrl(color) {
  const roundedColor = Array.isArray(color)
    ? formatRgb(roundRgbColor(color))
    : color;

  let svgUrl = coloredSvgCache.get(roundedColor);

  if (svgUrl === undefined) {
    const coloredSvg = airplaneSvg.replace(DEFAULT_PRIMARY_COLOR, roundedColor);

    svgUrl = `data:image/svg+xml,${encodeURIComponent(coloredSvg)}`;
    coloredSvgCache.set(roundedColor, svgUrl);
  }

  return svgUrl;
}
function roundRgbColor(color) {
  return color.map((value) => Math.min(255, Math.round(value / 50) * 50));
}
