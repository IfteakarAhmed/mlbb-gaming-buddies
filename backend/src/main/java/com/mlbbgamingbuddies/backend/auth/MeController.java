package com.mlbbgamingbuddies.backend.auth;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mlbbgamingbuddies.backend.common.security.AuthUser;

import jakarta.servlet.http.HttpServletResponse;

@RestController
public class MeController {

	private final AuthCookies cookies;

	public MeController(AuthCookies cookies) {
		this.cookies = cookies;
	}

	@GetMapping("/api/me")
	@PreAuthorize("isAuthenticated()")
	public MeResponse me(@AuthenticationPrincipal AuthUser user) {
		return MeResponse.from(user);
	}

	/** Clears the auth cookie. Tokens are stateless; only a ban revokes a copied token. */
	@PostMapping("/api/auth/logout")
	public ResponseEntity<Void> logout(HttpServletResponse response) {
		cookies.clear(response);
		return ResponseEntity.noContent().build();
	}

}
