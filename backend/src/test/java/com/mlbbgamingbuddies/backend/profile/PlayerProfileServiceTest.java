package com.mlbbgamingbuddies.backend.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.mlbbgamingbuddies.backend.hero.Hero;
import com.mlbbgamingbuddies.backend.hero.HeroRepository;
import com.mlbbgamingbuddies.backend.hero.RoleType;
import com.mlbbgamingbuddies.backend.profile.PlayerViewer.Kind;
import com.mlbbgamingbuddies.backend.profile.domain.ChangeField;
import com.mlbbgamingbuddies.backend.profile.domain.ContactVisibility;
import com.mlbbgamingbuddies.backend.profile.domain.GameRole;
import com.mlbbgamingbuddies.backend.profile.domain.PlayerProfile;
import com.mlbbgamingbuddies.backend.profile.domain.ProfileChange;
import com.mlbbgamingbuddies.backend.profile.domain.RankTier;
import com.mlbbgamingbuddies.backend.profile.dto.PlayerResponse;
import com.mlbbgamingbuddies.backend.profile.dto.ProfileRequest;
import com.mlbbgamingbuddies.backend.profile.dto.RankValue;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PlayerProfileServiceTest {

	private static final Instant NOW = Instant.parse("2026-12-10T10:00:00Z");

	@Mock
	PlayerProfileRepository profiles;
	@Mock
	ProfileChangeRepository changes;
	@Mock
	HeroRepository heroes;
	@Captor
	ArgumentCaptor<List<ProfileChange>> saved;

	PlayerProfileService service;

	@BeforeEach
	void setUp() {
		service = new PlayerProfileService(profiles, changes, heroes, new PlayerProfileMapper(),
				Clock.fixed(NOW, ZoneOffset.UTC));
		when(heroes.findAllById(any())).thenAnswer(inv -> {
			Iterable<Long> ids = inv.getArgument(0);
			List<Hero> found = new java.util.ArrayList<>();
			// Return in a scrambled order to prove the service keeps the request order.
			for (Long id : ids) {
				found.add(0, ProfileFixtures.hero(id, "Hero " + id));
			}
			return found;
		});
		when(profiles.existsByMlbbUserIdAndZoneIdAndUserIdNot(anyString(), anyString(), anyLong())).thenReturn(false);
		when(profiles.findById(7L)).thenReturn(Optional.empty());
	}

	private static ResponseStatusException status(Throwable t, HttpStatus expected) {
		assertThat(t).isInstanceOf(ResponseStatusException.class);
		ResponseStatusException e = (ResponseStatusException) t;
		assertThat(e.getStatusCode().value()).isEqualTo(expected.value());
		return e;
	}

	private void existing() {
		PlayerProfile existing = ProfileFixtures.profile(7, ContactVisibility.PUBLIC, false);
		when(profiles.findById(7L)).thenReturn(Optional.of(existing));
	}

	// ---- create ----

	@Test
	void createUsesSafeDefaultsAndWritesNoHistory() {
		PlayerResponse response = service.upsertMine(7, ProfileFixtures.request());

		ArgumentCaptor<PlayerProfile> profile = ArgumentCaptor.forClass(PlayerProfile.class);
		verify(profiles).saveAndFlush(profile.capture());
		assertThat(profile.getValue().getContactVisibility()).isEqualTo(ContactVisibility.LOGGED_IN);
		assertThat(profile.getValue().isZonePublic()).isTrue();
		verify(changes, never()).saveAll(anyIterable());
		assertThat(response.userId()).isEqualTo(7);
		// The owner always sees their own contacts.
		assertThat(response.contacts()).isNotNull();
	}

	@Test
	void createKeepsFavouriteHeroOrder() {
		ProfileRequest request = new ProfileRequest("Ace", "12345678", "2001", null, GameRole.GOLD, null,
				new RankValue(RankTier.MYTHIC, 1), new RankValue(RankTier.MYTHIC, 1), List.of(30L, 10L, 20L), null, null, null,
				null);

		PlayerResponse response = service.upsertMine(7, request);

		assertThat(response.favouriteHeroes()).extracting(PlayerResponse.FavouriteHero::id).containsExactly(30L, 10L, 20L);
	}

	@Test
	void createHonoursExplicitPrivacySettings() {
		ProfileRequest request = new ProfileRequest("Ace", "12345678", "2001", false, GameRole.GOLD, null,
				new RankValue(RankTier.MYTHIC, 1), new RankValue(RankTier.MYTHIC, 1), List.of(1L, 2L, 3L), null, null, null,
				ContactVisibility.TEAM_AND_ADMIN);

		service.upsertMine(7, request);

		ArgumentCaptor<PlayerProfile> profile = ArgumentCaptor.forClass(PlayerProfile.class);
		verify(profiles).saveAndFlush(profile.capture());
		assertThat(profile.getValue().isZonePublic()).isFalse();
		assertThat(profile.getValue().getContactVisibility()).isEqualTo(ContactVisibility.TEAM_AND_ADMIN);
	}

	@Test
	void textIsTrimmedAndBlankOptionalFieldsBecomeNull() {
		ProfileRequest request = new ProfileRequest("  Ace  ", "12345678", "2001", null, GameRole.GOLD, null,
				new RankValue(RankTier.MYTHIC, 1), new RankValue(RankTier.MYTHIC, 1), List.of(1L, 2L, 3L), "   ", "", " ", null);

		service.upsertMine(7, request);

		ArgumentCaptor<PlayerProfile> profile = ArgumentCaptor.forClass(PlayerProfile.class);
		verify(profiles).saveAndFlush(profile.capture());
		assertThat(profile.getValue().getIgn()).isEqualTo("Ace");
		assertThat(profile.getValue().getBio()).isNull();
		assertThat(profile.getValue().getFacebookUrl()).isNull();
		assertThat(profile.getValue().getWhatsapp()).isNull();
	}

	@Test
	void bangladeshiWhatsappIsStoredInInternationalForm() {
		ProfileRequest request = new ProfileRequest("Ace", "12345678", "2001", null, GameRole.GOLD, null,
				new RankValue(RankTier.MYTHIC, 1), new RankValue(RankTier.MYTHIC, 1), List.of(1L, 2L, 3L), null, null,
				"017-1234 5678", null);

		PlayerResponse response = service.upsertMine(7, request);

		assertThat(response.contacts().whatsapp()).isEqualTo("+8801712345678");
		assertThat(response.contacts().whatsappUrl()).isEqualTo("https://wa.me/8801712345678");
	}

	// ---- update + history ----

	@Test
	void updateWithNothingSensitiveChangedWritesNoHistory() {
		existing();

		service.upsertMine(7, ProfileFixtures.request());

		verify(changes).saveAll(saved.capture());
		assertThat(saved.getValue()).isEmpty();
	}

	@Test
	void changingIgnIdZoneAndBothRanksWritesOneRowEach() {
		existing();
		ProfileRequest request = ProfileFixtures.request("NewName", "99999999", "3002", new RankValue(RankTier.MYTHICAL_GLORY, 52),
				new RankValue(RankTier.MYTHICAL_HONOR, 30));

		service.upsertMine(7, request);

		verify(changes).saveAll(saved.capture());
		assertThat(saved.getValue()).extracting(ProfileChange::getField, ProfileChange::getOldValue, ProfileChange::getNewValue)
				.containsExactlyInAnyOrder(
						org.assertj.core.groups.Tuple.tuple(ChangeField.IGN, "Ace", "NewName"),
						org.assertj.core.groups.Tuple.tuple(ChangeField.MLBB_USER_ID, "12345678", "99999999"),
						org.assertj.core.groups.Tuple.tuple(ChangeField.ZONE_ID, "2001", "3002"),
						org.assertj.core.groups.Tuple.tuple(ChangeField.HIGHEST_RANK, "MYTHIC 30", "MYTHICAL_GLORY 52"),
						org.assertj.core.groups.Tuple.tuple(ChangeField.CURRENT_RANK, "LEGEND 2", "MYTHICAL_HONOR 30"));
		assertThat(saved.getValue()).allSatisfy(c -> {
			assertThat(c.getProfileUserId()).isEqualTo(7L);
			assertThat(c.getChangedAt()).isEqualTo(NOW);
		});
	}

	@Test
	void changingOnlyTheBioOrContactsWritesNoHistory() {
		existing();
		ProfileRequest request = new ProfileRequest("Ace", "12345678", "2001", null, GameRole.EXP, null,
				new RankValue(RankTier.MYTHIC, 30), new RankValue(RankTier.LEGEND, 2), List.of(1L, 2L, 3L), "new bio",
				"https://facebook.com/other", "+14155552671", null);

		service.upsertMine(7, request);

		verify(changes).saveAll(saved.capture());
		assertThat(saved.getValue()).isEmpty();
	}

	@Test
	void updateWithoutPrivacyFieldsKeepsTheExistingSettings() {
		existing(); // contactVisibility PUBLIC, zonePublic false

		service.upsertMine(7, ProfileFixtures.request());

		ArgumentCaptor<PlayerProfile> profile = ArgumentCaptor.forClass(PlayerProfile.class);
		verify(profiles).saveAndFlush(profile.capture());
		assertThat(profile.getValue().getContactVisibility()).isEqualTo(ContactVisibility.PUBLIC);
		assertThat(profile.getValue().isZonePublic()).isFalse();
	}

	@Test
	void updateAppliesExplicitPrivacyFields() {
		existing();
		ProfileRequest request = new ProfileRequest("Ace", "12345678", "2001", true, GameRole.GOLD, GameRole.MID,
				new RankValue(RankTier.MYTHIC, 30), new RankValue(RankTier.LEGEND, 2), List.of(1L, 2L, 3L), null, null, null,
				ContactVisibility.TEAM_AND_ADMIN);

		service.upsertMine(7, request);

		ArgumentCaptor<PlayerProfile> profile = ArgumentCaptor.forClass(PlayerProfile.class);
		verify(profiles).saveAndFlush(profile.capture());
		assertThat(profile.getValue().getContactVisibility()).isEqualTo(ContactVisibility.TEAM_AND_ADMIN);
		assertThat(profile.getValue().isZonePublic()).isTrue();
	}

	// ---- rules ----

	@Test
	void currentRankAboveHighestIsRejected() {
		ProfileRequest request = ProfileFixtures.request("Ace", "12345678", "2001", new RankValue(RankTier.LEGEND, 2),
				new RankValue(RankTier.MYTHIC, 1));

		assertThatThrownBy(() -> service.upsertMine(7, request)).satisfies(t -> status(t, HttpStatus.BAD_REQUEST));
		verify(profiles, never()).saveAndFlush(any());
	}

	@Test
	void sameTierMoreStarsCurrentIsAboveHighest() {
		ProfileRequest request = ProfileFixtures.request("Ace", "12345678", "2001", new RankValue(RankTier.MYTHIC, 10),
				new RankValue(RankTier.MYTHIC, 11));

		assertThatThrownBy(() -> service.upsertMine(7, request)).satisfies(t -> status(t, HttpStatus.BAD_REQUEST));
	}

	@Test
	void currentRankEqualToHighestIsFine() {
		ProfileRequest request = ProfileFixtures.request("Ace", "12345678", "2001", new RankValue(RankTier.MYTHIC, 10),
				new RankValue(RankTier.MYTHIC, 10));

		assertThat(service.upsertMine(7, request).userId()).isEqualTo(7);
	}

	@Test
	void secondaryRoleMustDifferFromMain() {
		ProfileRequest request = new ProfileRequest("Ace", "12345678", "2001", null, GameRole.GOLD, GameRole.GOLD,
				new RankValue(RankTier.MYTHIC, 1), new RankValue(RankTier.MYTHIC, 1), List.of(1L, 2L, 3L), null, null, null, null);

		assertThatThrownBy(() -> service.upsertMine(7, request)).satisfies(t -> status(t, HttpStatus.BAD_REQUEST));
	}

	@Test
	void duplicateFavouriteHeroesAreRejected() {
		ProfileRequest request = new ProfileRequest("Ace", "12345678", "2001", null, GameRole.GOLD, null,
				new RankValue(RankTier.MYTHIC, 1), new RankValue(RankTier.MYTHIC, 1), List.of(1L, 2L, 2L), null, null, null, null);

		assertThatThrownBy(() -> service.upsertMine(7, request)).satisfies(t -> status(t, HttpStatus.BAD_REQUEST));
	}

	@Test
	void unknownHeroIsRejected() {
		org.mockito.Mockito.doReturn(List.of(ProfileFixtures.hero(1, "A"), ProfileFixtures.hero(2, "B"))).when(heroes).findAllById(any());

		assertThatThrownBy(() -> service.upsertMine(7, ProfileFixtures.request())).satisfies(t -> status(t, HttpStatus.BAD_REQUEST));
	}

	@Test
	void inactiveHeroIsRejected() {
		Hero retired = new Hero("Retired", RoleType.MAGE, null, false, NOW);
		org.springframework.test.util.ReflectionTestUtils.setField(retired, "id", 3L);
		org.mockito.Mockito.doReturn(List.of(ProfileFixtures.hero(1, "A"), ProfileFixtures.hero(2, "B"), retired)).when(heroes).findAllById(any());

		assertThatThrownBy(() -> service.upsertMine(7, ProfileFixtures.request())).satisfies(t -> status(t, HttpStatus.BAD_REQUEST));
	}

	// ---- uniqueness ----

	@Test
	void idAndZoneOwnedByAnotherPlayerIsAConflict() {
		when(profiles.existsByMlbbUserIdAndZoneIdAndUserIdNot("12345678", "2001", 7L)).thenReturn(true);

		assertThatThrownBy(() -> service.upsertMine(7, ProfileFixtures.request())).satisfies(t -> status(t, HttpStatus.CONFLICT));
		verify(profiles, never()).saveAndFlush(any());
	}

	@Test
	void aRaceLostToTheDatabaseConstraintIsAlsoAConflict() {
		when(profiles.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException(
				"duplicate key value violates unique constraint \"ux_player_profiles_mlbb_id_zone\""));

		assertThatThrownBy(() -> service.upsertMine(7, ProfileFixtures.request())).satisfies(t -> status(t, HttpStatus.CONFLICT));
	}

	@Test
	void otherIntegrityErrorsAreNotDisguisedAsConflicts() {
		when(profiles.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("some other constraint"));

		assertThatThrownBy(() -> service.upsertMine(7, ProfileFixtures.request()))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	// ---- reads ----

	@Test
	void getOfUnknownPlayerIs404() {
		assertThatThrownBy(() -> service.get(404, PlayerViewer.of(Kind.ANONYMOUS))).satisfies(t -> status(t, HttpStatus.NOT_FOUND));
	}

	@Test
	void historyOfUnknownPlayerIs404() {
		assertThatThrownBy(() -> service.history(404, 0, 20)).satisfies(t -> status(t, HttpStatus.NOT_FOUND));
	}

	@Test
	void historyPageSizeIsCapped() {
		existing();
		when(changes.findByProfileUserIdOrderByChangedAtDescIdDesc(anyLong(), any()))
				.thenReturn(org.springframework.data.domain.Page.empty());

		service.history(7, -3, 100000);

		ArgumentCaptor<org.springframework.data.domain.Pageable> pageable = ArgumentCaptor
				.forClass(org.springframework.data.domain.Pageable.class);
		verify(changes).findByProfileUserIdOrderByChangedAtDescIdDesc(anyLong(), pageable.capture());
		assertThat(pageable.getValue().getPageSize()).isEqualTo(100);
		assertThat(pageable.getValue().getPageNumber()).isZero();
	}

	@Test
	void setAvatarStoresTheUrl() {
		existing();

		PlayerResponse response = service.setAvatar(7, "https://res.cloudinary.com/demo/avatar.png");

		assertThat(response.avatarUrl()).isEqualTo("https://res.cloudinary.com/demo/avatar.png");
	}

}
