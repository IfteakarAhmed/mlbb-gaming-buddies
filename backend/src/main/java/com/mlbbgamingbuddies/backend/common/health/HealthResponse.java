package com.mlbbgamingbuddies.backend.common.health;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

public record HealthResponse(
		@Schema(requiredMode = Schema.RequiredMode.REQUIRED) String status,
		@Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant time) {
}
