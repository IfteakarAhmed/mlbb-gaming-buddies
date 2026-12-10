package com.mlbbgamingbuddies.backend.profile;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PhoneNumbersTest {

	@ParameterizedTest
	@CsvSource({
			"01712345678, +8801712345678",
			"017-1234 5678, +8801712345678",
			"+8801712345678, +8801712345678",
			"+880 1712-345678, +8801712345678",
			"+14155552671, +14155552671",
			"' +44 7911 123456 ', +447911123456"
	})
	void normalizesValidNumbers(String input, String expected) {
		assertThat(PhoneNumbers.normalize(input)).contains(expected);
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "abc", "12345", "01212345678", "0171234567", "8801712345678", "+0123456789",
			"+1234567", "+1234567890123456", "++8801712345678", "+88017123456a8", "javascript:alert(1)", "01712345678 ext 5" })
	void rejectsInvalidNumbers(String input) {
		assertThat(PhoneNumbers.normalize(input)).isEmpty();
	}

	@org.junit.jupiter.api.Test
	void nullIsEmpty() {
		assertThat(PhoneNumbers.normalize(null)).isEmpty();
	}

	@org.junit.jupiter.api.Test
	void digitsDropThePlus() {
		assertThat(PhoneNumbers.digits("+8801712345678")).isEqualTo("8801712345678");
	}

}
