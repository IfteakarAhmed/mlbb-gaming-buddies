package com.mlbbgamingbuddies.backend.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.mlbbgamingbuddies.backend.common.security.AuthUser;
import com.mlbbgamingbuddies.backend.profile.PlayerViewer.Kind;
import com.mlbbgamingbuddies.backend.user.domain.Role;

class ViewerResolverTest {

	private final TeammateLookup teammates = mock(TeammateLookup.class);
	private final ViewerResolver resolver = new ViewerResolver(teammates);

	private static AuthUser user(long id, Role... roles) {
		return new AuthUser(id, "u" + id + "@example.com", "U" + id, null, Set.of(roles));
	}

	@Test
	void anonymous() {
		assertThat(resolver.resolve(null, 5).kind()).isEqualTo(Kind.ANONYMOUS);
	}

	@Test
	void selfBeatsEverything() {
		assertThat(resolver.resolve(user(5, Role.PLAYER, Role.ADMIN), 5).kind()).isEqualTo(Kind.SELF);
	}

	@Test
	void adminViewingSomeoneElse() {
		assertThat(resolver.resolve(user(1, Role.PLAYER, Role.ADMIN), 5).kind()).isEqualTo(Kind.ADMIN);
	}

	@Test
	void teammate() {
		when(teammates.areTeammates(1, 5)).thenReturn(true);
		assertThat(resolver.resolve(user(1, Role.PLAYER), 5).kind()).isEqualTo(Kind.TEAMMATE);
	}

	@Test
	void everyoneElseSignedInIsJustLoggedIn() {
		assertThat(resolver.resolve(user(1, Role.PLAYER), 5).kind()).isEqualTo(Kind.LOGGED_IN);
	}

	@Test
	void theDefaultLookupTreatsNobodyAsTeammate() {
		assertThat(new NoTeamsTeammateLookup().areTeammates(1, 2)).isFalse();
	}

}
