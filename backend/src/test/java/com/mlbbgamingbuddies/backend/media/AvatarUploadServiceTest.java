package com.mlbbgamingbuddies.backend.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import com.mlbbgamingbuddies.backend.media.dto.AvatarSignatureRequest;
import com.mlbbgamingbuddies.backend.media.dto.AvatarSignatureResponse;

class AvatarUploadServiceTest {

	private static final String URL = "cloudinary://123456789:test-api-secret@demo-cloud";
	private static final String RESOURCE = "https://api.cloudinary.com/v1_1/demo-cloud/resources/image/upload/mlbb/avatars/user-7";
	private static final String BASIC = "Basic " + Base64.getEncoder().encodeToString("123456789:test-api-secret".getBytes());

	MockRestServiceServer server;
	AvatarUploadService service;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();
		service = new AvatarUploadService(new CloudinaryProperties(URL), new CloudinaryClient(builder),
				Clock.fixed(Instant.ofEpochSecond(1_700_000_000L), ZoneOffset.UTC));
	}

	private static ResponseStatusException thrown(Throwable t, HttpStatus expected) {
		assertThat(t).isInstanceOf(ResponseStatusException.class);
		assertThat(((ResponseStatusException) t).getStatusCode().value()).isEqualTo(expected.value());
		return (ResponseStatusException) t;
	}

	private static String stored(String format, long version, long bytes) {
		return "{\"public_id\":\"mlbb/avatars/user-7\",\"format\":\"" + format + "\",\"version\":" + version + ",\"bytes\":" + bytes
				+ ",\"width\":512,\"height\":512,\"secure_url\":\"https://res.cloudinary.com/demo-cloud/x\"}";
	}

	// ---- signature ----

	@Test
	void signsAnUploadPinnedToTheUsersOwnPublicId() {
		AvatarSignatureResponse r = service.sign(7, new AvatarSignatureRequest("image/png", 100_000));

		assertThat(r.cloudName()).isEqualTo("demo-cloud");
		assertThat(r.apiKey()).isEqualTo("123456789");
		assertThat(r.uploadUrl()).isEqualTo("https://api.cloudinary.com/v1_1/demo-cloud/image/upload");
		assertThat(r.timestamp()).isEqualTo(1_700_000_000L);
		assertThat(r.maxBytes()).isEqualTo(2L * 1024 * 1024);
		assertThat(r.params()).containsEntry("public_id", "mlbb/avatars/user-7").containsEntry("overwrite", "true")
				.containsEntry("allowed_formats", "jpg,png,webp").containsEntry("transformation", "c_limit,w_512,h_512");
		// The secret itself never leaves the server.
		assertThat(r.toString()).doesNotContain("test-api-secret");
	}

	@Test
	void signatureForTheCanonicalParametersMatchesAnIndependentSha1() {
		// printf 'allowed_formats=jpg,png,webp&invalidate=true&overwrite=true&public_id=mlbb/avatars/user-7&timestamp=1700000000
		//   &transformation=c_limit,w_512,h_512test-api-secret' | sha1sum
		AvatarSignatureResponse r = service.sign(7, new AvatarSignatureRequest("image/webp", 1));

		assertThat(r.signature()).isEqualTo("6a8b95ec16ee2c2d2b5e6a0300cf83b0c5d2d276");
	}

	@Test
	void eachUserGetsADifferentPublicId() {
		assertThat(service.sign(7, new AvatarSignatureRequest("image/png", 1)).params().get("public_id"))
				.isNotEqualTo(service.sign(8, new AvatarSignatureRequest("image/png", 1)).params().get("public_id"));
	}

	@Test
	void jpegPngAndWebpAreAccepted() {
		for (String type : new String[] { "image/jpeg", "image/png", "image/webp", "IMAGE/PNG" }) {
			assertThat(service.sign(7, new AvatarSignatureRequest(type, 1000)).signature()).isNotBlank();
		}
	}

	@Test
	void otherContentTypesAreRefusedBeforeAnythingIsSigned() {
		for (String type : new String[] { "image/gif", "image/svg+xml", "application/pdf", "text/html", "image/bmp", "video/mp4" }) {
			assertThatThrownBy(() -> service.sign(7, new AvatarSignatureRequest(type, 1000)))
					.satisfies(t -> thrown(t, HttpStatus.BAD_REQUEST));
		}
	}

	@Test
	void oversizedFilesAreRefused() {
		assertThat(service.sign(7, new AvatarSignatureRequest("image/png", 2L * 1024 * 1024)).signature()).isNotBlank();
		assertThatThrownBy(() -> service.sign(7, new AvatarSignatureRequest("image/png", 2L * 1024 * 1024 + 1)))
				.satisfies(t -> thrown(t, HttpStatus.BAD_REQUEST));
	}

	@Test
	void notConfiguredAnswers503() {
		AvatarUploadService off = new AvatarUploadService(new CloudinaryProperties(""), new CloudinaryClient(), Clock.systemUTC());

		assertThatThrownBy(() -> off.sign(7, new AvatarSignatureRequest("image/png", 1)))
				.satisfies(t -> thrown(t, HttpStatus.SERVICE_UNAVAILABLE));
		assertThatThrownBy(() -> off.confirm(7, 1)).satisfies(t -> thrown(t, HttpStatus.SERVICE_UNAVAILABLE));
	}

	// ---- confirm ----

	@Test
	void confirmBuildsTheUrlItselfFromWhatCloudinaryReports() {
		server.expect(requestTo(RESOURCE)).andExpect(method(HttpMethod.GET)).andExpect(header("Authorization", BASIC))
				.andRespond(withSuccess(stored("png", 1234, 50_000), MediaType.APPLICATION_JSON));

		String url = service.confirm(7, 1234);

		assertThat(url).isEqualTo("https://res.cloudinary.com/demo-cloud/image/upload/v1234/mlbb/avatars/user-7.png");
		server.verify();
	}

	@Test
	void confirmRefusesAndDeletesAnOversizedUpload() {
		server.expect(requestTo(RESOURCE)).andRespond(withSuccess(stored("png", 1234, 3_000_000), MediaType.APPLICATION_JSON));
		server.expect(method(HttpMethod.DELETE)).andExpect(queryParam("public_ids", "mlbb/avatars/user-7"))
				.andExpect(queryParam("invalidate", "true")).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> service.confirm(7, 1234)).satisfies(t -> thrown(t, HttpStatus.UNPROCESSABLE_ENTITY));
		server.verify();
	}

	@Test
	void confirmRefusesAndDeletesAWrongFormat() {
		server.expect(requestTo(RESOURCE)).andRespond(withSuccess(stored("gif", 1234, 1000), MediaType.APPLICATION_JSON));
		server.expect(method(HttpMethod.DELETE)).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> service.confirm(7, 1234)).satisfies(t -> thrown(t, HttpStatus.UNPROCESSABLE_ENTITY));
		server.verify();
	}

	@Test
	void confirmRefusesAStaleVersion() {
		server.expect(requestTo(RESOURCE)).andRespond(withSuccess(stored("png", 2000, 1000), MediaType.APPLICATION_JSON));

		assertThatThrownBy(() -> service.confirm(7, 1999)).satisfies(t -> thrown(t, HttpStatus.UNPROCESSABLE_ENTITY));
	}

	@Test
	void confirmWithNothingUploadedIs422() {
		server.expect(requestTo(RESOURCE)).andRespond(withStatus(HttpStatus.NOT_FOUND));

		assertThatThrownBy(() -> service.confirm(7, 1)).satisfies(t -> thrown(t, HttpStatus.UNPROCESSABLE_ENTITY));
	}

	@Test
	void cloudinaryDownIs502AndLeaksNothing() {
		server.expect(requestTo(RESOURCE)).andRespond(withServerError());

		assertThatThrownBy(() -> service.confirm(7, 1)).satisfies(t -> {
			ResponseStatusException e = thrown(t, HttpStatus.BAD_GATEWAY);
			assertThat(e.getReason()).doesNotContain("cloudinary.com").doesNotContain("test-api-secret");
			assertThat(e.getCause()).isNull();
		});
	}

	// ---- remove ----

	@Test
	void removeDeletesTheUsersImageAndToleratesFailure() {
		server.expect(method(HttpMethod.DELETE)).andExpect(queryParam("public_ids", "mlbb/avatars/user-7"))
				.andRespond(withServerError());

		service.remove(7); // must not throw

		server.verify();
	}

	@Test
	void removeWhenNotConfiguredDoesNothing() {
		new AvatarUploadService(new CloudinaryProperties(""), new CloudinaryClient(), Clock.systemUTC()).remove(7);
	}

}
