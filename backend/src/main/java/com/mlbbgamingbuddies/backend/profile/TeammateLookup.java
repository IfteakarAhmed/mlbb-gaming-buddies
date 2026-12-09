package com.mlbbgamingbuddies.backend.profile;

/** Answers "do these two users play in the same team?". The team phase provides the real implementation. */
public interface TeammateLookup {

	boolean areTeammates(long userId, long otherUserId);

}
