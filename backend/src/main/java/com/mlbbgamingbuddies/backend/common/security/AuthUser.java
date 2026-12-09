package com.mlbbgamingbuddies.backend.common.security;

import java.security.Principal;
import java.util.Set;

import com.mlbbgamingbuddies.backend.user.domain.Role;

/** The authenticated principal placed in the SecurityContext. Roles come from the database on every request. */
public record AuthUser(long id, String email, String name, String avatarUrl, Set<Role> roles) implements Principal {

	@Override
	public String getName() {
		return name;
	}

}
