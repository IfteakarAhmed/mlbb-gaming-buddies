package com.mlbbgamingbuddies.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.mlbbgamingbuddies.backend.TestcontainersConfiguration;

import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CsrfAndLogoutIntegrationTest {

	@Autowired
	MockMvc mvc;

	@Test
	void getIssuesReadableXsrfCookie() throws Exception {
		MvcResult result = mvc.perform(get("/api/health")).andExpect(status().isOk()).andReturn();
		String setCookie = String.join(";", result.getResponse().getHeaders(HttpHeaders.SET_COOKIE));
		assertThat(setCookie).contains("XSRF-TOKEN=").doesNotContain("XSRF-TOKEN=;");
		assertThat(setCookie).doesNotContain("HttpOnly");
	}

	@Test
	void logoutWithoutCsrfTokenIsForbidden() throws Exception {
		mvc.perform(post("/api/auth/logout")).andExpect(status().isForbidden());
	}

	@Test
	void logoutWithCsrfTokenClearsTheAuthCookie() throws Exception {
		MvcResult first = mvc.perform(get("/api/health")).andReturn();
		Cookie xsrf = first.getResponse().getCookie("XSRF-TOKEN");
		assertThat(xsrf).isNotNull();

		MvcResult result = mvc.perform(post("/api/auth/logout")
				.cookie(xsrf).header("X-XSRF-TOKEN", xsrf.getValue()))
				.andExpect(status().isNoContent()).andReturn();

		String setCookie = String.join(";", result.getResponse().getHeaders(HttpHeaders.SET_COOKIE));
		assertThat(setCookie).contains("mlbb_token=").contains("Max-Age=0").contains("HttpOnly")
				.contains("Secure").contains("SameSite=Lax");
	}

	@Test
	void corsAllowsOnlyTheFrontendOrigin() throws Exception {
		mvc.perform(options("/api/me").header("Origin", "http://localhost:5173")
				.header("Access-Control-Request-Method", "GET"))
				.andExpect(status().isOk())
				.andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
				.andExpect(header().string("Access-Control-Allow-Credentials", "true"));
		mvc.perform(options("/api/me").header("Origin", "https://evil.example")
				.header("Access-Control-Request-Method", "GET"))
				.andExpect(status().isForbidden());
	}

}
