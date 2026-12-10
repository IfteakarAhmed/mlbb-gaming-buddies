package com.mlbbgamingbuddies.backend.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CloudinaryPropertiesTest {

	@Test
	void parsesTheCloudinaryUrl() {
		CloudinaryProperties.Credentials c = new CloudinaryProperties("cloudinary://123:abc-DEF_1@my_cloud-name").credentials()
				.orElseThrow();

		assertThat(c.apiKey()).isEqualTo("123");
		assertThat(c.apiSecret()).isEqualTo("abc-DEF_1");
		assertThat(c.cloudName()).isEqualTo("my_cloud-name");
	}

	@Test
	void emptyOrMissingMeansNotConfigured() {
		assertThat(new CloudinaryProperties("").credentials()).isEmpty();
		assertThat(new CloudinaryProperties(null).credentials()).isEmpty();
		assertThat(new CloudinaryProperties("   ").credentials()).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "http://key:secret@cloud", "cloudinary://keyonly@cloud", "cloudinary://key:secret@", "cloudinary://:secret@cloud",
			"cloudinary://key:@cloud", "cloudinary://key:secret", "garbage", "cloudinary://k:s@cloud/path" })
	void malformedValuesFailFastWithoutEchoingTheSecret(String url) {
		assertThatThrownBy(() -> new CloudinaryProperties(url)).isInstanceOf(IllegalArgumentException.class)
				.satisfies(e -> assertThat(e.getMessage()).doesNotContain(url));
	}

	@Test
	void secretsNeverAppearInToString() {
		CloudinaryProperties props = new CloudinaryProperties("cloudinary://123:topsecret@cloud");

		assertThat(props.toString()).doesNotContain("topsecret").doesNotContain("123");
		assertThat(props.credentials().orElseThrow().toString()).doesNotContain("topsecret").doesNotContain("123");
	}

}
