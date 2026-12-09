package com.mlbbgamingbuddies.backend.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.mlbbgamingbuddies.backend.auth.AuthProperties;
import com.mlbbgamingbuddies.backend.user.domain.Role;
import com.mlbbgamingbuddies.backend.user.domain.User;

class UserServiceTest {

	private final UserRepository repo = mock(UserRepository.class);
	private final Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
	private final UserService service = new UserService(repo,
			new AuthProperties("x".repeat(40), Duration.ofDays(1), true, List.of(" Boss@Example.com "), "http://f"),
			clock);

	private User existing() {
		return new User("sub", "a@example.com", "A", null, clock.instant());
	}

	@Test
	void banningYourselfIsRefused() {
		assertThatThrownBy(() -> service.ban(1, 1, "x")).isInstanceOf(ResponseStatusException.class);
	}

	@Test
	void banAndUnbanToggleFlag() {
		User u = existing();
		when(repo.findById(2L)).thenReturn(Optional.of(u));
		service.ban(1, 2, "spam");
		assertThat(u.isBanned()).isTrue();
		assertThat(u.getBannedReason()).isEqualTo("spam");
		service.unban(2);
		assertThat(u.isBanned()).isFalse();
		assertThat(u.getBannedReason()).isNull();
	}

	@Test
	void removingOwnAdminRoleIsRefused() {
		assertThatThrownBy(() -> service.setRoles(1, 1, Set.of(Role.CASTER))).isInstanceOf(ResponseStatusException.class);
	}

	@Test
	void playerRoleIsAlwaysKept() {
		User u = existing();
		when(repo.findById(2L)).thenReturn(Optional.of(u));
		service.setRoles(1, 2, Set.of(Role.CASTER));
		assertThat(u.getRoles()).containsExactlyInAnyOrder(Role.PLAYER, Role.CASTER);
	}

	@Test
	void unknownUserIsNotFound() {
		when(repo.findById(9L)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.unban(9)).isInstanceOf(ResponseStatusException.class)
				.hasMessageContaining("404");
	}

	@Test
	void firstLoginCreatesPlayerAndAdminEmailGetsAdminCaseInsensitively() {
		when(repo.findByGoogleSub("s1")).thenReturn(Optional.empty());
		when(repo.findByEmail("boss@example.com")).thenReturn(Optional.empty());
		when(repo.save(org.mockito.ArgumentMatchers.any(User.class))).thenAnswer(i -> i.getArgument(0));
		User u = service.upsertFromGoogle("s1", "BOSS@example.com", "Boss", null);
		assertThat(u.getEmail()).isEqualTo("boss@example.com");
		assertThat(u.getRoles()).containsExactlyInAnyOrder(Role.PLAYER, Role.ADMIN);
	}

	@Test
	void ordinaryEmailIsOnlyPlayer() {
		when(repo.findByGoogleSub("s2")).thenReturn(Optional.empty());
		when(repo.findByEmail("a@example.com")).thenReturn(Optional.empty());
		when(repo.save(org.mockito.ArgumentMatchers.any(User.class))).thenAnswer(i -> i.getArgument(0));
		assertThat(service.upsertFromGoogle("s2", "a@example.com", "A", null).getRoles()).containsExactly(Role.PLAYER);
	}

}
