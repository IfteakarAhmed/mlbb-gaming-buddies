package com.mlbbgamingbuddies.backend.hero;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Loads {@code seed/heroes.json} at startup. Only inserts names that are missing, so heroes edited or deactivated
 * through the admin API are never overwritten and restarts are harmless.
 */
@Component
public class HeroSeeder implements ApplicationRunner {

	static final String SEED_PATH = "seed/heroes.json";
	private static final Logger log = LoggerFactory.getLogger(HeroSeeder.class);

	/** One entry of the seed file. */
	public record SeedHero(String name, RoleType roleType, String imageUrl, Boolean active) {
	}

	private final HeroRepository heroes;
	private final JsonMapper mapper;
	private final Clock clock;

	public HeroSeeder(HeroRepository heroes, JsonMapper mapper, Clock clock) {
		this.heroes = heroes;
		this.mapper = mapper;
		this.clock = clock;
	}

	@Override
	public void run(ApplicationArguments args) throws IOException {
		int inserted = seed();
		log.info("Hero seed: {} inserted", inserted);
	}

	@Transactional
	public int seed() throws IOException {
		int inserted = 0;
		for (SeedHero s : read()) {
			if (heroes.findByNameIgnoreCase(s.name().trim()).isEmpty()) {
				heroes.save(new Hero(s.name().trim(), s.roleType(), s.imageUrl(), s.active() == null || s.active(),
						clock.instant()));
				inserted++;
			}
		}
		return inserted;
	}

	List<SeedHero> read() throws IOException {
		try (InputStream in = new ClassPathResource(SEED_PATH).getInputStream()) {
			return mapper.readValue(in, new TypeReference<List<SeedHero>>() {
			});
		}
	}

}
