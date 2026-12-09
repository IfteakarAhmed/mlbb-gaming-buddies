package com.mlbbgamingbuddies.backend.hero;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class HeroServiceTest {

	private final HeroRepository repo = mock(HeroRepository.class);
	private final Clock clock = Clock.fixed(Instant.parse("2026-12-10T00:00:00Z"), ZoneOffset.UTC);
	private final HeroService service = new HeroService(repo, clock);

	private static Hero hero(long id, String name) {
		Hero h = new Hero(name, RoleType.MAGE, null, true, Instant.EPOCH);
		org.springframework.test.util.ReflectionTestUtils.setField(h, "id", id);
		return h;
	}

	@Test
	void createTrimsNameAndDefaultsToActive() {
		when(repo.findByNameIgnoreCase("Zhask")).thenReturn(Optional.empty());
		when(repo.save(any(Hero.class))).thenAnswer(i -> i.getArgument(0));

		Hero created = service.create(new HeroRequest("  Zhask ", RoleType.MAGE, " ", null));

		assertThat(created.getName()).isEqualTo("Zhask");
		assertThat(created.isActive()).isTrue();
		assertThat(created.getImageUrl()).isNull();
	}

	@Test
	void createRejectsDuplicateNameIgnoringCase() {
		when(repo.findByNameIgnoreCase("layla")).thenReturn(Optional.of(hero(1, "Layla")));

		assertThatThrownBy(() -> service.create(new HeroRequest("layla", RoleType.MARKSMAN, null, null)))
				.isInstanceOfSatisfying(ResponseStatusException.class,
						e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
	}

	@Test
	void updateMayKeepItsOwnName() {
		Hero layla = hero(1, "Layla");
		when(repo.findById(1L)).thenReturn(Optional.of(layla));
		when(repo.findByNameIgnoreCase("LAYLA")).thenReturn(Optional.of(layla));

		Hero updated = service.update(1, new HeroRequest("LAYLA", RoleType.MARKSMAN, "https://x.test/l.png", false));

		assertThat(updated.getName()).isEqualTo("LAYLA");
		assertThat(updated.getRoleType()).isEqualTo(RoleType.MARKSMAN);
		assertThat(updated.isActive()).isFalse();
	}

	@Test
	void updateRejectsNameOfAnotherHero() {
		when(repo.findById(1L)).thenReturn(Optional.of(hero(1, "Layla")));
		when(repo.findByNameIgnoreCase("Miya")).thenReturn(Optional.of(hero(2, "Miya")));

		assertThatThrownBy(() -> service.update(1, new HeroRequest("Miya", RoleType.MARKSMAN, null, null)))
				.isInstanceOfSatisfying(ResponseStatusException.class,
						e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
	}

	@Test
	void updateWithoutActiveLeavesActiveUnchanged() {
		Hero h = hero(1, "Layla");
		h.setActive(false, Instant.EPOCH);
		when(repo.findById(1L)).thenReturn(Optional.of(h));
		when(repo.findByNameIgnoreCase("Layla")).thenReturn(Optional.of(h));

		assertThat(service.update(1, new HeroRequest("Layla", RoleType.MARKSMAN, null, null)).isActive()).isFalse();
	}

	@Test
	void missingHeroIsNotFound() {
		when(repo.findById(9L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.setActive(9, false)).isInstanceOfSatisfying(ResponseStatusException.class,
				e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
	}

	@Test
	void deactivateAndActivateToggleFlag() {
		Hero h = hero(1, "Layla");
		when(repo.findById(1L)).thenReturn(Optional.of(h));

		assertThat(service.setActive(1, false).isActive()).isFalse();
		assertThat(service.setActive(1, true).isActive()).isTrue();
		verify(repo, org.mockito.Mockito.never()).delete(any(Hero.class));
	}

}
