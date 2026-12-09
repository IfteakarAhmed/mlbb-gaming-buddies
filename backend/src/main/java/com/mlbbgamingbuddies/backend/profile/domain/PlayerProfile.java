package com.mlbbgamingbuddies.backend.profile.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.mlbbgamingbuddies.backend.hero.Hero;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

/** A player's permanent profile. The id is the owning user's id (one profile per user). */
@Entity
@Table(name = "player_profiles")
public class PlayerProfile {

	@Id
	@Column(name = "user_id")
	private Long userId;

	@Column(nullable = false)
	private String ign;

	@Column(name = "mlbb_user_id", nullable = false)
	private String mlbbUserId;

	@Column(name = "zone_id", nullable = false)
	private String zoneId;

	@Column(name = "zone_public", nullable = false)
	private boolean zonePublic = true;

	@Enumerated(EnumType.STRING)
	@Column(name = "main_role", nullable = false)
	private GameRole mainRole;

	@Enumerated(EnumType.STRING)
	@Column(name = "secondary_role")
	private GameRole secondaryRole;

	@Enumerated(EnumType.STRING)
	@Column(name = "highest_rank_tier", nullable = false)
	private RankTier highestRankTier;

	@Column(name = "highest_rank_stars", nullable = false)
	private int highestRankStars;

	@Enumerated(EnumType.STRING)
	@Column(name = "current_rank_tier", nullable = false)
	private RankTier currentRankTier;

	@Column(name = "current_rank_stars", nullable = false)
	private int currentRankStars;

	private String bio;

	@Column(name = "facebook_url")
	private String facebookUrl;

	private String whatsapp;

	@Enumerated(EnumType.STRING)
	@Column(name = "contact_visibility", nullable = false)
	private ContactVisibility contactVisibility = ContactVisibility.LOGGED_IN;

	@Column(name = "avatar_url")
	private String avatarUrl;

	@ManyToMany
	@JoinTable(name = "player_fav_heroes", joinColumns = @JoinColumn(name = "profile_user_id"),
			inverseJoinColumns = @JoinColumn(name = "hero_id"))
	@OrderColumn(name = "sort_order")
	private List<Hero> favouriteHeroes = new ArrayList<>();

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected PlayerProfile() {
	}

	public PlayerProfile(long userId, Instant now) {
		this.userId = userId;
		this.createdAt = now;
		this.updatedAt = now;
	}

	/** Overwrites the editable identity, role, rank and contact fields. Callers pass already-trimmed values. */
	public void apply(String ign, String mlbbUserId, String zoneId, GameRole mainRole, GameRole secondaryRole,
			RankTier highestTier, int highestStars, RankTier currentTier, int currentStars, String bio,
			String facebookUrl, String whatsapp, Instant now) {
		this.ign = ign;
		this.mlbbUserId = mlbbUserId;
		this.zoneId = zoneId;
		this.mainRole = mainRole;
		this.secondaryRole = secondaryRole;
		this.highestRankTier = highestTier;
		this.highestRankStars = highestStars;
		this.currentRankTier = currentTier;
		this.currentRankStars = currentStars;
		this.bio = bio;
		this.facebookUrl = facebookUrl;
		this.whatsapp = whatsapp;
		this.updatedAt = now;
	}

	public void replaceFavouriteHeroes(List<Hero> heroes) {
		favouriteHeroes.clear();
		favouriteHeroes.addAll(heroes);
	}

	public void setZonePublic(boolean zonePublic) {
		this.zonePublic = zonePublic;
	}

	public void setContactVisibility(ContactVisibility contactVisibility) {
		this.contactVisibility = contactVisibility;
	}

	public void setAvatarUrl(String avatarUrl, Instant now) {
		this.avatarUrl = avatarUrl;
		this.updatedAt = now;
	}

	public Long getUserId() {
		return userId;
	}

	public String getIgn() {
		return ign;
	}

	public String getMlbbUserId() {
		return mlbbUserId;
	}

	public String getZoneId() {
		return zoneId;
	}

	public boolean isZonePublic() {
		return zonePublic;
	}

	public GameRole getMainRole() {
		return mainRole;
	}

	public GameRole getSecondaryRole() {
		return secondaryRole;
	}

	public RankTier getHighestRankTier() {
		return highestRankTier;
	}

	public int getHighestRankStars() {
		return highestRankStars;
	}

	public RankTier getCurrentRankTier() {
		return currentRankTier;
	}

	public int getCurrentRankStars() {
		return currentRankStars;
	}

	public String getBio() {
		return bio;
	}

	public String getFacebookUrl() {
		return facebookUrl;
	}

	public String getWhatsapp() {
		return whatsapp;
	}

	public ContactVisibility getContactVisibility() {
		return contactVisibility;
	}

	public String getAvatarUrl() {
		return avatarUrl;
	}

	public List<Hero> getFavouriteHeroes() {
		return favouriteHeroes;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

}
