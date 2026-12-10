package com.mlbbgamingbuddies.backend.media;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Cloudinary's request signature: SHA-1 of the sorted {@code key=value} pairs joined by {@code &}, plus the API secret. */
public final class CloudinarySigner {

	private CloudinarySigner() {
	}

	public static String sign(Map<String, String> params, String apiSecret) {
		String toSign = new TreeMap<>(params).entrySet().stream().map(e -> e.getKey() + "=" + e.getValue())
				.collect(Collectors.joining("&"));
		try {
			byte[] digest = MessageDigest.getInstance("SHA-1").digest((toSign + apiSecret).getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

}
