package dk.livetracker.liveflighttracker.infrastructure.opensky.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record OpenSkyStatesResponse(long time, @JsonProperty("states") List<List<Object>> states) {
  public OpenSkyStatesResponse {
    states = immutableCopy(states);
  }

  @Override
  public List<List<Object>> states() {

    return immutableCopy(states);
  }

  private static List<List<Object>> immutableCopy(List<List<Object>> states) {
    if (states == null) {
      return null;
    }

    List<List<Object>> copiedStates = new ArrayList<>();

    for (List<Object> state : states) {
      copiedStates.add(state == null ? null : Collections.unmodifiableList(new ArrayList<>(state)));
    }

    return Collections.unmodifiableList(copiedStates);
  }
}
