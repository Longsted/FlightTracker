import { test, expect } from "../fixtures/testFixtures.js";
import {
  createFlight,
  mockFlightApi,
  FLIGHT_ROUTE_RESPONSE,
} from "./helpers/integrationTestHelpers.js";

import {
  clickFlightPosition,
  getFlightRouteState,
} from "../helpers/mapHelpers.js";

import { flightDetail } from "../helpers/uiHelpers.js";

import { HTTP_STATUS } from "../helpers/testConstants.js";

// ========================================
// US - Flight route
// ========================================

test("displays flight route when route data is available", async ({ page }) => {
  const flight = createFlight({
    callsign: "SAS123",
    longitude: 10.5,
    latitude: 56.0,
  });

  await mockFlightApi(page, {
    flights: [flight],
    routeStatus: HTTP_STATUS.OK,
    route: FLIGHT_ROUTE_RESPONSE,
  });

  await page.goto("/");

  await clickFlightPosition(page, 10.5, 56.0);

  await expect(flightDetail(page, "callsign")).toHaveText("SAS123");

  await expect
    .poll(async () => (await getFlightRouteState(page)).coordinates)
    .not.toBeNull();

  const routeState = await getFlightRouteState(page);

  expect(routeState.featureCount).toBe(3);
  expect(routeState.airportCodes).toEqual(["EKCH", "EDDF"]);

  const expectedCoordinates = await page.evaluate(
    ({ flight, route }) => [
      window.__OL_FROM_LON_LAT__([
        route.origin.longitude,
        route.origin.latitude,
      ]),
      window.__OL_FROM_LON_LAT__([flight.longitude, flight.latitude]),
      window.__OL_FROM_LON_LAT__([
        route.destination.longitude,
        route.destination.latitude,
      ]),
    ],
    { flight, route: FLIGHT_ROUTE_RESPONSE },
  );

  expect(routeState.coordinates).toEqual(expectedCoordinates);
});

test("falls back to flight zoom when no route is available", async ({
  page,
}) => {
  const flight = createFlight({
    callsign: "SAS123",
    longitude: 10.5,
    latitude: 56.0,
  });

  await mockFlightApi(page, {
    flights: [flight],
    routeStatus: HTTP_STATUS.NO_CONTENT,
  });

  await page.goto("/");

  await clickFlightPosition(page, 10.5, 56.0);

  await expect(flightDetail(page, "callsign")).toHaveText("SAS123");

  await expect
    .poll(() => page.evaluate(() => window.__OL_MAP__.getView().getZoom()))
    .toBeGreaterThanOrEqual(9);

  const routeState = await getFlightRouteState(page);

  expect(routeState.featureCount).toBe(0);
  expect(routeState.coordinates).toBeNull();
});

test("falls back to flight zoom when route request fails", async ({ page }) => {
  const flight = createFlight({
    callsign: "SAS123",
    longitude: 10.5,
    latitude: 56.0,
  });

  await mockFlightApi(page, {
    flights: [flight],
    routeStatus: HTTP_STATUS.INTERNAL_SERVER_ERROR,
  });

  await page.goto("/");

  await clickFlightPosition(page, 10.5, 56.0);

  await expect(flightDetail(page, "callsign")).toHaveText("SAS123");

  await expect
    .poll(() => page.evaluate(() => window.__OL_MAP__.getView().getZoom()))
    .toBeGreaterThanOrEqual(9);

  const routeState = await getFlightRouteState(page);

  expect(routeState.featureCount).toBe(0);
  expect(routeState.coordinates).toBeNull();
});

test("updates flight position in the displayed route", async ({ page }) => {
  const initialFlight = createFlight({
    callsign: "SAS123",
    longitude: 10.5,
    latitude: 56.0,
  });

  const updatedFlight = createFlight({
    callsign: "SAS123",
    longitude: 13.0,
    latitude: 58.0,
  });

  await page.clock.install();

  const getRequestCount = await mockFlightApi(page, {
    snapshots: [[initialFlight], [updatedFlight]],
    routeStatus: HTTP_STATUS.OK,
    route: FLIGHT_ROUTE_RESPONSE,
  });

  await page.goto("/");

  await expect.poll(getRequestCount).toBe(1);

  await clickFlightPosition(page, 10.5, 56.0);

  await expect
    .poll(async () => (await getFlightRouteState(page)).coordinates)
    .not.toBeNull();

  const initialRoute = await getFlightRouteState(page);

  await page.clock.fastForward(120_000);

  await expect.poll(getRequestCount).toBe(2);

  const expectedMiddleCoordinate = await page.evaluate(
    (flight) => window.__OL_FROM_LON_LAT__([flight.longitude, flight.latitude]),
    updatedFlight,
  );

  await expect
    .poll(async () => {
      const routeState = await getFlightRouteState(page);
      return routeState.coordinates?.[1];
    })
    .toEqual(expectedMiddleCoordinate);

  const updatedRoute = await getFlightRouteState(page);

  expect(updatedRoute.featureCount).toBe(3);
  expect(updatedRoute.coordinates[0]).toEqual(initialRoute.coordinates[0]);
  expect(updatedRoute.coordinates[2]).toEqual(initialRoute.coordinates[2]);
});
