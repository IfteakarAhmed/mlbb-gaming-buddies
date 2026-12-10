package com.mlbbgamingbuddies.backend.media;

import java.util.Optional;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Settings under {@code app.cloudinary}. {@code url} is Cloudinary's {@code cloudinary://<key>:<secret>@<cloud>}. */
@ConfigurationProperties("app.cloudinary")
public record CloudinaryProperties(String url) {

	public CloudinaryProperties {
		url = url == null ? "" : url.trim();
		if (!url.isEmpty() && parse(url).isEmpty()) {
			// Never echo the value: it contains the API secret.
			throw new IllegalArgumentException("app.cloudinary.url must look like cloudinary://<key>:<secret>@<cloud>");
		}
	}

	public record Credentials(String cloudName, String apiKey, String apiSecret) {

		@Override
		public String toString() {
			return "Credentials[cloudName=" + cloudName + ", apiKey=***, apiSecret=***]";
		}

	}

	/** Empty when uploads are not configured. */
	public Optional<Credentials> credentials() {
		return url.isEmpty() ? Optional.empty() : parse(url);
	}

	@Override
	public String toString() {
		return "CloudinaryProperties[configured=" + !url.isEmpty() + "]";
	}

	private static Optional<Credentials> parse(String url) {
		String prefix = "cloudinary://";
		if (!url.startsWith(prefix)) {
			return Optional.empty();
		}
		String rest = url.substring(prefix.length());
		int at = rest.lastIndexOf('@');
		if (at < 1 || at == rest.length() - 1) {
			return Optional.empty();
		}
		String userInfo = rest.substring(0, at);
		String cloud = rest.substring(at + 1);
		int colon = userInfo.indexOf(':');
		if (colon < 1 || colon == userInfo.length() - 1 || cloud.contains("/")) {
			return Optional.empty();
		}
		return Optional.of(new Credentials(cloud, userInfo.substring(0, colon), userInfo.substring(colon + 1)));
	}

}
