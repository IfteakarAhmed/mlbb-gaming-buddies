package com.mlbbgamingbuddies.backend.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.mlbbgamingbuddies.backend.TestcontainersConfiguration;
import com.mlbbgamingbuddies.backend.auth.AuthProperties;
import com.mlbbgamingbuddies.backend.auth.JwtService;
import com.mlbbgamingbuddies.backend.hero.Hero;
import com.mlbbgamingbuddies.backend.hero.HeroRepository;
import com.mlbbgamingbuddies.backend.hero.HeroSeeder;
import com.mlbbgamingbuddies.backend.media.CloudinaryClient;
import com.mlbbgamingbuddies.backend.media.CloudinaryClient.StoredImage;
import com.mlbbgamingbuddies.backend.profile.domain.GameRole;
import com.mlbbgamingbuddies.backend.profile.domain.PlayerProfile;
import com.mlbbgamingbuddies.backend.profile.domain.RankTier;
import com.mlbbgamingbuddies.backend.user.UserRepository;
import com.mlbbgamingbuddies.backend.user.domain.Role;
import com.mlbbgamingbuddies.backend.user.domain.User;

import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PlayerIntegrationTest {

	private static final String FACEBOOK = "https://facebook.com/secret.player";
	private static final String PHONE = "+8801712345678";

	@Autowired
	MockMvc mvc;
	@Autowired
	UserRepository users;
	@Autowired
	HeroRepository heroes;
	@Autowired
	HeroSeeder seeder;
	@Autowired
	PlayerProfileRepository profiles;
	@Autowired
	JwtService jwt;
	@MockitoBean
	TeammateLookup teammates;
	@MockitoBean
	CloudinaryClient cloudinary;

	User owner;
	User other;
	User teammate;
	User admin;
	String ownerToken;
	String otherToken;
	String teammateToken;
	String adminToken;
	List<Long> heroIds;

	@BeforeEach
	void setUp() throws Exception {
		users.deleteAll();
		if (heroes.count() == 0) {
			seeder.seed();
		}
		heroIds = heroes.findAllByActiveTrueOrderByNameAsc().stream().limit(6).map(Hero::getId).toList();
		owner = users.save(user("owner", Role.PLAYER));
		other = users.save(user("other", Role.PLAYER));
		teammate = users.save(user("teammate", Role.PLAYER));
		admin = users.save(user("admin", Role.PLAYER, Role.ADMIN));
		ownerToken = jwt.issue(owner.getId());
		otherToken = jwt.issue(other.getId());
		teammateToken = jwt.issue(teammate.getId());
		adminToken = jwt.issue(admin.getId());
		when(teammates.areTeammates(teammate.getId(), owner.getId())).thenReturn(true);
	}

	@AfterEach
	void cleanUp() {
		// Profiles and history cascade from users; other test classes delete heroes and must not hit foreign keys.
		users.deleteAll();
	}

	private static User user(String sub, Role... roles) {
		User u = new User(sub, sub + "@example.com", sub, null, Instant.now());
		u.setRoles(Set.of(roles), Instant.now());
		return u;
	}

	private static MockHttpServletRequestBuilder as(MockHttpServletRequestBuilder req, String token) {
		String csrf = UUID.randomUUID().toString();
		return req.cookie(new Cookie(AuthProperties.COOKIE_NAME, token), new Cookie("XSRF-TOKEN", csrf))
				.header("X-XSRF-TOKEN", csrf);
	}

	private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder req, String body) {
		return req.contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private String body(String ign, String mlbbId, String zone, String visibility, boolean zonePublic) {
		return body(ign, mlbbId, zone, visibility, zonePublic, heroIds.subList(0, 3), "MYTHIC", 30, "LEGEND", 2);
	}

	private String body(String ign, String mlbbId, String zone, String visibility, boolean zonePublic, List<Long> favourites,
			String highestTier, int highestStars, String currentTier, int currentStars) {
		String favs = favourites.stream().map(String::valueOf).collect(Collectors.joining(","));
		return """
				{"ign":"%s","mlbbUserId":"%s","zoneId":"%s","zonePublic":%s,"mainRole":"GOLD","secondaryRole":"MID",
				 "highestRank":{"tier":"%s","stars":%d},"currentRank":{"tier":"%s","stars":%d},
				 "favouriteHeroIds":[%s],"bio":"hello","facebookUrl":"%s","whatsapp":"%s","contactVisibility":"%s"}"""
				.formatted(ign, mlbbId, zone, zonePublic, highestTier, highestStars, currentTier, currentStars, favs, FACEBOOK,
						PHONE, visibility);
	}

	private ResultActions save(String token, String json) throws Exception {
		return mvc.perform(as(json(put("/api/players/me"), json), token));
	}

	private void createOwnerProfile(String visibility, boolean zonePublic) throws Exception {
		save(ownerToken, body("OwnerIGN", "12345678", "2001", visibility, zonePublic)).andExpect(status().isOk());
	}

	private ResultActions view(String tokenOrNull) throws Exception {
		MockHttpServletRequestBuilder request = get("/api/players/" + owner.getId());
		return mvc.perform(tokenOrNull == null ? request : as(request, tokenOrNull));
	}

	// ---- visibility matrix: 4 viewers x 3 settings (+ the player) ----

	private void expectContacts(ResultActions result, boolean visible, String label) throws Exception {
		if (visible) {
			result.andExpect(status().isOk()).andExpect(jsonPath("$.contacts.facebookUrl").value(FACEBOOK))
					.andExpect(jsonPath("$.contacts.whatsapp").value(PHONE))
					.andExpect(jsonPath("$.contacts.whatsappUrl").value("https://wa.me/8801712345678"));
		}
		else {
			result.andExpect(status().isOk()).andExpect(jsonPath("$.contacts").doesNotExist())
					.andExpect(content().string(org.hamcrest.Matchers.not(containsString("secret.player"))))
					.andExpect(content().string(org.hamcrest.Matchers.not(containsString("8801712345678"))))
					.andExpect(content().string(org.hamcrest.Matchers.not(containsString("wa.me"))));
		}
	}

	@Test
	void publicContactsAreVisibleToEveryone() throws Exception {
		createOwnerProfile("PUBLIC", true);

		expectContacts(view(null), true, "anonymous");
		expectContacts(view(otherToken), true, "logged in");
		expectContacts(view(teammateToken), true, "teammate");
		expectContacts(view(adminToken), true, "admin");
		expectContacts(view(ownerToken), true, "self");
	}

	@Test
	void loggedInContactsAreHiddenFromAnonymousOnly() throws Exception {
		createOwnerProfile("LOGGED_IN", true);

		expectContacts(view(null), false, "anonymous");
		expectContacts(view(otherToken), true, "logged in");
		expectContacts(view(teammateToken), true, "teammate");
		expectContacts(view(adminToken), true, "admin");
		expectContacts(view(ownerToken), true, "self");
	}

	@Test
	void teamAndAdminContactsAreHiddenFromAnonymousAndPlainLoggedInUsers() throws Exception {
		createOwnerProfile("TEAM_AND_ADMIN", true);

		expectContacts(view(null), false, "anonymous");
		expectContacts(view(otherToken), false, "logged in");
		expectContacts(view(teammateToken), true, "teammate");
		expectContacts(view(adminToken), true, "admin");
		expectContacts(view(ownerToken), true, "self");
	}

	@Test
	void zoneIdIsHiddenFromOutsidersWhenNotPublic() throws Exception {
		createOwnerProfile("PUBLIC", false);

		view(null).andExpect(jsonPath("$.zoneId").doesNotExist()).andExpect(content().string(org.hamcrest.Matchers.not(containsString("2001"))));
		view(otherToken).andExpect(jsonPath("$.zoneId").doesNotExist());
		view(teammateToken).andExpect(jsonPath("$.zoneId").value("2001"));
		view(adminToken).andExpect(jsonPath("$.zoneId").value("2001"));
		view(ownerToken).andExpect(jsonPath("$.zoneId").value("2001"));
	}

	@Test
	void zoneIdIsVisibleToEveryoneWhenPublic() throws Exception {
		createOwnerProfile("TEAM_AND_ADMIN", true);

		view(null).andExpect(jsonPath("$.zoneId").value("2001"));
		view(otherToken).andExpect(jsonPath("$.zoneId").value("2001"));
	}

	@Test
	void newProfilesDefaultToLoggedInContactsAndPublicZone() throws Exception {
		String noPrivacyFields = body("OwnerIGN", "12345678", "2001", "LOGGED_IN", true)
				.replace(",\"zonePublic\":true", "").replace(",\"contactVisibility\":\"LOGGED_IN\"", "");
		save(ownerToken, noPrivacyFields).andExpect(status().isOk())
				.andExpect(jsonPath("$.contactVisibility").value("LOGGED_IN"));

		expectContacts(view(null), false, "anonymous");
		expectContacts(view(otherToken), true, "logged in");
		view(null).andExpect(jsonPath("$.zoneId").value("2001"));
	}

	@Test
	void profilePageIsNeverCachedBySharedCaches() throws Exception {
		createOwnerProfile("PUBLIC", true);

		view(null).andExpect(header().string("Cache-Control", containsString("no-store")));
		view(otherToken).andExpect(header().string("Cache-Control", containsString("no-store")));
	}

	@Test
	void unknownPlayerIs404ProblemDetail() throws Exception {
		mvc.perform(get("/api/players/999999")).andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

	// ---- own profile ----

	@Test
	void myProfileRequiresLoginAndIs404UntilCreated() throws Exception {
		mvc.perform(get("/api/players/me")).andExpect(status().isUnauthorized());
		mvc.perform(as(get("/api/players/me"), ownerToken)).andExpect(status().isNotFound());
	}

	@Test
	void createReadAndUpdateOwnProfile() throws Exception {
		save(ownerToken, body("OwnerIGN", "12345678", "2001", "PUBLIC", true)).andExpect(status().isOk())
				.andExpect(jsonPath("$.userId").value(owner.getId())).andExpect(jsonPath("$.ign").value("OwnerIGN"))
				.andExpect(jsonPath("$.mainRole").value("GOLD")).andExpect(jsonPath("$.highestRank.tier").value("MYTHIC"))
				.andExpect(jsonPath("$.favouriteHeroes", hasSize(3)));

		save(ownerToken, body("Renamed", "12345678", "2001", "PUBLIC", true)).andExpect(status().isOk());

		mvc.perform(as(get("/api/players/me"), ownerToken)).andExpect(status().isOk()).andExpect(jsonPath("$.ign").value("Renamed"));
		assertThat(profiles.count()).isEqualTo(1);
	}

	@Test
	void favouriteHeroOrderSurvivesSwapsAndShrinkingAndGrowing() throws Exception {
		List<Long> first = List.of(heroIds.get(0), heroIds.get(1), heroIds.get(2));
		List<Long> swapped = List.of(heroIds.get(1), heroIds.get(0), heroIds.get(2));
		List<Long> five = List.of(heroIds.get(4), heroIds.get(3), heroIds.get(2), heroIds.get(1), heroIds.get(0));

		for (List<Long> favourites : List.of(first, swapped, five, first)) {
			save(ownerToken, body("OwnerIGN", "12345678", "2001", "PUBLIC", true, favourites, "MYTHIC", 30, "LEGEND", 2))
					.andExpect(status().isOk());
			ResultActions get = view(null);
			for (int i = 0; i < favourites.size(); i++) {
				get.andExpect(jsonPath("$.favouriteHeroes[" + i + "].id").value(favourites.get(i)));
			}
			get.andExpect(jsonPath("$.favouriteHeroes", hasSize(favourites.size())));
		}
	}

	// ---- uniqueness ----

	@Test
	void sameIdAndZoneForAnotherPlayerIsConflict() throws Exception {
		createOwnerProfile("PUBLIC", true);

		save(otherToken, body("Thief", "12345678", "2001", "PUBLIC", true)).andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(409));
		assertThat(profiles.count()).isEqualTo(1);
	}

	@Test
	void sameIdInAnotherZoneIsAllowedAndKeepingYourOwnPairIsNotAConflict() throws Exception {
		createOwnerProfile("PUBLIC", true);

		save(otherToken, body("OtherIGN", "12345678", "2002", "PUBLIC", true)).andExpect(status().isOk());
		createOwnerProfile("PUBLIC", true);
	}

	@Test
	void theDatabaseItselfRefusesADuplicatePair() throws Exception {
		createOwnerProfile("PUBLIC", true);
		PlayerProfile duplicate = new PlayerProfile(other.getId(), Instant.now());
		duplicate.apply("X", "12345678", "2001", GameRole.GOLD, null, RankTier.EPIC, 1, RankTier.EPIC, 1, null, null, null, Instant.now());

		assertThatThrownBy(() -> profiles.saveAndFlush(duplicate)).isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("ux_player_profiles_mlbb_id_zone");
	}

	// ---- validation and access ----

	@Test
	void anonymousCannotSaveAndCsrfIsRequired() throws Exception {
		String valid = body("OwnerIGN", "12345678", "2001", "PUBLIC", true);

		mvc.perform(json(put("/api/players/me"), valid).cookie(new Cookie("XSRF-TOKEN", "t")).header("X-XSRF-TOKEN", "t"))
				.andExpect(status().isUnauthorized());
		mvc.perform(json(put("/api/players/me"), valid).cookie(new Cookie(AuthProperties.COOKIE_NAME, ownerToken)))
				.andExpect(status().isForbidden());
		assertThat(profiles.count()).isZero();
	}

	@Test
	void invalidBodiesAreBadRequestProblemDetails() throws Exception {
		List<String> bad = List.of(
				body("", "12345678", "2001", "PUBLIC", true),
				body("A".repeat(33), "12345678", "2001", "PUBLIC", true),
				body("Ace", "123", "2001", "PUBLIC", true),
				body("Ace", "12345678", "9", "PUBLIC", true),
				body("Ace", "12345678", "2001", "EVERYONE", true),
				body("Ace", "12345678", "2001", "PUBLIC", true).replace(FACEBOOK, "javascript:alert(1)"),
				body("Ace", "12345678", "2001", "PUBLIC", true).replace(FACEBOOK, "https://evil.example/facebook.com"),
				body("Ace", "12345678", "2001", "PUBLIC", true).replace(PHONE, "12345"),
				body("Ace", "12345678", "2001", "PUBLIC", true, heroIds.subList(0, 2), "MYTHIC", 30, "LEGEND", 2),
				body("Ace", "12345678", "2001", "PUBLIC", true, heroIds.subList(0, 6), "MYTHIC", 30, "LEGEND", 2),
				body("Ace", "12345678", "2001", "PUBLIC", true, List.of(heroIds.get(0), heroIds.get(0), heroIds.get(1)), "MYTHIC", 30, "LEGEND", 2),
				body("Ace", "12345678", "2001", "PUBLIC", true, List.of(heroIds.get(0), heroIds.get(1), 987654L), "MYTHIC", 30, "LEGEND", 2),
				body("Ace", "12345678", "2001", "PUBLIC", true, heroIds.subList(0, 3), "LEGEND", 2, "MYTHIC", 30),
				body("Ace", "12345678", "2001", "PUBLIC", true, heroIds.subList(0, 3), "MYTHIC", 5000, "LEGEND", 2),
				body("Ace", "12345678", "2001", "PUBLIC", true).replace("\"secondaryRole\":\"MID\"", "\"secondaryRole\":\"GOLD\""),
				"{}");
		for (String json : bad) {
			save(ownerToken, json).andExpect(status().isBadRequest())
					.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
		}
		assertThat(profiles.count()).isZero();
	}

	@Test
	void inactiveHeroCannotBeAFavourite() throws Exception {
		Hero hero = heroes.findById(heroIds.get(0)).orElseThrow();
		hero.setActive(false, Instant.now());
		heroes.save(hero);
		try {
			save(ownerToken, body("Ace", "12345678", "2001", "PUBLIC", true)).andExpect(status().isBadRequest());
		}
		finally {
			hero.setActive(true, Instant.now());
			heroes.save(hero);
		}
	}

	@Test
	void bangladeshiWhatsappIsNormalisedOnSave() throws Exception {
		save(ownerToken, body("Ace", "12345678", "2001", "PUBLIC", true).replace(PHONE, "017-1234 5678")).andExpect(status().isOk())
				.andExpect(jsonPath("$.contacts.whatsapp").value(PHONE));
	}

	// ---- history ----

	@Test
	void sensitiveEditsAreRecordedAndReadableByAdminOnly() throws Exception {
		createOwnerProfile("PUBLIC", true);
		save(ownerToken, body("NewIGN", "12345678", "2001", "PUBLIC", true)).andExpect(status().isOk());
		save(ownerToken, body("NewIGN", "87654321", "2005", "PUBLIC", true, heroIds.subList(0, 3), "MYTHICAL_GLORY", 52, "LEGEND", 2))
				.andExpect(status().isOk());
		// Bio and contacts are not tracked.
		save(ownerToken, body("NewIGN", "87654321", "2005", "TEAM_AND_ADMIN", false, heroIds.subList(0, 3), "MYTHICAL_GLORY", 52, "LEGEND", 2)
				.replace("hello", "changed bio")).andExpect(status().isOk());

		mvc.perform(as(get("/api/admin/players/" + owner.getId() + "/changes"), adminToken)).andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(4))
				.andExpect(jsonPath("$.items", hasSize(4)))
				.andExpect(jsonPath("$.items[?(@.field=='IGN')].oldValue").value("OwnerIGN"))
				.andExpect(jsonPath("$.items[?(@.field=='IGN')].newValue").value("NewIGN"))
				.andExpect(jsonPath("$.items[?(@.field=='MLBB_USER_ID')].oldValue").value("12345678"))
				.andExpect(jsonPath("$.items[?(@.field=='MLBB_USER_ID')].newValue").value("87654321"))
				.andExpect(jsonPath("$.items[?(@.field=='ZONE_ID')].newValue").value("2005"))
				.andExpect(jsonPath("$.items[?(@.field=='HIGHEST_RANK')].oldValue").value("MYTHIC 30"))
				.andExpect(jsonPath("$.items[?(@.field=='HIGHEST_RANK')].newValue").value("MYTHICAL_GLORY 52"))
				// newest first: the IGN edit came before the id/zone/rank edit
				.andExpect(jsonPath("$.items[3].field").value("IGN"));
	}

	@Test
	void creatingAProfileWritesNoHistory() throws Exception {
		createOwnerProfile("PUBLIC", true);

		mvc.perform(as(get("/api/admin/players/" + owner.getId() + "/changes"), adminToken)).andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0));
	}

	@Test
	void historyIsPaged() throws Exception {
		createOwnerProfile("PUBLIC", true);
		save(ownerToken, body("B", "12345678", "2001", "PUBLIC", true)).andExpect(status().isOk());
		save(ownerToken, body("C", "12345678", "2001", "PUBLIC", true)).andExpect(status().isOk());

		mvc.perform(as(get("/api/admin/players/" + owner.getId() + "/changes?size=1&page=0"), adminToken))
				.andExpect(jsonPath("$.items", hasSize(1))).andExpect(jsonPath("$.totalElements").value(2))
				.andExpect(jsonPath("$.items[0].newValue").value("C"));
		mvc.perform(as(get("/api/admin/players/" + owner.getId() + "/changes?size=1&page=1"), adminToken))
				.andExpect(jsonPath("$.items[0].newValue").value("B"));
	}

	@Test
	void historyEndpointRejectsAnonymousPlayersAndUnknownIds() throws Exception {
		createOwnerProfile("PUBLIC", true);
		String url = "/api/admin/players/" + owner.getId() + "/changes";

		mvc.perform(get(url)).andExpect(status().isUnauthorized());
		mvc.perform(as(get(url), otherToken)).andExpect(status().isForbidden());
		mvc.perform(as(get(url), ownerToken)).andExpect(status().isForbidden());
		mvc.perform(as(get("/api/admin/players/999999/changes"), adminToken)).andExpect(status().isNotFound());
	}

	// ---- avatar upload ----

	@Test
	void avatarSignatureNeedsLoginAndAnAllowedImage() throws Exception {
		String ok = "{\"contentType\":\"image/png\",\"sizeBytes\":100000}";

		mvc.perform(json(post("/api/media/avatar-signature"), ok).cookie(new Cookie("XSRF-TOKEN", "t")).header("X-XSRF-TOKEN", "t"))
				.andExpect(status().isUnauthorized());
		mvc.perform(as(json(post("/api/media/avatar-signature"), ok), ownerToken)).andExpect(status().isOk())
				.andExpect(jsonPath("$.signature").isNotEmpty()).andExpect(jsonPath("$.cloudName").value("demo-cloud"))
				.andExpect(jsonPath("$.params.public_id").value("mlbb/avatars/user-" + owner.getId()))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("test-api-secret"))));
		mvc.perform(as(json(post("/api/media/avatar-signature"), "{\"contentType\":\"image/gif\",\"sizeBytes\":1000}"), ownerToken))
				.andExpect(status().isBadRequest());
		mvc.perform(as(json(post("/api/media/avatar-signature"), "{\"contentType\":\"image/png\",\"sizeBytes\":9999999}"), ownerToken))
				.andExpect(status().isBadRequest());
		mvc.perform(as(json(post("/api/media/avatar-signature"), "{\"contentType\":\"image/png\"}"), ownerToken))
				.andExpect(status().isBadRequest());
	}

	@Test
	void confirmedAvatarIsStoredWithAServerBuiltUrl() throws Exception {
		createOwnerProfile("PUBLIC", true);
		String publicId = "mlbb/avatars/user-" + owner.getId();
		when(cloudinary.find(any(), eq(publicId))).thenReturn(Optional.of(new StoredImage(publicId, "webp", 555L, 40_000L)));

		mvc.perform(as(json(put("/api/players/me/avatar"), "{\"version\":555}"), ownerToken)).andExpect(status().isOk())
				.andExpect(jsonPath("$.avatarUrl").value("https://res.cloudinary.com/demo-cloud/image/upload/v555/" + publicId + ".webp"));

		view(null).andExpect(jsonPath("$.avatarUrl").value(containsString("res.cloudinary.com/demo-cloud/")));
	}

	@Test
	void aClientCannotSmuggleItsOwnAvatarUrl() throws Exception {
		createOwnerProfile("PUBLIC", true);
		String publicId = "mlbb/avatars/user-" + owner.getId();
		when(cloudinary.find(any(), eq(publicId))).thenReturn(Optional.of(new StoredImage(publicId, "png", 1L, 1000L)));

		mvc.perform(as(json(put("/api/players/me/avatar"), "{\"version\":1,\"avatarUrl\":\"https://evil.example/x.png\"}"), ownerToken))
				.andExpect(status().isOk()).andExpect(jsonPath("$.avatarUrl").value(containsString("res.cloudinary.com")));
	}

	@Test
	void avatarNeedsAProfileAndALogin() throws Exception {
		mvc.perform(json(put("/api/players/me/avatar"), "{\"version\":1}").cookie(new Cookie("XSRF-TOKEN", "t")).header("X-XSRF-TOKEN", "t"))
				.andExpect(status().isUnauthorized());
		mvc.perform(as(json(put("/api/players/me/avatar"), "{\"version\":1}"), ownerToken)).andExpect(status().isNotFound());
		mvc.perform(as(json(put("/api/players/me/avatar"), "{\"version\":0}"), ownerToken)).andExpect(status().isBadRequest());
	}

	@Test
	void removingTheAvatarClearsItAndDeletesTheStoredImage() throws Exception {
		createOwnerProfile("PUBLIC", true);
		String publicId = "mlbb/avatars/user-" + owner.getId();
		when(cloudinary.find(any(), eq(publicId))).thenReturn(Optional.of(new StoredImage(publicId, "png", 1L, 1000L)));
		mvc.perform(as(json(put("/api/players/me/avatar"), "{\"version\":1}"), ownerToken)).andExpect(status().isOk());

		mvc.perform(as(delete("/api/players/me/avatar"), ownerToken)).andExpect(status().isOk()).andExpect(jsonPath("$.avatarUrl").doesNotExist());

		verify(cloudinary).delete(any(), eq(publicId));
	}

}
