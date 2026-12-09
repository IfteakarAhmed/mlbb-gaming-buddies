package com.mlbbgamingbuddies.backend.auth;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.mlbbgamingbuddies.backend.common.security.AuthUser;
import com.mlbbgamingbuddies.backend.user.UserRepository;
import com.mlbbgamingbuddies.backend.user.domain.User;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Authenticates from the JWT cookie. The user is re-loaded on every request, so bans and role changes take effect
 * immediately; authorities come from the database, never from the token. Any bad token leaves the request anonymous
 * and clears the cookie.
 */
public class JwtCookieAuthenticationFilter extends OncePerRequestFilter {

	private final JwtService jwtService;
	private final UserRepository users;
	private final AuthCookies cookies;

	public JwtCookieAuthenticationFilter(JwtService jwtService, UserRepository users, AuthCookies cookies) {
		this.jwtService = jwtService;
		this.users = users;
		this.cookies = cookies;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws ServletException, IOException {
		Optional<String> token = readToken(request);
		if (token.isPresent()) {
			Optional<User> user = jwtService.verify(token.get()).flatMap(users::findById).filter(u -> !u.isBanned());
			if (user.isPresent()) {
				SecurityContext context = SecurityContextHolder.createEmptyContext();
				context.setAuthentication(toAuthentication(user.get()));
				SecurityContextHolder.setContext(context);
			}
			else {
				cookies.clear(response);
			}
		}
		chain.doFilter(request, response);
	}

	private static Optional<String> readToken(HttpServletRequest request) {
		Cookie[] all = request.getCookies();
		if (all == null) {
			return Optional.empty();
		}
		return Arrays.stream(all).filter(c -> AuthProperties.COOKIE_NAME.equals(c.getName()))
				.map(Cookie::getValue).filter(v -> !v.isEmpty()).findFirst();
	}

	private static UsernamePasswordAuthenticationToken toAuthentication(User user) {
		AuthUser principal = new AuthUser(user.getId(), user.getEmail(), user.getName(), user.getAvatarUrl(),
				Set.copyOf(user.getRoles()));
		List<SimpleGrantedAuthority> authorities = user.getRoles().stream()
				.map(r -> new SimpleGrantedAuthority("ROLE_" + r.name())).toList();
		return UsernamePasswordAuthenticationToken.authenticated(principal, null, authorities);
	}

}
