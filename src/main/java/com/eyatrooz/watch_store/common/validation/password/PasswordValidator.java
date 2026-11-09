package com.eyatrooz.watch_store.common.validation.password;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordValidator implements ConstraintValidator<Password, String> {

	private static final int MIN_LENGTH = 8;
	private static final int MAX_LENGTH = 64;
	private static final int MAX_BYTES = 72;
	private static final String TOO_LONG_MESSAGE = "Your password is too long. Please use a shorter one.";

	private static final Pattern LETTER = Pattern.compile("[A-Za-z]");
	private static final Pattern DIGIT = Pattern.compile("[0-9]");
	private static final Pattern SYMBOL = Pattern.compile("[^A-Za-z0-9]");

	@Override
	public boolean isValid(String password, ConstraintValidatorContext context) {
		if (password == null) {
			return false;
		}

		// BCrypt fails on passwords over 72 bytes
		if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
			context.disableDefaultConstraintViolation();
			context.buildConstraintViolationWithTemplate(TOO_LONG_MESSAGE).addConstraintViolation();
			return false;
		}

		return password.length() >= MIN_LENGTH
				&& password.length() <= MAX_LENGTH
				&& LETTER.matcher(password).find()
				&& DIGIT.matcher(password).find()
				&& SYMBOL.matcher(password).find();
	}
}
