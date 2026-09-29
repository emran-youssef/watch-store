package com.eyatrooz.watch_store.common.validation.password;

import java.util.regex.Pattern;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordValidator implements ConstraintValidator<Password, String> {

	private static final int MIN_LENGTH = 8;
	private static final int MAX_LENGTH = 64;

	private static final Pattern LETTER = Pattern.compile("[A-Za-z]");
	private static final Pattern DIGIT = Pattern.compile("[0-9]");
	private static final Pattern SYMBOL = Pattern.compile("[^A-Za-z0-9]");

	@Override
	public boolean isValid(String password, ConstraintValidatorContext context) {
		if (password == null) {
			return false;
		}

		return password.length() >= MIN_LENGTH
				&& password.length() <= MAX_LENGTH
				&& LETTER.matcher(password).find()
				&& DIGIT.matcher(password).find()
				&& SYMBOL.matcher(password).find();
	}
}
