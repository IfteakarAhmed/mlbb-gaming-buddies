package com.mlbbgamingbuddies.backend.media.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/** What the browser is about to upload. Checked against the allowed types and size before anything is signed. */
public record AvatarSignatureRequest(@NotBlank String contentType, @Positive long sizeBytes) {
}
