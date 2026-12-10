package com.mlbbgamingbuddies.backend.media;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/** Minimal Cloudinary Admin API access (check and delete an uploaded image), authenticated with the API key and secret. */
@Component
public class CloudinaryClient {

	private static final String BASE = "https://api.cloudinary.com/v1_1/";
	private static final ParameterizedTypeReference<Map<String, Object>> JSON = new ParameterizedTypeReference<>() {
	};

	/** What Cloudinary reports about a stored image. */
	public record StoredImage(String publicId, String format, long version, long bytes) {
	}

	private final RestClient.Builder builder;

	@Autowired
	public CloudinaryClient() {
		this(RestClient.builder().requestFactory(new JdkClientHttpRequestFactory(
				HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build())));
	}

	/** For tests: lets them bind a mock server to the builder. */
	CloudinaryClient(RestClient.Builder builder) {
		this.builder = builder;
	}

	public Optional<StoredImage> find(CloudinaryProperties.Credentials creds, String publicId) {
		try {
			Map<String, Object> body = client(creds).get().uri(u -> u.path("/resources/image/upload/" + publicId).build()).retrieve().body(JSON);
			if (body == null) {
				return Optional.empty();
			}
			return Optional.of(new StoredImage(String.valueOf(body.get("public_id")), String.valueOf(body.get("format")),
					((Number) body.get("version")).longValue(), ((Number) body.get("bytes")).longValue()));
		}
		catch (RestClientException e) {
			if (isNotFound(e)) {
				return Optional.empty();
			}
			throw unavailable(e);
		}
	}

	public void delete(CloudinaryProperties.Credentials creds, String publicId) {
		try {
			client(creds).delete().uri(u -> u.path("/resources/image/upload")
					.queryParam("public_ids", publicId).queryParam("invalidate", "true").build()).retrieve().toBodilessEntity();
		}
		catch (RestClientException e) {
			throw unavailable(e);
		}
	}

	private RestClient client(CloudinaryProperties.Credentials creds) {
		return builder.clone().baseUrl(BASE + creds.cloudName())
				.defaultHeaders(h -> h.setBasicAuth(creds.apiKey(), creds.apiSecret())).build();
	}

	private static boolean isNotFound(RestClientException e) {
		return e instanceof org.springframework.web.client.HttpClientErrorException h && h.getStatusCode().value() == 404;
	}

	private static ResponseStatusException unavailable(RestClientException e) {
		// Do not attach the cause: its message can include the request URL.
		return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Image service is not reachable right now");
	}

}
