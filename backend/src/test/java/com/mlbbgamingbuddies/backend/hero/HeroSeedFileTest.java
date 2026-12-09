package com.mlbbgamingbuddies.backend.hero;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Guards the committed seed file, so a bad regenerated heroes.json fails CI instead of failing at startup. */
class HeroSeedFileTest {

	private final List<HeroSeeder.SeedHero> seed = load();

	private static List<HeroSeeder.SeedHero> load() {
		try (InputStream in = new ClassPathResource(HeroSeeder.SEED_PATH).getInputStream()) {
			return JsonMapper.builder().build().readValue(in, new TypeReference<List<HeroSeeder.SeedHero>>() {
			});
		}
		catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	@Test
	void isNotEmptyAndEveryEntryIsComplete() {
		assertThat(seed).isNotEmpty();
		assertThat(seed).allSatisfy(h -> {
			assertThat(h.name()).isNotBlank();
			assertThat(h.roleType()).isNotNull();
			if (h.imageUrl() != null) {
				assertThat(h.imageUrl()).startsWith("https://");
			}
		});
	}

	@Test
	void namesAreUniqueIgnoringCase() {
		assertThat(seed.stream().map(h -> h.name().trim().toLowerCase(Locale.ROOT))).doesNotHaveDuplicates();
	}

}
