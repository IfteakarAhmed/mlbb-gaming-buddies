package com.mlbbgamingbuddies.backend.profile;

import java.util.Optional;
import java.util.regex.Pattern;

/** WhatsApp number rules: international E.164 ({@code +<country><number>}) or a Bangladeshi local mobile number. */
public final class PhoneNumbers {

	private static final Pattern E164 = Pattern.compile("^\\+[1-9]\\d{7,14}$");
	private static final Pattern BD_LOCAL = Pattern.compile("^01[3-9]\\d{8}$");

	private PhoneNumbers() {
	}

	/**
	 * Strips spaces and dashes, turns {@code 01XXXXXXXXX} into {@code +8801XXXXXXXXX} and returns the canonical number,
	 * or empty when the input is not a valid number.
	 */
	public static Optional<String> normalize(String raw) {
		if (raw == null) {
			return Optional.empty();
		}
		String s = raw.trim().replaceAll("[\\s-]", "");
		if (BD_LOCAL.matcher(s).matches()) {
			return Optional.of("+880" + s.substring(1));
		}
		return E164.matcher(s).matches() ? Optional.of(s) : Optional.empty();
	}

	/** The digits only, as used in {@code https://wa.me/<digits>}. */
	public static String digits(String canonical) {
		return canonical.substring(1);
	}

}
