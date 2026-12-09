package com.mlbbgamingbuddies.backend.auth;

import java.io.IOException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import com.mlbbgamingbuddies.backend.user.UserRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Swaps the short-lived OAuth handshake session for our JWT cookie. */
@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

	private final UserRepository users;
	private final JwtService jwt;
	private final AuthCookies cookies;
	private final AuthProperties props;

	public OAuth2LoginSuccessHandler(UserRepository users, JwtService jwt, AuthCookies cookies, AuthProperties props) {
		this.users = users;
		this.jwt = jwt;
		this.cookies = cookies;
		this.props = props;
	}

	@Override
	public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
			Authentication authentication) throws IOException {
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		SecurityContextHolder.clearContext();
		String sub = ((OidcUser) authentication.getPrincipal()).getSubject();
		var user = users.findByGoogleSub(sub).filter(u -> !u.isBanned());
		if (user.isEmpty()) {
			response.sendRedirect(props.frontendUrl() + "/login?error=failed");
			return;
		}
		cookies.write(response, jwt.issue(user.get().getId()));
		response.sendRedirect(props.frontendUrl() + "/auth/done");
	}

}
