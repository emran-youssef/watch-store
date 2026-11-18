package com.eyatrooz.watch_store.user.service.profile;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.common.storage.ImageValidator;
import com.eyatrooz.watch_store.common.storage.StorageService;
import com.eyatrooz.watch_store.user.dto.profile.ProfileRequest;
import com.eyatrooz.watch_store.user.dto.profile.ProfileResponse;
import com.eyatrooz.watch_store.user.dto.profile.UpdateProfileRequest;
import com.eyatrooz.watch_store.user.entity.Profile;
import com.eyatrooz.watch_store.user.repository.ProfileRepository;
import com.eyatrooz.watch_store.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final StorageService storageService;
    private final ProfileRepository profileRepository;


    @Transactional
    public ProfileResponse create(Long userId, ProfileRequest request){
        if(profileRepository.existsById(userId))
            throw new ApiException(
                    ErrorType.PROFILE_ALREADY_EXISTS, "Your profile is already set up");

        var user = userRepository.findById(userId)
                .orElseThrow(()-> new ApiException(
                        ErrorType.NOT_FOUND, "Couldn't find your account!"));

        var profile = Profile.create(
                user, request.firstName().trim(), request.lastName().trim(), request.phone());
        profileRepository.save(profile);

        log.info("------ Profile created: userId={} ------", userId);

        return ProfileResponse.from(profile);
    }

    @Transactional(readOnly = true)
    public ProfileResponse get(Long userId){
        var profile = profileRepository.findById(userId)
                .orElseThrow(()-> new ApiException(
                        ErrorType.NOT_FOUND, "Please complete your profile first"));

        log.info("------ Profile fetched: userId={} ------", userId);

        return ProfileResponse.from(profile);
    }

    @Transactional
    public ProfileResponse update(Long userId, UpdateProfileRequest request){
        var profile = profileRepository.findById(userId)
                .orElseThrow(()-> new ApiException(
                        ErrorType.NOT_FOUND, "Please complete your profile first"));

        if (request.firstName() != null) profile.setFirstName(request.firstName().trim());
        if (request.lastName() != null) profile.setLastName(request.lastName().trim());
        if (request.phone() != null) profile.setPhone(request.phone());

        log.info("------ Profile updated: userId={} ------", userId);

        return ProfileResponse.from(profile);
    }

    // Sets or replaces the profile photo; the old file is removed from storage
    @Transactional
    public ProfileResponse updateImage(Long userId, MultipartFile file){
        var profile = profileRepository.findById(userId)
                .orElseThrow(()-> new ApiException(ErrorType.NOT_FOUND, "Please complete your profile first"));

        ImageValidator.validate(file);

        String oldImageUrl = profile.getProfileImageUrl();
        profile.setProfileImageUrl(storageService.upload("profiles/" + userId, file));

        if (oldImageUrl != null)
            storageService.delete(oldImageUrl);

        log.info("------ Profile image updated: userId={} ------", userId);

        return ProfileResponse.from(profile);
    }

}
