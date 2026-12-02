package testutil;

import dk.livetracker.liveflighttracker.infrastructure.adsbdb.dto.AdsbdbCallsignResponse;

public class AdsbdbTestFactory {

  public static AdsbdbCallsignResponse.Airport createOrigin() {
    return new AdsbdbCallsignResponse.Airport(
        "Singapore", 1.35019, 103.994, "Singapore", "Singapore Changi Airport", "123");
  }

  public static AdsbdbCallsignResponse.Airport createDestination() {
    return new AdsbdbCallsignResponse.Airport(
        "Belgium", 50.9014, 4.48444, "Brussels", "Brussels Airport", "456");
  }

  public static AdsbdbCallsignResponse.Airline createAirline() {
    return new AdsbdbCallsignResponse.Airline("Singapore Airlines");
  }

  public static AdsbdbCallsignResponse createFlightRouteResponse() {
    var flightRoute =
        new AdsbdbCallsignResponse.FlightRouteData(
            "SIA304", createAirline(), createOrigin(), createDestination());

    var responseData = new AdsbdbCallsignResponse.ResponseData(flightRoute);

    return new AdsbdbCallsignResponse(responseData);
  }
}
