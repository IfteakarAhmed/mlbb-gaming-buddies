package com.mlbbgamingbuddies.backend.auth;

import java.util.Set;
import java.util.TreeSet;

import com.mlbbgamingbuddies.backend.common.security.AuthUser;
import com.mlbbgamingbuddies.backend.user.domain.Role;

import io.swagger.v3.oas.annotations.media.Schema;

public record MeResponse(
		@Schema(requiredMode = Schema.RequiredMode.REQUIRED) long id,
		@Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
		@Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
		String avatarUrl,
		@Schema(requiredMode = Schema.RequiredMode.REQUIRED) Set<Role> roles) {

	static MeResponse from(AuthUser user) {
		return new MeResponse(user.id(), user.email(), user.name(), user.avatarUrl(), new TreeSet<>(user.roles()));
	}

}
