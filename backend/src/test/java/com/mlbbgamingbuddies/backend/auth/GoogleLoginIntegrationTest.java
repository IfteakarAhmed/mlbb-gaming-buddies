package com.mlbbgamingbuddies.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.test.web.servlet.MockMvc;

import com.mlbbgamingbuddies.backend.TestcontainersConfiguration;
import com.mlbbgamingbuddies.backend.user.UserRepository;
import com.mlbbgamingbuddies.backend.user.UserService;
import com.mlbbgamingbuddies.backend.user.domain.Role;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class GoogleLoginIntegrationTest {

	@Autowired
	MockMvc mvc;
	@Autowired
	UserService userService;
	@Autowired
	UserRepository users;
	@Autowired
	OAuth2LoginSuccessHandler successHandler;
	@Autowired
	OAuth2LoginFailureHandler failureHandler;

	@BeforeEach
	void clean() {
		users.deleteAll();
	}

	private static OidcUser google(String sub, String email, boolean verified, String name) {
		OidcIdToken token = new OidcIdToken("t", Instant.now(), Instant.now().plusSeconds(60),
				Map.of("sub", sub, "email", email, "email_verified", verified, "name", name, "picture", "http://p/" + name));
		return new DefaultOidcUser(List.of(new SimpleGrantedAuthority("OIDC_USER")), token);
	}

	private GoogleOidcUserService serviceReturning(OidcUser google) {
		return new GoogleOidcUserService(request -> google, userService);
	}

	@Test
	void firstLoginCreatesPlayerAndRepeatLoginUpdatesSameRow() {
		serviceReturning(google("g-1", "New@Example.com", true, "Old Name")).loadUser(null);
		serviceReturning(google("g-1", "New@Example.com", true, "New Name")).loadUser(null);

		assertThat(users.count()).isEqualTo(1);
		var user = users.findByGoogleSub("g-1").orElseThrow();
		assertThat(user.getName()).isEqualTo("New Name");
		assertThat(user.getEmail()).isEqualTo("new@example.com");
		assertThat(user.getRoles()).containsExactly(Role.PLAYER);
		assertThat(user.getLastLoginAt()).isNotNull();
	}

	@Test
	void adminEmailsSeedsAdminOnLogin() {
		serviceReturning(google("g-2", "boss@example.com", true, "Boss")).loadUser(null);
		assertThat(users.findByGoogleSub("g-2").orElseThrow().getRoles()).contains(Role.ADMIN);
	}

	@Test
	void unverifiedEmailIsRejectedAndNothingIsCreated() {
		assertThatThrownBy(() -> serviceReturning(google("g-3", "x@example.com", false, "X")).loadUser(null))
				.isInstanceOfSatisfying(OAuth2AuthenticationException.class,
						e -> assertThat(e.getError().getErrorCode()).isEqualTo(GoogleOidcUserService.ERROR_EMAIL_NOT_VERIFIED));
		assertThat(users.count()).isZero();
	}

	@Test
	void bannedUserCannotLogIn() {
		serviceReturning(google("g-4", "b@example.com", true, "B")).loadUser(null);
		userService.ban(-1, users.findByGoogleSub("g-4").orElseThrow().getId(), "no");

		assertThatThrownBy(() -> serviceReturning(google("g-4", "b@example.com", true, "B")).loadUser(null))
				.isInstanceOfSatisfying(OAuth2AuthenticationException.class,
						e -> assertThat(e.getError().getErrorCode()).isEqualTo(GoogleOidcUserService.ERROR_BANNED));
	}

	@Test
	void successHandlerSetsHardenedCookieAndRedirects() throws Exception {
		OidcUser oidc = serviceReturning(google("g-5", "ok@example.com", true, "Ok")).loadUser(null);
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.getSession(true);
		MockHttpServletResponse response = new MockHttpServletResponse();

		successHandler.onAuthenticationSuccess(request, response,
				new OAuth2AuthenticationToken(oidc, oidc.getAuthorities(), "google"));

		String cookie = response.getHeaders("Set-Cookie").stream().filter(c -> c.startsWith("mlbb_token=")).findFirst().orElseThrow();
		assertThat(cookie).startsWith("mlbb_token=").contains("HttpOnly").contains("Secure").contains("SameSite=Lax");
		assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:5173/auth/done");
		assertThat(request.getSession(false)).isNull();
	}

	@Test
	void successHandlerRefusesBannedUserWithoutCookie() throws Exception {
		OidcUser oidc = serviceReturning(google("g-6", "ban@example.com", true, "Ban")).loadUser(null);
		userService.ban(-1, users.findByGoogleSub("g-6").orElseThrow().getId(), null);
		MockHttpServletResponse response = new MockHttpServletResponse();

		successHandler.onAuthenticationSuccess(new MockHttpServletRequest(), response,
				new OAuth2AuthenticationToken(oidc, oidc.getAuthorities(), "google"));

		assertThat(response.getHeader("Set-Cookie")).isNull();
		assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:5173/login?error=failed");
	}

	@Test
	void failureHandlerMapsBannedAndOtherErrors() throws Exception {
		MockHttpServletResponse banned = new MockHttpServletResponse();
		failureHandler.onAuthenticationFailure(new MockHttpServletRequest(), banned, new OAuth2AuthenticationException(
				new org.springframework.security.oauth2.core.OAuth2Error(GoogleOidcUserService.ERROR_BANNED)));
		assertThat(banned.getRedirectedUrl()).isEqualTo("http://localhost:5173/login?error=banned");
		assertThat(banned.getHeader("Set-Cookie")).isNull();

		MockHttpServletResponse other = new MockHttpServletResponse();
		failureHandler.onAuthenticationFailure(new MockHttpServletRequest(), other, new OAuth2AuthenticationException(
				new org.springframework.security.oauth2.core.OAuth2Error("invalid_token")));
		assertThat(other.getRedirectedUrl()).isEqualTo("http://localhost:5173/login?error=failed");
	}

	@Test
	void oauthStartRedirectsToGoogleWithOurCallback() throws Exception {
		mvc.perform(get("/oauth2/authorization/google"))
				.andExpect(status().is3xxRedirection())
				.andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("https://accounts.google.com/")))
				.andExpect(header().string("Location", org.hamcrest.Matchers.containsString(
						"redirect_uri=http://localhost:5173/login/oauth2/code/google")));
	}

}
