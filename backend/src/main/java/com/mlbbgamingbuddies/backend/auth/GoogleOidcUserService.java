package com.mlbbgamingbuddies.backend.auth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import com.mlbbgamingbuddies.backend.user.UserService;
import com.mlbbgamingbuddies.backend.user.domain.User;

/** Runs after Google authenticates: rejects unverified emails and banned users, then upserts our User. */
@Component
public class GoogleOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

	public static final String ERROR_BANNED = "account_banned";
	public static final String ERROR_EMAIL_NOT_VERIFIED = "email_not_verified";

	private final OAuth2UserService<OidcUserRequest, OidcUser> delegate;
	private final UserService users;

	@Autowired
	public GoogleOidcUserService(UserService users) {
		this(new OidcUserService(), users);
	}

	GoogleOidcUserService(OAuth2UserService<OidcUserRequest, OidcUser> delegate, UserService users) {
		this.delegate = delegate;
		this.users = users;
	}

	@Override
	public OidcUser loadUser(OidcUserRequest request) throws OAuth2AuthenticationException {
		OidcUser google = delegate.loadUser(request);
		if (google.getEmail() == null || !Boolean.TRUE.equals(google.getEmailVerified())) {
			throw new OAuth2AuthenticationException(new OAuth2Error(ERROR_EMAIL_NOT_VERIFIED));
		}
		User user = users.upsertFromGoogle(google.getSubject(), google.getEmail(), google.getFullName(),
				google.getPicture());
		if (user.isBanned()) {
			throw new OAuth2AuthenticationException(new OAuth2Error(ERROR_BANNED));
		}
		var authorities = user.getRoles().stream().map(r -> new SimpleGrantedAuthority("ROLE_" + r.name())).toList();
		return new DefaultOidcUser(authorities, google.getIdToken(), google.getUserInfo());
	}

}
