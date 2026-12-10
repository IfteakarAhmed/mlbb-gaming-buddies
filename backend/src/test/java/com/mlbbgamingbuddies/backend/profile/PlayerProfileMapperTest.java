package com.mlbbgamingbuddies.backend.profile;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.mlbbgamingbuddies.backend.profile.PlayerViewer.Kind;
import com.mlbbgamingbuddies.backend.profile.domain.ContactVisibility;
import com.mlbbgamingbuddies.backend.profile.domain.PlayerProfile;
import com.mlbbgamingbuddies.backend.profile.dto.PlayerResponse;

import tools.jackson.databind.json.JsonMapper;

/** The visibility matrix: every viewer kind against every contact setting, and the zone toggle. */
class PlayerProfileMapperTest {

	private final PlayerProfileMapper mapper = new PlayerProfileMapper();
	private final JsonMapper json = JsonMapper.builder().build();

	static Stream<Arguments> contactMatrix() {
		return Stream.of(
				// viewer, PUBLIC, LOGGED_IN, TEAM_AND_ADMIN
				Arguments.of(Kind.ANONYMOUS, true, false, false),
				Arguments.of(Kind.LOGGED_IN, true, true, false),
				Arguments.of(Kind.TEAMMATE, true, true, true),
				Arguments.of(Kind.ADMIN, true, true, true),
				Arguments.of(Kind.SELF, true, true, true));
	}

	@ParameterizedTest(name = "{0} sees contacts: PUBLIC={1} LOGGED_IN={2} TEAM_AND_ADMIN={3}")
	@MethodSource("contactMatrix")
	void contactsFollowTheVisibilityMatrix(Kind viewer, boolean publicSetting, boolean loggedInSetting, boolean teamSetting) {
		assertContacts(viewer, ContactVisibility.PUBLIC, publicSetting);
		assertContacts(viewer, ContactVisibility.LOGGED_IN, loggedInSetting);
		assertContacts(viewer, ContactVisibility.TEAM_AND_ADMIN, teamSetting);
	}

	private void assertContacts(Kind viewer, ContactVisibility setting, boolean expectedVisible) {
		PlayerProfile profile = ProfileFixtures.profile(10, setting, true);

		PlayerResponse response = mapper.toResponse(profile, PlayerViewer.of(viewer));
		String body = json.writeValueAsString(response);

		String label = viewer + " / " + setting;
		if (expectedVisible) {
			assertThat(response.contacts()).as(label).isNotNull();
			assertThat(response.contacts().facebookUrl()).as(label).isEqualTo(ProfileFixtures.FACEBOOK);
			assertThat(response.contacts().whatsapp()).as(label).isEqualTo(ProfileFixtures.WHATSAPP);
			assertThat(response.contacts().whatsappUrl()).as(label).isEqualTo("https://wa.me/8801712345678");
		}
		else {
			assertThat(response.contacts()).as(label).isNull();
			// Not just null in the object: nothing about the contacts may appear in the serialized JSON.
			assertThat(body).as(label).doesNotContain("contacts").doesNotContain("secret.player")
					.doesNotContain("facebook").doesNotContain("8801712345678").doesNotContain("wa.me");
		}
	}

	@ParameterizedTest(name = "{0}: zone public sees={1}, zone private sees={2}")
	@MethodSource("zoneMatrix")
	void zoneIdFollowsTheToggle(Kind viewer, boolean seesWhenPublic, boolean seesWhenPrivate) {
		PlayerResponse open = mapper.toResponse(ProfileFixtures.profile(10, ContactVisibility.PUBLIC, true), PlayerViewer.of(viewer));
		PlayerResponse hidden = mapper.toResponse(ProfileFixtures.profile(10, ContactVisibility.PUBLIC, false), PlayerViewer.of(viewer));

		assertThat(open.zoneId() != null).isEqualTo(seesWhenPublic);
		assertThat(hidden.zoneId() != null).isEqualTo(seesWhenPrivate);
		if (hidden.zoneId() == null) {
			assertThat(json.writeValueAsString(hidden)).doesNotContain("zoneId").doesNotContain("2001");
		}
	}

	static Stream<Arguments> zoneMatrix() {
		return Stream.of(
				Arguments.of(Kind.ANONYMOUS, true, false),
				Arguments.of(Kind.LOGGED_IN, true, false),
				Arguments.of(Kind.TEAMMATE, true, true),
				Arguments.of(Kind.ADMIN, true, true),
				Arguments.of(Kind.SELF, true, true));
	}

	@Test
	void publicFieldsAreAlwaysVisible() {
		PlayerResponse response = mapper.toResponse(ProfileFixtures.profile(10, ContactVisibility.TEAM_AND_ADMIN, false),
				PlayerViewer.of(Kind.ANONYMOUS));

		assertThat(response.userId()).isEqualTo(10);
		assertThat(response.ign()).isEqualTo("Ace");
		assertThat(response.mlbbUserId()).isEqualTo("12345678");
		assertThat(response.favouriteHeroes()).extracting(PlayerResponse.FavouriteHero::name)
				.containsExactly("Layla", "Nana", "Miya");
		assertThat(response.highestRank().asText()).isEqualTo("MYTHIC 30");
	}

	@Test
	void profileWithoutContactDetailsStillGivesAnEmptyContactsObjectToThoseAllowed() {
		PlayerProfile p = ProfileFixtures.profile(10, ContactVisibility.PUBLIC, true);
		p.apply("Ace", "12345678", "2001", p.getMainRole(), null, p.getHighestRankTier(), 30, p.getCurrentRankTier(), 2,
				null, null, null, java.time.Instant.now());

		PlayerResponse response = mapper.toResponse(p, PlayerViewer.of(Kind.ANONYMOUS));

		assertThat(response.contacts()).isNotNull();
		assertThat(response.contacts().whatsappUrl()).isNull();
		assertThat(response.contacts().facebookUrl()).isNull();
	}

}
