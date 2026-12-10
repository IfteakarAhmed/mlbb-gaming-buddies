package com.mlbbgamingbuddies.backend.profile;

import org.springframework.stereotype.Component;

/**
 * Placeholder until teams exist: nobody is a teammate, so TEAM_AND_ADMIN contacts stay limited to the player and admins
 * (the safe direction). The team phase deletes this class and implements {@link TeammateLookup} for real.
 */
@Component
class NoTeamsTeammateLookup implements TeammateLookup {

	@Override
	public boolean areTeammates(long userId, long otherUserId) {
		return false;
	}

}
