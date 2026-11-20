package com.zwezensky.backend.scoring;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class CandidateProfileService {

    private final Path profilePath;

    public CandidateProfileService(ScoringProperties properties) {
        this.profilePath = properties.profilePath();
    }

    public String loadProfileText() {
        Path absolutePath = profilePath.toAbsolutePath().normalize();
        if (!Files.isRegularFile(absolutePath)) {
            throw new IllegalStateException("Profile file not found at " + absolutePath
                    + ". Copy sample-profile.md to profile.md in the repo root and edit it.");
        }
        try {
            String profileText = Files.readString(absolutePath).strip();
            if (profileText.isEmpty()) {
                throw new IllegalStateException("Profile file is empty: " + absolutePath);
            }
            return profileText;
        } catch (IOException e) {
            throw new IllegalStateException("Could not read profile file " + absolutePath, e);
        }
    }
}
