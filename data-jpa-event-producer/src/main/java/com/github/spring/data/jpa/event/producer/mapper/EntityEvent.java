package com.github.spring.data.jpa.event.producer.mapper;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import lombok.Value;

@Value
public class EntityEvent<E> {
  Action action;
  E entity;
  Instant timestamp;

  @JsonCreator
  public EntityEvent(
      @JsonProperty("action") Action action,
      @JsonProperty("entity") E entity,
      @JsonProperty("timestamp") Instant timestamp) {
    this.action = action;
    this.entity = entity;
    this.timestamp = timestamp;
  }

  public static enum Action {
    CREATED,
    UPDATED,
    DELETED
  }
}
