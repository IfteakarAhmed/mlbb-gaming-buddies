package com.mlbbgamingbuddies.backend.profile.domain;

/** Who may see a player's Facebook and WhatsApp. */
public enum ContactVisibility {
	/** Everyone, including anonymous visitors. */
	PUBLIC,
	/** Any signed-in user. */
	LOGGED_IN,
	/** Teammates, admins and the player. */
	TEAM_AND_ADMIN
}
