package com.zwezensky.backend.settings;

import org.springframework.stereotype.Service;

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

    private Settings loadSettings() {
        return settingsRepository.findById(Settings.SINGLE_ROW_ID)
                .orElseThrow(() -> new IllegalStateException("The settings row is missing; Liquibase seeds it"));
    }
}
