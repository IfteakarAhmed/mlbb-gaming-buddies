package com.mlbbgamingbuddies.backend.profile;

import java.time.Instant;
import java.util.List;

import org.springframework.test.util.ReflectionTestUtils;

import com.mlbbgamingbuddies.backend.hero.Hero;
import com.mlbbgamingbuddies.backend.hero.RoleType;
import com.mlbbgamingbuddies.backend.profile.domain.ContactVisibility;
import com.mlbbgamingbuddies.backend.profile.domain.GameRole;
import com.mlbbgamingbuddies.backend.profile.domain.PlayerProfile;
import com.mlbbgamingbuddies.backend.profile.domain.RankTier;
import com.mlbbgamingbuddies.backend.profile.dto.ProfileRequest;
import com.mlbbgamingbuddies.backend.profile.dto.RankValue;

/** Shared builders for profile tests. */
final class ProfileFixtures {

	static final String FACEBOOK = "https://facebook.com/secret.player";
	static final String WHATSAPP = "+8801712345678";

	private ProfileFixtures() {
	}

	static Hero hero(long id, String name) {
		Hero hero = new Hero(name, RoleType.MAGE, "https://img.example.com/" + id + ".png", true, Instant.now());
		ReflectionTestUtils.setField(hero, "id", id);
		return hero;
	}

	static PlayerProfile profile(long userId, ContactVisibility visibility, boolean zonePublic) {
		PlayerProfile p = new PlayerProfile(userId, Instant.now());
		p.apply("Ace", "12345678", "2001", GameRole.GOLD, GameRole.MID, RankTier.MYTHIC, 30, RankTier.LEGEND, 2, "hi",
				FACEBOOK, WHATSAPP, Instant.now());
		p.setContactVisibility(visibility);
		p.setZonePublic(zonePublic);
		p.replaceFavouriteHeroes(List.of(hero(1, "Layla"), hero(2, "Nana"), hero(3, "Miya")));
		return p;
	}

	/** A valid request; tests tweak single fields through {@link #request(String, String, String, RankValue, RankValue)}. */
	static ProfileRequest request() {
		return request("Ace", "12345678", "2001", new RankValue(RankTier.MYTHIC, 30), new RankValue(RankTier.LEGEND, 2));
	}

	static ProfileRequest request(String ign, String mlbbUserId, String zoneId, RankValue highest, RankValue current) {
		return new ProfileRequest(ign, mlbbUserId, zoneId, null, GameRole.GOLD, GameRole.MID, highest, current,
				List.of(1L, 2L, 3L), "bio", FACEBOOK, WHATSAPP, null);
	}

}
