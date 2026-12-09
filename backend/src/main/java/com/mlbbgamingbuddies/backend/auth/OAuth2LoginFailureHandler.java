package com.mlbbgamingbuddies.backend.auth;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class OAuth2LoginFailureHandler implements AuthenticationFailureHandler {

	private final AuthProperties props;

	public OAuth2LoginFailureHandler(AuthProperties props) {
		this.props = props;
	}

	@Override
	public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException exception) throws IOException {
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
		}
		String code = exception instanceof OAuth2AuthenticationException oauth ? oauth.getError().getErrorCode() : "";
		String reason = GoogleOidcUserService.ERROR_BANNED.equals(code) ? "banned" : "failed";
		response.sendRedirect(props.frontendUrl() + "/login?error=" + reason);
	}

}
