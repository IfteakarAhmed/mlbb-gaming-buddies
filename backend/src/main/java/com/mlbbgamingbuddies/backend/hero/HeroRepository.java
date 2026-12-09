package com.mlbbgamingbuddies.backend.hero;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HeroRepository extends JpaRepository<Hero, Long> {

	List<Hero> findAllByActiveTrueOrderByNameAsc();

	List<Hero> findAllByOrderByNameAsc();

	Optional<Hero> findByNameIgnoreCase(String name);

}
