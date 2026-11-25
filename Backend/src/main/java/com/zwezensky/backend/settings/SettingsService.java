package com.zwezensky.backend.settings;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Reads the settings fresh on each call, so a change applies on the next run without a restart. */
@Service
public class SettingsService {

    private final SettingsRepository settingsRepository;

    public SettingsService(SettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    public FilterSettings loadFilterSettings() {
        return loadSettings().toFilterSettings();
    }

    public DigestSettings loadDigestSettings() {
        return loadSettings().toDigestSettings();
    }

    public Optional<String> loadProfileText() {
        return loadSettings().getProfileText();
    }

    public SettingsDto loadSettingsDto() {
        return loadSettings().toSettingsDto();
    }

    @Transactional
    public SettingsDto saveSettings(SettingsDto settingsDto) {
        Settings settings = loadSettings();
        settings.update(settingsDto);
        return settings.toSettingsDto();
    }

    @Transactional
    public void saveProfileText(String profileText) {
        loadSettings().updateProfileText(profileText.strip());
    }

    private Settings loadSettings() {
        return settingsRepository.findById(Settings.SINGLE_ROW_ID)
                .orElseThrow(() -> new IllegalStateException("The settings row is missing; Liquibase seeds it"));
    }
}
