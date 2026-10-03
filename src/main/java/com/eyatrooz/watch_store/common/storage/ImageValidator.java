package com.eyatrooz.watch_store.common.storage;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

// OQ-12: JPEG, PNG or WebP. The 5 MB limit is enforced by Spring (spring.servlet.multipart), see GlobalHandler.
public final class ImageValidator {

    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private ImageValidator(){
    }

    public static void validate(MultipartFile file){
        if (file == null || file.isEmpty())
            throw new ApiException(ErrorType.INVALID_FILE, "Please choose an image to upload");

        if (!ALLOWED_TYPES.contains(file.getContentType()))
            throw new ApiException(ErrorType.INVALID_FILE, "Only JPEG, PNG and WebP images are allowed");
    }
}
