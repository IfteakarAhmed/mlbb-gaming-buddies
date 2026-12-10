package com.mlbbgamingbuddies.backend.profile;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.mlbbgamingbuddies.backend.hero.Hero;
import com.mlbbgamingbuddies.backend.hero.HeroRepository;
import com.mlbbgamingbuddies.backend.profile.domain.ChangeField;
import com.mlbbgamingbuddies.backend.profile.domain.ContactVisibility;
import com.mlbbgamingbuddies.backend.profile.domain.PlayerProfile;
import com.mlbbgamingbuddies.backend.profile.domain.ProfileChange;
import com.mlbbgamingbuddies.backend.profile.dto.PlayerResponse;
import com.mlbbgamingbuddies.backend.profile.dto.ProfileRequest;

@Service
public class PlayerProfileService {

	private static final int MAX_PAGE_SIZE = 100;
	private static final String UNIQUE_ID_ZONE = "ux_player_profiles_mlbb_id_zone";

	private final PlayerProfileRepository profiles;
	private final ProfileChangeRepository changes;
	private final HeroRepository heroes;
	private final PlayerProfileMapper mapper;
	private final Clock clock;

	public PlayerProfileService(PlayerProfileRepository profiles, ProfileChangeRepository changes, HeroRepository heroes,
			PlayerProfileMapper mapper, Clock clock) {
		this.profiles = profiles;
		this.changes = changes;
		this.heroes = heroes;
		this.mapper = mapper;
		this.clock = clock;
	}

	/** The profile as the given viewer may see it. */
	@Transactional(readOnly = true)
	public PlayerResponse get(long userId, PlayerViewer viewer) {
		return mapper.toResponse(find(userId), viewer);
	}

	/** Creates the caller's profile or replaces the editable fields; sensitive edits are written to the history. */
	@Transactional
	public PlayerResponse upsertMine(long userId, ProfileRequest request) {
		if (request.currentRank().isAbove(request.highestRank())) {
			throw bad("Current rank cannot be higher than highest rank");
		}
		if (request.secondaryRole() != null && request.secondaryRole() == request.mainRole()) {
			throw bad("Secondary role must differ from the main role");
		}
		String whatsapp = PhoneNumbers.normalize(request.whatsapp()).orElse(null);
		if (whatsapp == null && request.whatsapp() != null && !request.whatsapp().isBlank()) {
			throw bad("Invalid WhatsApp number");
		}
		List<Hero> favourites = resolveHeroes(request.favouriteHeroIds());

		String ign = request.ign().trim();
		if (ign.isEmpty()) {
			throw bad("IGN must not be blank");
		}
		String mlbbUserId = request.mlbbUserId();
		String zoneId = request.zoneId();
		if (profiles.existsByMlbbUserIdAndZoneIdAndUserIdNot(mlbbUserId, zoneId, userId)) {
			throw idTaken();
		}

		Instant now = clock.instant();
		PlayerProfile profile = profiles.findById(userId).orElse(null);
		if (profile == null) {
			profile = new PlayerProfile(userId, now);
			profile.setZonePublic(request.zonePublic() == null || request.zonePublic());
			profile.setContactVisibility(request.contactVisibility() == null ? ContactVisibility.LOGGED_IN
					: request.contactVisibility());
		}
		else {
			recordChanges(profile, request, ign, now);
			if (request.zonePublic() != null) {
				profile.setZonePublic(request.zonePublic());
			}
			if (request.contactVisibility() != null) {
				profile.setContactVisibility(request.contactVisibility());
			}
		}
		profile.apply(ign, mlbbUserId, zoneId, request.mainRole(), request.secondaryRole(),
				request.highestRank().tier(), request.highestRank().stars(), request.currentRank().tier(),
				request.currentRank().stars(), blankToNull(request.bio()), blankToNull(request.facebookUrl()), whatsapp, now);
		profile.replaceFavouriteHeroes(favourites);
		try {
			profiles.saveAndFlush(profile);
		}
		catch (DataIntegrityViolationException e) {
			// Two players claiming the same (user id, zone) at the same moment: the database constraint decides.
			if (e.getMessage() != null && e.getMessage().contains(UNIQUE_ID_ZONE)) {
				throw idTaken();
			}
			throw e;
		}
		return mapper.toResponse(profile, PlayerViewer.of(PlayerViewer.Kind.SELF));
	}

	@Transactional
	public PlayerResponse setAvatar(long userId, String avatarUrl) {
		PlayerProfile profile = find(userId);
		profile.setAvatarUrl(avatarUrl, clock.instant());
		return mapper.toResponse(profile, PlayerViewer.of(PlayerViewer.Kind.SELF));
	}

	/** Fails with 404 when the user has no profile yet. */
	@Transactional(readOnly = true)
	public void requireProfile(long userId) {
		find(userId);
	}

	@Transactional(readOnly = true)
	public Page<ProfileChange> history(long userId, int page, int size) {
		find(userId);
		int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
		return changes.findByProfileUserIdOrderByChangedAtDescIdDesc(userId, PageRequest.of(Math.max(page, 0), safeSize));
	}

	private void recordChanges(PlayerProfile old, ProfileRequest req, String newIgn, Instant now) {
		List<ProfileChange> rows = new ArrayList<>();
		addIfChanged(rows, old, ChangeField.IGN, old.getIgn(), newIgn, now);
		addIfChanged(rows, old, ChangeField.MLBB_USER_ID, old.getMlbbUserId(), req.mlbbUserId(), now);
		addIfChanged(rows, old, ChangeField.ZONE_ID, old.getZoneId(), req.zoneId(), now);
		addIfChanged(rows, old, ChangeField.HIGHEST_RANK, old.getHighestRankTier() + " " + old.getHighestRankStars(),
				req.highestRank().asText(), now);
		addIfChanged(rows, old, ChangeField.CURRENT_RANK, old.getCurrentRankTier() + " " + old.getCurrentRankStars(),
				req.currentRank().asText(), now);
		changes.saveAll(rows);
	}

	private static void addIfChanged(List<ProfileChange> rows, PlayerProfile p, ChangeField field, String before,
			String after, Instant now) {
		if (!Objects.equals(before, after)) {
			rows.add(new ProfileChange(p.getUserId(), field, before, after, now));
		}
	}

	/** Favourites must be distinct, exist and be active; the request order is kept. */
	private List<Hero> resolveHeroes(List<Long> ids) {
		if (new HashSet<>(ids).size() != ids.size()) {
			throw bad("Favourite heroes must be different from each other");
		}
		Map<Long, Hero> byId = heroes.findAllById(ids).stream().collect(Collectors.toMap(Hero::getId, Function.identity()));
		List<Hero> ordered = new ArrayList<>();
		for (Long id : ids) {
			Hero hero = byId.get(id);
			if (hero == null || !hero.isActive()) {
				throw bad("Unknown or inactive hero: " + id);
			}
			ordered.add(hero);
		}
		return ordered;
	}

	private PlayerProfile find(long userId) {
		return profiles.findById(userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Player profile not found"));
	}

	private static ResponseStatusException bad(String message) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
	}

	private static ResponseStatusException idTaken() {
		return new ResponseStatusException(HttpStatus.CONFLICT, "This MLBB User ID and Zone ID already belong to another player");
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s.trim();
	}

}
