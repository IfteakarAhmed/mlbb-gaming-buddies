package com.mlbbgamingbuddies.backend.hero;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "heroes")
public class Hero {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(name = "role_type", nullable = false)
	private RoleType roleType;

	@Column(name = "image_url")
	private String imageUrl;

	@Column(nullable = false)
	private boolean active;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Hero() {
	}

	public Hero(String name, RoleType roleType, String imageUrl, boolean active, Instant now) {
		this.name = name;
		this.roleType = roleType;
		this.imageUrl = imageUrl;
		this.active = active;
		this.createdAt = now;
		this.updatedAt = now;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public RoleType getRoleType() {
		return roleType;
	}

	public String getImageUrl() {
		return imageUrl;
	}

	public boolean isActive() {
		return active;
	}

	public void update(String name, RoleType roleType, String imageUrl, Instant now) {
		this.name = name;
		this.roleType = roleType;
		this.imageUrl = imageUrl;
		this.updatedAt = now;
	}

	public void setActive(boolean active, Instant now) {
		this.active = active;
		this.updatedAt = now;
	}

}
