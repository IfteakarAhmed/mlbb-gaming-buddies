package com.mlbbgamingbuddies.backend.profile;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import com.mlbbgamingbuddies.backend.profile.domain.ContactVisibility;
import com.mlbbgamingbuddies.backend.profile.domain.GameRole;
import com.mlbbgamingbuddies.backend.profile.domain.RankTier;
import com.mlbbgamingbuddies.backend.profile.dto.ProfileRequest;
import com.mlbbgamingbuddies.backend.profile.dto.RankValue;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class ProfileRequestValidationTest {

	private static ValidatorFactory factory;
	private static Validator validator;

	@BeforeAll
	static void start() {
		factory = Validation.buildDefaultValidatorFactory();
		validator = factory.getValidator();
	}

	@AfterAll
	static void stop() {
		factory.close();
	}

	private static Set<String> invalidFields(ProfileRequest request) {
		return validator.validate(request).stream().map(ConstraintViolation::getPropertyPath).map(Object::toString)
				.collect(java.util.stream.Collectors.toSet());
	}

	private static ProfileRequest with(String ign, String id, String zone, List<Long> heroes, String bio, String fb, String wa,
			RankValue highest) {
		return new ProfileRequest(ign, id, zone, null, GameRole.GOLD, null, highest, new RankValue(RankTier.WARRIOR, 0),
				heroes, bio, fb, wa, ContactVisibility.PUBLIC);
	}

	private static ProfileRequest valid() {
		return ProfileFixtures.request();
	}

	@Test
	void aValidRequestHasNoViolations() {
		assertThat(validator.validate(valid())).isEmpty();
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = { "   ", "123456789012345678901234567890123" })
	void ignMustBePresentAndAtMost32Chars(String ign) {
		assertThat(invalidFields(with(ign, "12345678", "2001", List.of(1L, 2L, 3L), null, null, null,
				new RankValue(RankTier.MYTHIC, 1)))).contains("ign");
	}

	@Test
	void ignRejectsControlCharacters() {
		assertThat(invalidFields(with("bad\nname", "12345678", "2001", List.of(1L, 2L, 3L), null, null, null,
				new RankValue(RankTier.MYTHIC, 1)))).contains("ign");
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = { "1234", "1234567890123", "12a45678", "-12345678", "1234 5678" })
	void mlbbUserIdMustBe5To12Digits(String id) {
		assertThat(invalidFields(with("Ace", id, "2001", List.of(1L, 2L, 3L), null, null, null,
				new RankValue(RankTier.MYTHIC, 1)))).contains("mlbbUserId");
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = { "12", "1234567", "20a1", "-201" })
	void zoneIdMustBe3To6Digits(String zone) {
		assertThat(invalidFields(with("Ace", "12345678", zone, List.of(1L, 2L, 3L), null, null, null,
				new RankValue(RankTier.MYTHIC, 1)))).contains("zoneId");
	}

	@Test
	void favouriteHeroesMustBeThreeToFive() {
		RankValue rank = new RankValue(RankTier.MYTHIC, 1);
		assertThat(invalidFields(with("Ace", "12345678", "2001", List.of(1L, 2L), null, null, null, rank)))
				.contains("favouriteHeroIds");
		assertThat(invalidFields(with("Ace", "12345678", "2001", List.of(1L, 2L, 3L, 4L, 5L, 6L), null, null, null, rank)))
				.contains("favouriteHeroIds");
		assertThat(invalidFields(with("Ace", "12345678", "2001", null, null, null, null, rank))).contains("favouriteHeroIds");
		assertThat(invalidFields(with("Ace", "12345678", "2001", List.of(1L, 2L, 3L), null, null, null, rank))).isEmpty();
		assertThat(invalidFields(with("Ace", "12345678", "2001", List.of(1L, 2L, 3L, 4L, 5L), null, null, null, rank))).isEmpty();
	}

	@Test
	void starsMustBeInRange() {
		assertThat(invalidFields(with("Ace", "12345678", "2001", List.of(1L, 2L, 3L), null, null, null,
				new RankValue(RankTier.MYTHIC, -1)))).contains("highestRank.stars");
		assertThat(invalidFields(with("Ace", "12345678", "2001", List.of(1L, 2L, 3L), null, null, null,
				new RankValue(RankTier.MYTHIC, 1001)))).contains("highestRank.stars");
	}

	@Test
	void ranksAndMainRoleAreRequired() {
		ProfileRequest r = new ProfileRequest("Ace", "12345678", "2001", null, null, null, null, null, List.of(1L, 2L, 3L),
				null, null, null, null);
		assertThat(invalidFields(r)).contains("mainRole", "highestRank", "currentRank");
	}

	@ParameterizedTest
	@ValueSource(strings = { "javascript:alert(1)", "http://facebook.com/x", "https://evil.com/facebook.com/x",
			"https://facebook.com.evil.com/x", "https://facebook.com@evil.com/x", "https://notfacebook.com/x",
			"ftp://facebook.com/x", "facebook.com/x", "https://facebook.com/has space" })
	void facebookUrlMustBeAnHttpsFacebookLink(String url) {
		assertThat(invalidFields(with("Ace", "12345678", "2001", List.of(1L, 2L, 3L), null, url, null,
				new RankValue(RankTier.MYTHIC, 1)))).contains("facebookUrl");
	}

	@ParameterizedTest
	@ValueSource(strings = { "https://facebook.com/ace", "https://www.facebook.com/profile.php?id=100", "HTTPS://M.FACEBOOK.COM/ace",
			"https://fb.com/ace", "https://fb.me/ace", "https://facebook.com", "" })
	void facebookUrlAcceptsFacebookLinks(String url) {
		assertThat(invalidFields(with("Ace", "12345678", "2001", List.of(1L, 2L, 3L), null, url, null,
				new RankValue(RankTier.MYTHIC, 1)))).doesNotContain("facebookUrl");
	}

	@ParameterizedTest
	@ValueSource(strings = { "12345", "abc", "+12", "0171234", "+8801712345678901234" })
	void whatsappMustBeAValidNumber(String number) {
		assertThat(invalidFields(with("Ace", "12345678", "2001", List.of(1L, 2L, 3L), null, null, number,
				new RankValue(RankTier.MYTHIC, 1)))).contains("whatsapp");
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = { "01712345678", "+8801712345678", "+14155552671" })
	void whatsappIsOptionalButCheckedWhenGiven(String number) {
		assertThat(invalidFields(with("Ace", "12345678", "2001", List.of(1L, 2L, 3L), null, null, number,
				new RankValue(RankTier.MYTHIC, 1)))).doesNotContain("whatsapp");
	}

	@Test
	void bioIsCappedAt500() {
		assertThat(invalidFields(with("Ace", "12345678", "2001", List.of(1L, 2L, 3L), "x".repeat(501), null, null,
				new RankValue(RankTier.MYTHIC, 1)))).contains("bio");
		assertThat(invalidFields(with("Ace", "12345678", "2001", List.of(1L, 2L, 3L), "x".repeat(500), null, null,
				new RankValue(RankTier.MYTHIC, 1)))).doesNotContain("bio");
	}

	@Test
	void validReferenceRequestStaysValid() {
		assertThat(invalidFields(valid())).isEmpty();
	}

}
