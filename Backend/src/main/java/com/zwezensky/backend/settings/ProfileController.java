package com.zwezensky.backend.settings;

import jakarta.validation.constraints.NotBlank;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/profile", produces = MediaType.TEXT_PLAIN_VALUE)
public class ProfileController {

    private final SettingsService settingsService;

    public ProfileController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping
    public ResponseEntity<String> getProfile() {
        return settingsService.loadProfileText()
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping(consumes = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<Void> saveProfile(@RequestBody @NotBlank String profileText) {
        settingsService.saveProfileText(profileText);
        return ResponseEntity.noContent().build();
    }
}
