package com.mlbbgamingbuddies.backend.auth;

import java.time.Duration;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletResponse;

/** Builds the httpOnly auth cookie. SameSite=Lax is safe because the browser only talks to the frontend origin. */
@Component
public class AuthCookies {

	private final AuthProperties props;

	public AuthCookies(AuthProperties props) {
		this.props = props;
	}

	public void write(HttpServletResponse response, String token) {
		add(response, token, props.ttl());
	}

	public void clear(HttpServletResponse response) {
		add(response, "", Duration.ZERO);
	}

	private void add(HttpServletResponse response, String value, Duration maxAge) {
		ResponseCookie cookie = ResponseCookie.from(AuthProperties.COOKIE_NAME, value)
				.httpOnly(true)
				.secure(props.cookieSecure())
				.sameSite("Lax")
				.path("/")
				.maxAge(maxAge)
				.build();
		response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
	}

}
