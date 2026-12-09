package com.mlbbgamingbuddies.backend.profile.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mlbbgamingbuddies.backend.hero.RoleType;
import com.mlbbgamingbuddies.backend.profile.domain.ContactVisibility;
import com.mlbbgamingbuddies.backend.profile.domain.GameRole;

/**
 * A player profile as seen by one specific viewer. Built only by {@code PlayerProfileMapper}, which leaves out
 * {@code zoneId} and {@code contacts} (null, and omitted from the JSON) when the viewer may not see them.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PlayerResponse(
		long userId,
		String ign,
		String mlbbUserId,
		String zoneId,
		String avatarUrl,
		GameRole mainRole,
		GameRole secondaryRole,
		RankValue highestRank,
		RankValue currentRank,
		List<FavouriteHero> favouriteHeroes,
		String bio,
		ContactVisibility contactVisibility,
		Contacts contacts) {

	public record FavouriteHero(long id, String name, RoleType roleType, String imageUrl) {
	}

	/** {@code whatsappUrl} is the {@code wa.me} deep link. Each part is null when the player did not set it. */
	public record Contacts(String facebookUrl, String whatsapp, String whatsappUrl) {
	}

}
