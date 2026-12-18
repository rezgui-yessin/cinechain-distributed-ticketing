package com.cinechain.controller;

import com.cinechain.dto.user.ChangePasswordRequest;
import com.cinechain.dto.user.UpdateProfileRequest;
import com.cinechain.dto.user.UserDto;
import com.cinechain.entity.User;
import com.cinechain.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/customer/profile")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class CustomerProfileController {

    private final UserService userService;

    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping
    public ResponseEntity<UserDto> getProfile(@AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(userService.getUserById(currentUser.getId()));
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @PutMapping
    public ResponseEntity<UserDto> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(userService.updateProfile(currentUser.getId(), request));
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @PutMapping("/password")
    public ResponseEntity<Map<String, String>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        userService.changePassword(currentUser.getId(), request);
        return ResponseEntity.ok(Map.of("message", "Password updated successfully"));
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping("/preferences")
    public ResponseEntity<Map<String, String>> getPreferences(@AuthenticationPrincipal User currentUser) {
        String prefs = userService.getPreferencesJson(currentUser.getId());
        return ResponseEntity.ok(Map.of("preferencesJson", prefs != null ? prefs : ""));
    }

    @PreAuthorize("hasRole('CUSTOMER')")
    @PutMapping("/preferences")
    public ResponseEntity<Map<String, String>> savePreferences(
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal User currentUser
    ) {
        userService.savePreferencesJson(currentUser.getId(), body.getOrDefault("preferencesJson", "{}"));
        return ResponseEntity.ok(Map.of("message", "Preferences saved successfully"));
    }
}
