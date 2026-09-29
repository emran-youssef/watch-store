package com.eyatrooz.watch_store.user.dto.profile;

import com.eyatrooz.watch_store.user.entity.Profile;

public record ProfileResponse(String firstName, String lastName, String phone, String profileImageUrl) {

    public static ProfileResponse from(Profile profile){
        return new ProfileResponse(
                profile.getFirstName(), profile.getLastName(), profile.getPhone(), profile.getProfileImageUrl());
    }
}
