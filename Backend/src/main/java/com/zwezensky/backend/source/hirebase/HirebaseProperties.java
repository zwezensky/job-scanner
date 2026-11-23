package com.zwezensky.backend.source.hirebase;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * @param baseUrl         root of the API, without a trailing slash
 * @param apiKey          blank means discovery is skipped
 * @param technologySlugs Hirebase's names for the technologies, OR'd, such as "c-sharp" for C#
 * @param searches        one search per kind of location, since one request can't OR them
 */
@ConfigurationProperties("hirebase")
public record HirebaseProperties(String baseUrl, String apiKey, List<String> technologySlugs, List<Search> searches) {

    /**
     * @param name          identifies the search's cursor, so renaming it starts the cursor over
     * @param locationTypes "Remote", "Hybrid", or "In-Person"
     * @param limit         the most jobs one run takes; the rest wait for the next run
     */
    public record Search(String name, List<String> locationTypes, List<HirebaseGeoLocation> geoLocations, int limit) {
    }
}
