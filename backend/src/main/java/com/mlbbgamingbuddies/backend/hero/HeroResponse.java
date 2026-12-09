package com.mlbbgamingbuddies.backend.hero;

public record HeroResponse(long id, String name, RoleType roleType, String imageUrl, boolean active) {

	public static HeroResponse from(Hero h) {
		return new HeroResponse(h.getId(), h.getName(), h.getRoleType(), h.getImageUrl(), h.isActive());
	}

}
