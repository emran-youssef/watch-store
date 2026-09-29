package com.eyatrooz.watch_store.common.validation.phone;

import java.util.regex.Pattern;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PhoneValidator implements ConstraintValidator<Phone, String> {

	private static final Pattern JORDAN_MOBILE = Pattern.compile("^(07|\\+9627)[789][0-9]{7}$");

	@Override
	public boolean isValid(String phone, ConstraintValidatorContext context) {
		if (phone == null || phone.isBlank()) {
			return true;
		}

		return JORDAN_MOBILE.matcher(phone).matches();
	}
}
