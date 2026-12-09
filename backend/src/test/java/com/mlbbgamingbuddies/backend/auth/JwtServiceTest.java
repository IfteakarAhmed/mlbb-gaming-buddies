package com.mlbbgamingbuddies.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class JwtServiceTest {

	@Test
	void roundTrip() {
		JwtService jwt = AuthTestSupport.serviceAt(AuthTestSupport.SECRET, Instant.now());
		assertThat(jwt.verify(jwt.issue(42))).contains(42L);
	}

	@Test
	void expiredTokenFailsVerification() {
		String old = AuthTestSupport.serviceAt(AuthTestSupport.SECRET, Instant.now().minusSeconds(8 * 24 * 3600L))
				.issue(42);
		assertThat(AuthTestSupport.serviceAt(AuthTestSupport.SECRET, Instant.now()).verify(old)).isEmpty();
	}

	@Test
	void wrongSecretFailsVerification() {
		String token = AuthTestSupport.serviceAt(AuthTestSupport.SECRET, Instant.now()).issue(42);
		JwtService other = AuthTestSupport.serviceAt("a-different-secret-a-different-secret-xx", Instant.now());
		assertThat(other.verify(token)).isEmpty();
	}

	@Test
	void shortOrMissingSecretFailsFast() {
		assertThatThrownBy(() -> AuthTestSupport.serviceAt("too-short", Instant.now()))
				.isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> AuthTestSupport.serviceAt(null, Instant.now()))
				.isInstanceOf(IllegalStateException.class);
	}

}
