package com.mlbbgamingbuddies.backend.user.domain;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "google_sub", nullable = false, unique = true)
	private String googleSub;

	@Column(nullable = false, unique = true)
	private String email;

	@Column(nullable = false)
	private String name;

	@Column(name = "avatar_url")
	private String avatarUrl;

	@Column(nullable = false)
	private boolean banned;

	@Column(name = "banned_reason")
	private String bannedReason;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Column(name = "last_login_at")
	private Instant lastLoginAt;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
	@Column(name = "role", nullable = false)
	@Enumerated(EnumType.STRING)
	private Set<Role> roles = EnumSet.of(Role.PLAYER);

	protected User() {
	}

	public User(String googleSub, String email, String name, String avatarUrl, Instant now) {
		this.googleSub = googleSub;
		this.email = email;
		this.name = name;
		this.avatarUrl = avatarUrl;
		this.createdAt = now;
		this.updatedAt = now;
	}

	public Long getId() {
		return id;
	}

	public String getGoogleSub() {
		return googleSub;
	}

	public String getEmail() {
		return email;
	}

	public String getName() {
		return name;
	}

	public String getAvatarUrl() {
		return avatarUrl;
	}

	public boolean isBanned() {
		return banned;
	}

	public String getBannedReason() {
		return bannedReason;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getLastLoginAt() {
		return lastLoginAt;
	}

	public Set<Role> getRoles() {
		return roles;
	}

	public boolean hasRole(Role role) {
		return roles.contains(role);
	}

	public void recordLogin(String email, String name, String avatarUrl, Instant now) {
		this.email = email;
		this.name = name;
		this.avatarUrl = avatarUrl;
		this.lastLoginAt = now;
		this.updatedAt = now;
	}

	public void ban(String reason, Instant now) {
		this.banned = true;
		this.bannedReason = reason;
		this.updatedAt = now;
	}

	public void unban(Instant now) {
		this.banned = false;
		this.bannedReason = null;
		this.updatedAt = now;
	}

	/** Replaces roles; PLAYER is always kept. */
	public void setRoles(Set<Role> newRoles, Instant now) {
		Set<Role> next = EnumSet.of(Role.PLAYER);
		next.addAll(newRoles);
		this.roles.clear();
		this.roles.addAll(next);
		this.updatedAt = now;
	}

	public void addRole(Role role, Instant now) {
		if (roles.add(role)) {
			this.updatedAt = now;
		}
	}

}
