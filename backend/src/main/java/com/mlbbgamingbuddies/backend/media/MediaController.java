package com.mlbbgamingbuddies.backend.media;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.mlbbgamingbuddies.backend.common.security.AuthUser;
import com.mlbbgamingbuddies.backend.media.dto.AvatarSignatureRequest;
import com.mlbbgamingbuddies.backend.media.dto.AvatarSignatureResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/media")
public class MediaController {

	private final AvatarUploadService avatars;

	public MediaController(AvatarUploadService avatars) {
		this.avatars = avatars;
	}

	@PostMapping("/avatar-signature")
	@PreAuthorize("isAuthenticated()")
	public AvatarSignatureResponse avatarSignature(@AuthenticationPrincipal AuthUser user,
			@Valid @RequestBody AvatarSignatureRequest request) {
		return avatars.sign(user.id(), request);
	}

}
