package com.mlbbgamingbuddies.backend.user;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mlbbgamingbuddies.backend.common.security.AuthUser;
import com.mlbbgamingbuddies.backend.common.web.PagedResponse;
import com.mlbbgamingbuddies.backend.user.dto.AdminUserResponse;
import com.mlbbgamingbuddies.backend.user.dto.BanRequest;
import com.mlbbgamingbuddies.backend.user.dto.SetRolesRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

	private final UserService users;

	public AdminUserController(UserService users) {
		this.users = users;
	}

	@GetMapping
	@PreAuthorize("hasRole('ADMIN')")
	public PagedResponse<AdminUserResponse> list(@RequestParam(required = false) String q,
			@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
		return PagedResponse.of(users.search(q, page, size), AdminUserResponse::from);
	}

	@PutMapping("/{id}/roles")
	@PreAuthorize("hasRole('ADMIN')")
	public AdminUserResponse setRoles(@AuthenticationPrincipal AuthUser actor, @PathVariable long id,
			@Valid @RequestBody SetRolesRequest request) {
		return AdminUserResponse.from(users.setRoles(actor.id(), id, request.roles()));
	}

	@PostMapping("/{id}/ban")
	@PreAuthorize("hasRole('ADMIN')")
	public AdminUserResponse ban(@AuthenticationPrincipal AuthUser actor, @PathVariable long id,
			@Valid @RequestBody(required = false) BanRequest request) {
		return AdminUserResponse.from(users.ban(actor.id(), id, request == null ? null : request.reason()));
	}

	@PostMapping("/{id}/unban")
	@PreAuthorize("hasRole('ADMIN')")
	public AdminUserResponse unban(@PathVariable long id) {
		return AdminUserResponse.from(users.unban(id));
	}

}
