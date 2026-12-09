package com.mlbbgamingbuddies.backend.hero;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/heroes")
public class AdminHeroController {

	private final HeroService heroes;

	public AdminHeroController(HeroService heroes) {
		this.heroes = heroes;
	}

	/** All heroes including inactive ones. */
	@GetMapping
	@PreAuthorize("hasRole('ADMIN')")
	public List<HeroResponse> list() {
		return heroes.listAll().stream().map(HeroResponse::from).toList();
	}

	@PostMapping
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<HeroResponse> create(@Valid @RequestBody HeroRequest request) {
		HeroResponse created = HeroResponse.from(heroes.create(request));
		return ResponseEntity.created(URI.create("/api/admin/heroes/" + created.id())).body(created);
	}

	@PutMapping("/{id}")
	@PreAuthorize("hasRole('ADMIN')")
	public HeroResponse update(@PathVariable long id, @Valid @RequestBody HeroRequest request) {
		return HeroResponse.from(heroes.update(id, request));
	}

	@PostMapping("/{id}/deactivate")
	@PreAuthorize("hasRole('ADMIN')")
	public HeroResponse deactivate(@PathVariable long id) {
		return HeroResponse.from(heroes.setActive(id, false));
	}

	@PostMapping("/{id}/activate")
	@PreAuthorize("hasRole('ADMIN')")
	public HeroResponse activate(@PathVariable long id) {
		return HeroResponse.from(heroes.setActive(id, true));
	}

}
