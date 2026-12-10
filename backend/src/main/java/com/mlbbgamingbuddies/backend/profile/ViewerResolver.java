package com.mlbbgamingbuddies.backend.profile;

import org.springframework.stereotype.Component;

import com.mlbbgamingbuddies.backend.common.security.AuthUser;
import com.mlbbgamingbuddies.backend.user.domain.Role;

@Component
public class ViewerResolver {

	private final TeammateLookup teammates;

	public ViewerResolver(TeammateLookup teammates) {
		this.teammates = teammates;
	}

	/** @param viewer the signed-in user, or null for an anonymous visitor */
	public PlayerViewer resolve(AuthUser viewer, long profileUserId) {
		if (viewer == null) {
			return PlayerViewer.of(PlayerViewer.Kind.ANONYMOUS);
		}
		if (viewer.id() == profileUserId) {
			return PlayerViewer.of(PlayerViewer.Kind.SELF);
		}
		if (viewer.roles().contains(Role.ADMIN)) {
			return PlayerViewer.of(PlayerViewer.Kind.ADMIN);
		}
		if (teammates.areTeammates(viewer.id(), profileUserId)) {
			return PlayerViewer.of(PlayerViewer.Kind.TEAMMATE);
		}
		return PlayerViewer.of(PlayerViewer.Kind.LOGGED_IN);
	}

}
