package com.mlbbgamingbuddies.backend.hero;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body for creating or editing a hero. {@code active} is optional (default true on create, unchanged on edit). */
public record HeroRequest(
		@NotBlank @Size(max = 100) String name,
		@NotNull RoleType roleType,
		@Size(max = 1024) @Pattern(regexp = "^https://\\S+$", message = "must be an https URL") String imageUrl,
		Boolean active) {
}
