package com.university.mentoring.service;

import com.university.mentoring.dto.ProfileRequest;
import com.university.mentoring.entity.UserProfile;
import com.university.mentoring.exception.ResourceNotFoundException;
import com.university.mentoring.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserProfileRepository profileRepository;

    public UserProfile getProfileByUserId(Long userId) {
        return profileRepository.findByUser_UserId(userId)
                .orElseGet(() -> {
                    // Auto-create profile if missing (self-healing)
                    com.university.mentoring.entity.User user = new com.university.mentoring.entity.User();
                    user.setUserId(userId);
                    UserProfile newProfile = UserProfile.builder()
                            .user(user)
                            .fullName("New User")
                            .build();
                    return profileRepository.save(newProfile);
                });
    }

    @Transactional
    public UserProfile updateProfile(Long userId, ProfileRequest request) {
        UserProfile profile = getProfileByUserId(userId);
        
        profile.setFullName(request.getFullName());
        profile.setEmail(request.getEmail());
        profile.setPhone(request.getPhone());
        profile.setDateOfBirth(request.getDateOfBirth());
        profile.setAddress(request.getAddress());
        
        return profileRepository.save(profile);
    }
}
