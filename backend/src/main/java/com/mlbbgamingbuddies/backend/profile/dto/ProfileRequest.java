package com.mlbbgamingbuddies.backend.profile.dto;

import java.util.List;

import com.mlbbgamingbuddies.backend.profile.ValidWhatsApp;
import com.mlbbgamingbuddies.backend.profile.domain.ContactVisibility;
import com.mlbbgamingbuddies.backend.profile.domain.GameRole;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code PUT /api/players/me}: a full replacement. {@code zonePublic} and {@code contactVisibility} are optional;
 * when omitted they default to {@code true} / {@code LOGGED_IN} on create and stay unchanged on update.
 */
public record ProfileRequest(
		@NotBlank @Size(max = 32) @Pattern(regexp = "^[^\\p{Cntrl}]*$", message = "must not contain control characters") String ign,
		@NotNull @Pattern(regexp = "^\\d{5,12}$", message = "must be 5-12 digits") String mlbbUserId,
		@NotNull @Pattern(regexp = "^\\d{3,6}$", message = "must be 3-6 digits") String zoneId,
		Boolean zonePublic,
		@NotNull GameRole mainRole,
		GameRole secondaryRole,
		@NotNull @Valid RankValue highestRank,
		@NotNull @Valid RankValue currentRank,
		@NotNull @Size(min = 3, max = 5, message = "choose 3 to 5 favourite heroes") List<@NotNull Long> favouriteHeroIds,
		@Size(max = 500) String bio,
		@Size(max = 300) @Pattern(regexp = "^$|^https://(www\\.|m\\.|web\\.|mbasic\\.)?(facebook\\.com|fb\\.com|fb\\.me)(/\\S*)?$",
				flags = Pattern.Flag.CASE_INSENSITIVE, message = "must be an https link to facebook.com") String facebookUrl,
		@Size(max = 30) @ValidWhatsApp String whatsapp,
		ContactVisibility contactVisibility) {
}
