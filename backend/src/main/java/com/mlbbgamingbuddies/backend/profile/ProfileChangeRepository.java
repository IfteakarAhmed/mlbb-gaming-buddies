package com.mlbbgamingbuddies.backend.profile;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.mlbbgamingbuddies.backend.profile.domain.ProfileChange;

public interface ProfileChangeRepository extends JpaRepository<ProfileChange, Long> {

	Page<ProfileChange> findByProfileUserIdOrderByChangedAtDescIdDesc(Long profileUserId, Pageable pageable);

}
