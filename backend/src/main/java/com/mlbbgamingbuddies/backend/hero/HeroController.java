package com.mlbbgamingbuddies.backend.hero;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public hero catalogue. HTTP-cached: browsers/CDN reuse it for 5 minutes, then revalidate with the ETag. */
@RestController
@RequestMapping("/api/heroes")
public class HeroController {

	private static final CacheControl CACHE = CacheControl.maxAge(Duration.ofMinutes(5))
			.staleWhileRevalidate(Duration.ofMinutes(1)).cachePublic();

	private final HeroService heroes;

	public HeroController(HeroService heroes) {
		this.heroes = heroes;
	}

	@GetMapping
	public ResponseEntity<List<HeroResponse>> list(
			@RequestHeader(name = HttpHeaders.IF_NONE_MATCH, required = false) String ifNoneMatch) {
		List<HeroResponse> body = heroes.listActive().stream().map(HeroResponse::from).toList();
		String etag = etag(body);
		if (etag.equals(ifNoneMatch) || ("W/" + etag).equals(ifNoneMatch)) {
			return ResponseEntity.status(HttpStatus.NOT_MODIFIED).cacheControl(CACHE).eTag(etag).build();
		}
		return ResponseEntity.ok().cacheControl(CACHE).eTag(etag).body(body);
	}

	private static String etag(List<HeroResponse> body) {
		try {
			MessageDigest sha = MessageDigest.getInstance("SHA-256");
			for (HeroResponse h : body) {
				sha.update((h.id() + "|" + h.name() + "|" + h.roleType() + "|" + h.imageUrl() + "|" + h.active() + "\n")
						.getBytes(StandardCharsets.UTF_8));
			}
			return "\"" + HexFormat.of().formatHex(sha.digest(), 0, 12) + "\"";
		}
		catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

}
