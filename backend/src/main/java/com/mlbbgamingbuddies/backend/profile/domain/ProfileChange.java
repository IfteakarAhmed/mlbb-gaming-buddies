package com.mlbbgamingbuddies.backend.profile.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** One recorded edit of a sensitive profile field (IGN, ID, zone, rank). Append-only. */
@Entity
@Table(name = "profile_changes")
public class ProfileChange {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "profile_user_id", nullable = false)
	private Long profileUserId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private ChangeField field;

	@Column(name = "old_value")
	private String oldValue;

	@Column(name = "new_value")
	private String newValue;

	@Column(name = "changed_at", nullable = false)
	private Instant changedAt;

	protected ProfileChange() {
	}

	public ProfileChange(long profileUserId, ChangeField field, String oldValue, String newValue, Instant changedAt) {
		this.profileUserId = profileUserId;
		this.field = field;
		this.oldValue = oldValue;
		this.newValue = newValue;
		this.changedAt = changedAt;
	}

	public Long getId() {
		return id;
	}

	public Long getProfileUserId() {
		return profileUserId;
	}

	public ChangeField getField() {
		return field;
	}

	public String getOldValue() {
		return oldValue;
	}

	public String getNewValue() {
		return newValue;
	}

	public Instant getChangedAt() {
		return changedAt;
	}

}
