package com.mlbbgamingbuddies.backend.profile.dto;

import java.time.Instant;

import com.mlbbgamingbuddies.backend.profile.domain.ChangeField;
import com.mlbbgamingbuddies.backend.profile.domain.ProfileChange;

public record ProfileChangeResponse(long id, ChangeField field, String oldValue, String newValue, Instant changedAt) {

	public static ProfileChangeResponse from(ProfileChange c) {
		return new ProfileChangeResponse(c.getId(), c.getField(), c.getOldValue(), c.getNewValue(), c.getChangedAt());
	}

}
