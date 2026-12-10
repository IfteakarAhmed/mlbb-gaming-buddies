package com.mlbbgamingbuddies.backend.profile.dto;

import com.mlbbgamingbuddies.backend.profile.domain.RankTier;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** A rank: tier plus stars (stars keep counting up in the Mythical tiers, hence the wide range). */
public record RankValue(@NotNull RankTier tier, @Min(0) @Max(1000) int stars) {

	public boolean isAbove(RankValue other) {
		int byTier = tier.compareTo(other.tier);
		return byTier != 0 ? byTier > 0 : stars > other.stars;
	}

	/** Stored in {@code profile_changes}, e.g. {@code MYTHICAL_GLORY 52}. */
	public String asText() {
		return tier.name() + " " + stars;
	}

}
