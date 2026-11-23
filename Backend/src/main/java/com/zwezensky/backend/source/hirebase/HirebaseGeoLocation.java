package com.zwezensky.backend.source.hirebase;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record HirebaseGeoLocation(String city, String region, String country) {
}
