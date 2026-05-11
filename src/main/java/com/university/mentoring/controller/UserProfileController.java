package com.university.mentoring.controller;

import com.university.mentoring.dto.ProfileRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import com.university.mentoring.entity.User;
import com.university.mentoring.entity.UserProfile;
import com.university.mentoring.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileService profileService;

    @GetMapping("/me")
    public ResponseEntity<UserProfile> getMyProfile() {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return ResponseEntity.ok(profileService.getProfileByUserId(user.getUserId()));
    }

    @PutMapping("/me")
    public ResponseEntity<UserProfile> updateMyProfile(@RequestBody ProfileRequest request) {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return ResponseEntity.ok(profileService.updateProfile(user.getUserId(), request));
    }
}
