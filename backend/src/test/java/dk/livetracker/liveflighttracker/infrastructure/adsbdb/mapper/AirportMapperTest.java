package dk.livetracker.liveflighttracker.infrastructure.adsbdb.mapper;

import static org.junit.jupiter.api.Assertions.*;
import static testutil.AdsbdbTestFactory.createOrigin;

import dk.livetracker.liveflighttracker.domain.Airport;
import dk.livetracker.liveflighttracker.infrastructure.adsbdb.dto.AdsbdbCallsignResponse;
import org.junit.jupiter.api.Test;

class AirportMapperTest {

  private final AirportMapper airportMapper = new AirportMapper();

  @Test
  void toDomainMapsAllFieldsCorrectly() {
    // Given
    var apiAirport = createOrigin();

    // When
    Airport result = airportMapper.toDomain(apiAirport);

    // Then
    assertNotNull(result);
    assertEquals("Singapore Changi Airport", result.name());
    assertEquals("Singapore", result.municipality());
    assertEquals("Singapore", result.country());
    assertEquals(1.35019, result.latitude());
    assertEquals(103.994, result.longitude());
    assertEquals("123", result.icaoCode());
  }

  @Test
  void toDomainReturnsNullWhenInputIsNull() {
    // Given
    AdsbdbCallsignResponse.Airport apiAirport = null;

    // When
    Airport result = airportMapper.toDomain(apiAirport);

    // Then
    assertNull(result);
  }
}
