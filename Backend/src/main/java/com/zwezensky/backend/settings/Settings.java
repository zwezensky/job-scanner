package com.zwezensky.backend.settings;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Entity
@Table(name = "settings")
public class Settings {

    static final int SINGLE_ROW_ID = 1;

    @Id
    private Integer id;

    @Column(name = "max_age_hours", nullable = false)
    private int maxAgeHours;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "title_keywords", nullable = false)
    private List<String> titleKeywords;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "excluded_title_words", nullable = false)
    private List<String> excludedTitleWords;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "required_keyword_groups", nullable = false)
    private List<List<String>> requiredKeywordGroups;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "remote_countries", nullable = false)
    private List<String> remoteCountries;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "local_locations", nullable = false)
    private List<String> localLocations;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "excluded_locations", nullable = false)
    private List<String> excludedLocations;

    @Column(name = "pay_floor", nullable = false)
    private int payFloor;

    @Column(name = "digest_to", length = 254)
    private String digestTo;

    @Column(name = "digest_max_jobs", nullable = false)
    private int digestMaxJobs;

    @Column(name = "digest_min_score", nullable = false)
    private int digestMinScore;

    @Column(name = "profile_text")
    private String profileText;

    protected Settings() {
    }

    Optional<String> getProfileText() {
        return Optional.ofNullable(profileText);
    }

    void updateProfileText(String profileText) {
        this.profileText = profileText;
    }

    FilterSettings toFilterSettings() {
        return new FilterSettings(
                Duration.ofHours(maxAgeHours),
                List.copyOf(titleKeywords),
                List.copyOf(excludedTitleWords),
                requiredKeywordGroups.stream().map(List::copyOf).toList(),
                List.copyOf(remoteCountries),
                List.copyOf(localLocations),
                List.copyOf(excludedLocations),
                payFloor);
    }

    DigestSettings toDigestSettings() {
        return new DigestSettings(digestTo, digestMaxJobs, digestMinScore);
    }

    SettingsDto toSettingsDto() {
        FilterSettings filters = toFilterSettings();
        return new SettingsDto(
                maxAgeHours,
                filters.titleKeywords(),
                filters.excludedTitleWords(),
                filters.requiredKeywordGroups(),
                filters.remoteCountries(),
                filters.localLocations(),
                filters.excludedLocations(),
                payFloor,
                digestTo,
                digestMaxJobs,
                digestMinScore);
    }

    void update(SettingsDto settings) {
        this.maxAgeHours = settings.maxAgeHours();
        this.titleKeywords = settings.titleKeywords();
        this.excludedTitleWords = settings.excludedTitleWords();
        this.requiredKeywordGroups = settings.requiredKeywordGroups();
        this.remoteCountries = settings.remoteCountries();
        this.localLocations = settings.localLocations();
        this.excludedLocations = settings.excludedLocations();
        this.payFloor = settings.payFloor();
        this.digestTo = settings.digestTo();
        this.digestMaxJobs = settings.digestMaxJobs();
        this.digestMinScore = settings.digestMinScore();
    }
}
