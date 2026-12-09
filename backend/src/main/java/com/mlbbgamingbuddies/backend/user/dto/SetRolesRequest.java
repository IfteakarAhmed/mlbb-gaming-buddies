package com.mlbbgamingbuddies.backend.user.dto;

import java.util.Set;

import com.mlbbgamingbuddies.backend.user.domain.Role;

import jakarta.validation.constraints.NotNull;

public record SetRolesRequest(@NotNull Set<Role> roles) {
}
