package com.mlbbgamingbuddies.backend.profile;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mlbbgamingbuddies.backend.profile.domain.PlayerProfile;

public interface PlayerProfileRepository extends JpaRepository<PlayerProfile, Long> {

	boolean existsByMlbbUserIdAndZoneIdAndUserIdNot(String mlbbUserId, String zoneId, Long userId);

}
