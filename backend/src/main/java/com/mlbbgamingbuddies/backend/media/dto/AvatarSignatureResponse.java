package com.mlbbgamingbuddies.backend.media.dto;

import java.util.Map;

/**
 * Everything the browser needs for a direct upload: POST multipart to {@code uploadUrl} with the file, {@code apiKey},
 * {@code timestamp}, {@code signature} and every entry of {@code params} unchanged.
 */
public record AvatarSignatureResponse(String uploadUrl, String cloudName, String apiKey, long timestamp, String signature,
		Map<String, String> params, long maxBytes) {
}
