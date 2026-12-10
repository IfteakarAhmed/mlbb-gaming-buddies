package com.mlbbgamingbuddies.backend.profile.dto;

import jakarta.validation.constraints.Positive;

/** Sent after the browser finished the signed Cloudinary upload; {@code version} comes from Cloudinary's response. */
public record AvatarConfirmRequest(@Positive long version) {
}
