package com.mlbbgamingbuddies.backend.auth;

import static com.mlbbgamingbuddies.backend.auth.AuthTestSupport.serviceAt;
import static com.mlbbgamingbuddies.backend.auth.AuthTestSupport.withCsrf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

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
import com.mlbbgamingbuddies.backend.user.UserRepository;
import com.mlbbgamingbuddies.backend.user.domain.Role;
import com.mlbbgamingbuddies.backend.user.domain.User;

import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthIntegrationTest {

	@Autowired
	MockMvc mvc;
	@Autowired
	UserRepository users;
	@Autowired
	JwtService jwt;

	User player;
	User admin;

	@BeforeEach
	void setUp() {
		users.deleteAll();
		player = users.save(AuthTestSupport.user("sub-player", "player@example.com", Role.PLAYER));
		admin = users.save(AuthTestSupport.user("sub-admin", "admin@example.com", Role.ADMIN));
	}

	private static MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder req, String token) {
		return req.cookie(new Cookie(AuthProperties.COOKIE_NAME, token));
	}

	@Test
	void anonymousIsUnauthorizedWithProblemDetail() throws Exception {
		mvc.perform(get("/api/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(401));
	}

	@Test
	void anonymousOnAdminEndpointIsUnauthorized() throws Exception {
		mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
	}

	@Test
	void playerCanReadMe() throws Exception {
		mvc.perform(withToken(get("/api/me"), jwt.issue(player.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("player@example.com"))
				.andExpect(jsonPath("$.roles[0]").value("PLAYER"))
				.andExpect(jsonPath("$.roles.length()").value(1));
	}

	@Test
	void playerOnAdminEndpointIsForbidden() throws Exception {
		mvc.perform(withToken(get("/api/admin/users"), jwt.issue(player.getId())))
				.andExpect(status().isForbidden())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(403));
	}

	@Test
	void adminOnAdminEndpointIsOk() throws Exception {
		mvc.perform(withToken(get("/api/admin/users"), jwt.issue(admin.getId())))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(2));
	}

	@Test
	void bannedUserWithValidTokenIsRejectedAndCookieCleared() throws Exception {
		String token = jwt.issue(player.getId());
		player.ban("spam", Instant.now());
		users.save(player);
		mvc.perform(withToken(get("/api/me"), token))
				.andExpect(status().isUnauthorized())
				.andExpect(result -> assertThat(String.join(";", result.getResponse().getHeaders("Set-Cookie")))
						.contains("mlbb_token=").contains("Max-Age=0"));
	}

	@Test
	void banningThroughTheApiRevokesExistingTokenImmediately() throws Exception {
		String playerToken = jwt.issue(player.getId());
		mvc.perform(withToken(get("/api/me"), playerToken)).andExpect(status().isOk());

		mvc.perform(withCsrf(withToken(post("/api/admin/users/" + player.getId() + "/ban"), jwt.issue(admin.getId()))).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"cheating\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.banned").value(true));

		mvc.perform(withToken(get("/api/me"), playerToken)).andExpect(status().isUnauthorized());
	}

	@Test
	void tokenSignedWithAnotherKeyIsRejected() throws Exception {
		String forged = serviceAt("another-secret-another-secret-another-secret!", Instant.now()).issue(admin.getId());
		mvc.perform(withToken(get("/api/admin/users"), forged)).andExpect(status().isUnauthorized());
	}

	@Test
	void tamperedPayloadIsRejected() throws Exception {
		String tampered = AuthTestSupport.withPayloadFor(jwt.issue(player.getId()), admin.getId());
		mvc.perform(withToken(get("/api/admin/users"), tampered)).andExpect(status().isUnauthorized());
	}

	@Test
	void unsignedAlgNoneTokenIsRejected() throws Exception {
		mvc.perform(withToken(get("/api/admin/users"), AuthTestSupport.unsignedToken(admin.getId())))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void expiredTokenIsRejected() throws Exception {
		String expired = serviceAt(AuthTestSupport.SECRET, Instant.now().minusSeconds(8 * 24 * 3600L))
				.issue(admin.getId());
		mvc.perform(withToken(get("/api/me"), expired)).andExpect(status().isUnauthorized());
	}

	@Test
	void garbageTokenIsRejected() throws Exception {
		mvc.perform(withToken(get("/api/me"), "not-a-jwt")).andExpect(status().isUnauthorized());
	}

	@Test
	void tokenForDeletedUserIsRejected() throws Exception {
		String token = jwt.issue(player.getId());
		users.deleteById(player.getId());
		mvc.perform(withToken(get("/api/me"), token)).andExpect(status().isUnauthorized());
	}

	@Test
	void roleChangesApplyToExistingTokens() throws Exception {
		String token = jwt.issue(player.getId());
		mvc.perform(withToken(get("/api/admin/users"), token)).andExpect(status().isForbidden());

		mvc.perform(withCsrf(withToken(put("/api/admin/users/" + player.getId() + "/roles"), jwt.issue(admin.getId()))).contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[\"ADMIN\"]}"))
				.andExpect(status().isOk());

		mvc.perform(withToken(get("/api/admin/users"), token)).andExpect(status().isOk());
	}

	@Test
	void adminCannotBanOrDemoteThemselves() throws Exception {
		String token = jwt.issue(admin.getId());
		mvc.perform(withCsrf(withToken(post("/api/admin/users/" + admin.getId() + "/ban"), token))
				.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isConflict());
		mvc.perform(withCsrf(withToken(put("/api/admin/users/" + admin.getId() + "/roles"), token))
				.contentType(MediaType.APPLICATION_JSON).content("{\"roles\":[\"CASTER\"]}"))
				.andExpect(status().isConflict());
	}

	@Test
	void badTokenDoesNotBreakPublicEndpoints() throws Exception {
		mvc.perform(withToken(get("/api/health"), "not-a-jwt")).andExpect(status().isOk());
	}

}
