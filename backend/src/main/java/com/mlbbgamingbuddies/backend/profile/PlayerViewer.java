package com.mlbbgamingbuddies.backend.profile;

/** Who is looking at a profile. Decided once per request by {@link ViewerResolver}; the mapper does the filtering. */
public record PlayerViewer(Kind kind) {

	public enum Kind {
		ANONYMOUS, LOGGED_IN, TEAMMATE, ADMIN, SELF
	}

	public static PlayerViewer of(Kind kind) {
		return new PlayerViewer(kind);
	}

	public boolean isLoggedIn() {
		return kind != Kind.ANONYMOUS;
	}

	/** The viewer sits in the "team and admin" circle (the player themself counts). */
	public boolean isInnerCircle() {
		return kind == Kind.TEAMMATE || kind == Kind.ADMIN || kind == Kind.SELF;
	}

}
