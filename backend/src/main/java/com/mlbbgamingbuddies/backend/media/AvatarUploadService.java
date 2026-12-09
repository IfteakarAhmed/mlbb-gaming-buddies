package com.mlbbgamingbuddies.backend.media;

import java.time.Clock;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.mlbbgamingbuddies.backend.media.CloudinaryClient.StoredImage;
import com.mlbbgamingbuddies.backend.media.CloudinaryProperties.Credentials;
import com.mlbbgamingbuddies.backend.media.dto.AvatarSignatureRequest;
import com.mlbbgamingbuddies.backend.media.dto.AvatarSignatureResponse;

/**
 * Avatar uploads go from the browser straight to Cloudinary with a signature we issue. The signature pins the file to
 * one public id per user, restricts formats and resizes on arrival. After the upload the server re-checks the stored
 * image and builds the avatar URL itself, so a client can never store an arbitrary URL.
 */
@Service
public class AvatarUploadService {

	public static final long MAX_BYTES = 2L * 1024 * 1024;
	static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
	static final Set<String> ALLOWED_FORMATS = Set.of("jpg", "png", "webp");

	private static final Logger log = LoggerFactory.getLogger(AvatarUploadService.class);

	private final CloudinaryProperties props;
	private final CloudinaryClient client;
	private final Clock clock;

	public AvatarUploadService(CloudinaryProperties props, CloudinaryClient client, Clock clock) {
		this.props = props;
		this.client = client;
		this.clock = clock;
	}

	public static String publicIdFor(long userId) {
		return "mlbb/avatars/user-" + userId;
	}

	public AvatarSignatureResponse sign(long userId, AvatarSignatureRequest request) {
		Credentials creds = credentials();
		if (!ALLOWED_CONTENT_TYPES.contains(request.contentType().toLowerCase())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only JPEG, PNG or WebP images are allowed");
		}
		if (request.sizeBytes() > MAX_BYTES) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image is too large (max 2 MB)");
		}
		long timestamp = clock.instant().getEpochSecond();
		Map<String, String> params = Map.of(
				"public_id", publicIdFor(userId),
				"overwrite", "true",
				"invalidate", "true",
				"allowed_formats", String.join(",", "jpg", "png", "webp"),
				"transformation", "c_limit,w_512,h_512");
		Map<String, String> signed = new java.util.HashMap<>(params);
		signed.put("timestamp", String.valueOf(timestamp));
		String signature = CloudinarySigner.sign(signed, creds.apiSecret());
		return new AvatarSignatureResponse("https://api.cloudinary.com/v1_1/" + creds.cloudName() + "/image/upload",
				creds.cloudName(), creds.apiKey(), timestamp, signature, params, MAX_BYTES);
	}

	/** Verifies the uploaded image and returns its URL. Oversized or wrong-format uploads are deleted and refused. */
	public String confirm(long userId, long version) {
		Credentials creds = credentials();
		String publicId = publicIdFor(userId);
		StoredImage image = client.find(creds, publicId).orElseThrow(() -> unprocessable("No uploaded avatar found"));
		if (!ALLOWED_FORMATS.contains(image.format().toLowerCase()) || image.bytes() > MAX_BYTES) {
			client.delete(creds, publicId);
			throw unprocessable("The uploaded file is not an allowed image (JPEG, PNG or WebP, max 2 MB)");
		}
		if (image.version() != version) {
			throw unprocessable("This upload is outdated; upload the image again");
		}
		return "https://res.cloudinary.com/" + creds.cloudName() + "/image/upload/v" + image.version() + "/"
				+ publicId + "." + image.format().toLowerCase();
	}

	/** Best effort: the profile is cleared even if Cloudinary is unreachable. */
	public void remove(long userId) {
		props.credentials().ifPresent(creds -> {
			try {
				client.delete(creds, publicIdFor(userId));
			}
			catch (ResponseStatusException e) {
				log.warn("Could not delete avatar of user {} from Cloudinary", userId);
			}
		});
	}

	private Credentials credentials() {
		return props.credentials()
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Image uploads are not configured"));
	}

	private static ResponseStatusException unprocessable(String message) {
		return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, message);
	}

}
