package com.mlbbgamingbuddies.backend.hero;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.mlbbgamingbuddies.backend.TestcontainersConfiguration;
import com.mlbbgamingbuddies.backend.auth.AuthProperties;
import com.mlbbgamingbuddies.backend.auth.JwtService;
import com.mlbbgamingbuddies.backend.user.UserRepository;
import com.mlbbgamingbuddies.backend.user.domain.Role;
import com.mlbbgamingbuddies.backend.user.domain.User;

import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class HeroIntegrationTest {

	@Autowired
	MockMvc mvc;
	@Autowired
	HeroRepository heroes;
	@Autowired
	HeroSeeder seeder;
	@Autowired
	UserRepository users;
	@Autowired
	JwtService jwt;

	String adminToken;
	String playerToken;

	@BeforeEach
	void setUp() throws Exception {
		heroes.deleteAll();
		seeder.seed();
		users.deleteAll();
		adminToken = jwt.issue(users.save(user("hero-admin", Role.ADMIN)).getId());
		playerToken = jwt.issue(users.save(user("hero-player", Role.PLAYER)).getId());
	}

	private static User user(String sub, Role role) {
		User u = new User(sub, sub + "@example.com", sub, null, Instant.now());
		u.setRoles(Set.of(role), Instant.now());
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

	// ---- seeding ----

	@Test
	void seederIsIdempotentAndNeverOverwritesEdits() throws Exception {
		long total = heroes.count();
		assertThat(total).isGreaterThan(5);
		Hero layla = heroes.findByNameIgnoreCase("Layla").orElseThrow();
		layla.update("Layla", RoleType.FIGHTER, null, Instant.now());
		layla.setActive(false, Instant.now());
		heroes.save(layla);

		assertThat(seeder.seed()).isZero();

		assertThat(heroes.count()).isEqualTo(total);
		Hero after = heroes.findByNameIgnoreCase("Layla").orElseThrow();
		assertThat(after.getRoleType()).isEqualTo(RoleType.FIGHTER);
		assertThat(after.isActive()).isFalse();
	}

	// ---- public read ----

	@Test
	void publicListIsAnonymousSortedAndCacheable() throws Exception {
		mvc.perform(get("/api/heroes"))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("max-age=300")))
				.andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("public")))
				.andExpect(header().exists("ETag"))
				.andExpect(jsonPath("$[0].name").value("Alucard"))
				.andExpect(jsonPath("$[0].roleType").value("FIGHTER"))
				.andExpect(jsonPath("$[0].active").value(true));
	}

	@Test
	void conditionalRequestGets304UntilDataChanges() throws Exception {
		String etag = mvc.perform(get("/api/heroes")).andReturn().getResponse().getHeader("ETag");

		mvc.perform(get("/api/heroes").header("If-None-Match", etag))
				.andExpect(status().isNotModified())
				.andExpect(header().string("ETag", etag))
				.andExpect(content().string(""));

		mvc.perform(as(json(post("/api/admin/heroes"), """
				{"name":"Zhask","roleType":"MAGE"}"""), adminToken)).andExpect(status().isCreated());

		mvc.perform(get("/api/heroes").header("If-None-Match", etag)).andExpect(status().isOk());
	}

	@Test
	void inactiveHeroesAreHiddenFromPublicList() throws Exception {
		long id = heroes.findByNameIgnoreCase("Miya").orElseThrow().getId();

		mvc.perform(as(post("/api/admin/heroes/" + id + "/deactivate"), adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.active").value(false));

		mvc.perform(get("/api/heroes")).andExpect(jsonPath("$[?(@.name=='Miya')]").isEmpty());
		mvc.perform(as(get("/api/admin/heroes"), adminToken)).andExpect(jsonPath("$[?(@.name=='Miya')]").isNotEmpty());

		mvc.perform(as(post("/api/admin/heroes/" + id + "/activate"), adminToken)).andExpect(status().isOk());
		mvc.perform(get("/api/heroes")).andExpect(jsonPath("$[?(@.name=='Miya')]").isNotEmpty());
	}

	// ---- admin security ----

	@Test
	void adminEndpointsRejectAnonymousAndPlayers() throws Exception {
		mvc.perform(get("/api/admin/heroes")).andExpect(status().isUnauthorized());
		mvc.perform(as(get("/api/admin/heroes"), playerToken)).andExpect(status().isForbidden());
		mvc.perform(as(json(post("/api/admin/heroes"), "{\"name\":\"X\",\"roleType\":\"MAGE\"}"), playerToken))
				.andExpect(status().isForbidden());
	}

	@Test
	void postWithoutCsrfTokenIsForbidden() throws Exception {
		mvc.perform(json(post("/api/admin/heroes"), "{\"name\":\"X\",\"roleType\":\"MAGE\"}")
				.cookie(new Cookie(AuthProperties.COOKIE_NAME, adminToken)))
				.andExpect(status().isForbidden());
	}

	// ---- admin write ----

	@Test
	void adminCreatesHero() throws Exception {
		mvc.perform(as(json(post("/api/admin/heroes"), """
				{"name":"  Zhask ","roleType":"MAGE","imageUrl":"https://img.example.com/zhask.png"}"""), adminToken))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/admin/heroes/")))
				.andExpect(jsonPath("$.name").value("Zhask"))
				.andExpect(jsonPath("$.active").value(true));
	}

	@Test
	void duplicateNameIsConflictProblemDetail() throws Exception {
		mvc.perform(as(json(post("/api/admin/heroes"), "{\"name\":\"layla\",\"roleType\":\"MARKSMAN\"}"), adminToken))
				.andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(409));
	}

	@Test
	void invalidBodyIsBadRequest() throws Exception {
		mvc.perform(as(json(post("/api/admin/heroes"), "{\"name\":\"\",\"roleType\":\"MAGE\"}"), adminToken))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
		mvc.perform(as(json(post("/api/admin/heroes"),
				"{\"name\":\"Bad\",\"roleType\":\"MAGE\",\"imageUrl\":\"javascript:alert(1)\"}"), adminToken))
				.andExpect(status().isBadRequest());
		mvc.perform(as(json(post("/api/admin/heroes"), "{\"name\":\"Bad\",\"roleType\":\"WIZARD\"}"), adminToken))
				.andExpect(status().isBadRequest());
	}

	@Test
	void adminEditsHeroAndUnknownIdIs404() throws Exception {
		long id = heroes.findByNameIgnoreCase("Nana").orElseThrow().getId();

		mvc.perform(as(json(put("/api/admin/heroes/" + id), "{\"name\":\"Nana\",\"roleType\":\"SUPPORT\"}"), adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.roleType").value("SUPPORT"));

		mvc.perform(as(json(put("/api/admin/heroes/999999"), "{\"name\":\"Nope\",\"roleType\":\"MAGE\"}"), adminToken))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
	}

}
