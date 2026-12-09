package com.mlbbgamingbuddies.backend.profile;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mlbbgamingbuddies.backend.common.web.PagedResponse;
import com.mlbbgamingbuddies.backend.profile.dto.ProfileChangeResponse;

@RestController
@RequestMapping("/api/admin/players")
public class AdminPlayerController {

	private final PlayerProfileService profiles;

	public AdminPlayerController(PlayerProfileService profiles) {
		this.profiles = profiles;
	}

	/** Edit history of IGN / MLBB ID / zone / rank changes, newest first. */
	@GetMapping("/{id}/changes")
	@PreAuthorize("hasRole('ADMIN')")
	public PagedResponse<ProfileChangeResponse> changes(@PathVariable long id,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		return PagedResponse.of(profiles.history(id, page, size), ProfileChangeResponse::from);
	}

}
