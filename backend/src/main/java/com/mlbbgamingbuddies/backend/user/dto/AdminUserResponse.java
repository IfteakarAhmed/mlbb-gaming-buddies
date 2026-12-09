package com.mlbbgamingbuddies.backend.user.dto;

import java.time.Instant;
import java.util.Set;
import java.util.TreeSet;

import com.mlbbgamingbuddies.backend.user.domain.Role;
import com.mlbbgamingbuddies.backend.user.domain.User;

public record AdminUserResponse(long id, String email, String name, String avatarUrl, Set<Role> roles,
		boolean banned, String bannedReason, Instant createdAt, Instant lastLoginAt) {

	public static AdminUserResponse from(User u) {
		return new AdminUserResponse(u.getId(), u.getEmail(), u.getName(), u.getAvatarUrl(),
				new TreeSet<>(u.getRoles()), u.isBanned(), u.getBannedReason(), u.getCreatedAt(), u.getLastLoginAt());
	}

}
