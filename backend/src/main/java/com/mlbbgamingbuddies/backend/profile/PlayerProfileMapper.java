package com.mlbbgamingbuddies.backend.profile;

import java.util.List;

import org.springframework.stereotype.Component;

import com.mlbbgamingbuddies.backend.profile.domain.PlayerProfile;
import com.mlbbgamingbuddies.backend.profile.dto.PlayerResponse;
import com.mlbbgamingbuddies.backend.profile.dto.RankValue;

/**
 * The ONLY place where profile data is filtered by viewer. Anything private is left out here, so no controller or
 * frontend can leak it by accident. Rules:
 * <ul>
 * <li>contacts: PUBLIC = everyone; LOGGED_IN = any signed-in user; TEAM_AND_ADMIN = teammates, admins and the player</li>
 * <li>zone id: everyone when {@code zonePublic}, otherwise teammates, admins and the player</li>
 * </ul>
 */
@Component
public class PlayerProfileMapper {

	/** Needs the favourite heroes loaded (call inside a transaction). */
	public PlayerResponse toResponse(PlayerProfile p, PlayerViewer viewer) {
		List<PlayerResponse.FavouriteHero> heroes = p.getFavouriteHeroes().stream()
				.map(h -> new PlayerResponse.FavouriteHero(h.getId(), h.getName(), h.getRoleType(), h.getImageUrl()))
				.toList();
		return new PlayerResponse(
				p.getUserId(),
				p.getIgn(),
				p.getMlbbUserId(),
				canSeeZone(p, viewer) ? p.getZoneId() : null,
				p.getAvatarUrl(),
				p.getMainRole(),
				p.getSecondaryRole(),
				new RankValue(p.getHighestRankTier(), p.getHighestRankStars()),
				new RankValue(p.getCurrentRankTier(), p.getCurrentRankStars()),
				heroes,
				p.getBio(),
				p.getContactVisibility(),
				canSeeContacts(p, viewer) ? contacts(p) : null);
	}

	static boolean canSeeContacts(PlayerProfile p, PlayerViewer viewer) {
		return switch (p.getContactVisibility()) {
			case PUBLIC -> true;
			case LOGGED_IN -> viewer.isLoggedIn();
			case TEAM_AND_ADMIN -> viewer.isInnerCircle();
		};
	}

	static boolean canSeeZone(PlayerProfile p, PlayerViewer viewer) {
		return p.isZonePublic() || viewer.isInnerCircle();
	}

	private static PlayerResponse.Contacts contacts(PlayerProfile p) {
		String whatsapp = p.getWhatsapp();
		String link = whatsapp == null ? null : "https://wa.me/" + PhoneNumbers.digits(whatsapp);
		return new PlayerResponse.Contacts(p.getFacebookUrl(), whatsapp, link);
	}

}
