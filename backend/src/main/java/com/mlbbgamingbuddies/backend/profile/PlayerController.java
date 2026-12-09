package com.mlbbgamingbuddies.backend.profile;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mlbbgamingbuddies.backend.common.security.AuthUser;
import com.mlbbgamingbuddies.backend.media.AvatarUploadService;
import com.mlbbgamingbuddies.backend.profile.dto.AvatarConfirmRequest;
import com.mlbbgamingbuddies.backend.profile.dto.PlayerResponse;
import com.mlbbgamingbuddies.backend.profile.dto.ProfileRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/players")
public class PlayerController {

	private final PlayerProfileService profiles;
	private final ViewerResolver viewers;
	private final AvatarUploadService avatars;

	public PlayerController(PlayerProfileService profiles, ViewerResolver viewers, AvatarUploadService avatars) {
		this.profiles = profiles;
		this.viewers = viewers;
		this.avatars = avatars;
	}

	/** Public endpoint; what comes back depends on who is asking, so it is sent with Cache-Control: no-store. */
	@GetMapping("/{id:\\d+}")
	@PreAuthorize("permitAll()")
	public ResponseEntity<PlayerResponse> get(@AuthenticationPrincipal AuthUser viewer, @PathVariable long id) {
		PlayerResponse body = profiles.get(id, viewers.resolve(viewer, id));
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
	}

	@GetMapping("/me")
	@PreAuthorize("isAuthenticated()")
	public PlayerResponse mine(@AuthenticationPrincipal AuthUser user) {
		return profiles.get(user.id(), viewers.resolve(user, user.id()));
	}

	@PutMapping("/me")
	@PreAuthorize("isAuthenticated()")
	public PlayerResponse saveMine(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody ProfileRequest request) {
		return profiles.upsertMine(user.id(), request);
	}

	/** Called after the browser finished a signed upload; the server verifies it and builds the URL itself. */
	@PutMapping("/me/avatar")
	@PreAuthorize("isAuthenticated()")
	public PlayerResponse confirmAvatar(@AuthenticationPrincipal AuthUser user,
			@Valid @RequestBody AvatarConfirmRequest request) {
		profiles.requireProfile(user.id());
		String url = avatars.confirm(user.id(), request.version());
		return profiles.setAvatar(user.id(), url);
	}

	@DeleteMapping("/me/avatar")
	@PreAuthorize("isAuthenticated()")
	public PlayerResponse removeAvatar(@AuthenticationPrincipal AuthUser user) {
		profiles.requireProfile(user.id());
		avatars.remove(user.id());
		return profiles.setAvatar(user.id(), null);
	}

}
