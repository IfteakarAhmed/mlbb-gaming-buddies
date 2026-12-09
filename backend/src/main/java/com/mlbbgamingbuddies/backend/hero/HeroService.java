package com.mlbbgamingbuddies.backend.hero;

import java.time.Clock;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Heroes are never deleted (pick/ban and stats rows will reference them): they are deactivated instead. */
@Service
public class HeroService {

	private final HeroRepository heroes;
	private final Clock clock;

	public HeroService(HeroRepository heroes, Clock clock) {
		this.heroes = heroes;
		this.clock = clock;
	}

	@Transactional(readOnly = true)
	public List<Hero> listActive() {
		return heroes.findAllByActiveTrueOrderByNameAsc();
	}

	@Transactional(readOnly = true)
	public List<Hero> listAll() {
		return heroes.findAllByOrderByNameAsc();
	}

	@Transactional
	public Hero create(HeroRequest request) {
		String name = request.name().trim();
		if (heroes.findByNameIgnoreCase(name).isPresent()) {
			throw nameTaken(name);
		}
		boolean active = request.active() == null || request.active();
		return heroes.save(new Hero(name, request.roleType(), blankToNull(request.imageUrl()), active, clock.instant()));
	}

	@Transactional
	public Hero update(long id, HeroRequest request) {
		Hero hero = get(id);
		String name = request.name().trim();
		heroes.findByNameIgnoreCase(name).filter(other -> !other.getId().equals(id)).ifPresent(other -> {
			throw nameTaken(name);
		});
		var now = clock.instant();
		hero.update(name, request.roleType(), blankToNull(request.imageUrl()), now);
		if (request.active() != null) {
			hero.setActive(request.active(), now);
		}
		return hero;
	}

	@Transactional
	public Hero setActive(long id, boolean active) {
		Hero hero = get(id);
		hero.setActive(active, clock.instant());
		return hero;
	}

	private Hero get(long id) {
		return heroes.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Hero not found"));
	}

	private static ResponseStatusException nameTaken(String name) {
		return new ResponseStatusException(HttpStatus.CONFLICT, "A hero named '" + name + "' already exists");
	}

	private static String blankToNull(String s) {
		return s == null || s.isBlank() ? null : s.trim();
	}

}
