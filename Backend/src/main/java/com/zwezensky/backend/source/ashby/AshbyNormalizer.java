package com.zwezensky.backend.source.ashby;

import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import com.zwezensky.backend.source.PayRange;
import com.zwezensky.backend.source.PostingText;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import static com.zwezensky.backend.source.PostingText.blankToNull;

@Component
public class AshbyNormalizer {

    public Optional<Job> normalize(AshbyJobBoard.Posting posting, String companyName) {
        String title = blankToNull(posting.title());
        String url = blankToNull(posting.jobUrl());
        if (title == null || url == null || Boolean.FALSE.equals(posting.isListed())) {
            return Optional.empty();
        }

        List<String> locationNames = locationNames(posting);
        boolean remote = "remote".equalsIgnoreCase(posting.workplaceType())
                || locationNames.stream().anyMatch(AshbyNormalizer::mentionsRemote);
        Optional<PayRange> pay = posting.annualUsdSalary();

        return Optional.of(new Job(
                JobSource.ASHBY,
                posting.id(),
                companyName,
                title,
                location(posting, locationNames),
                remote,
                pay.map(PayRange::min).orElse(null),
                pay.map(PayRange::max).orElse(null),
                posting.publishedAt() == null ? null : posting.publishedAt().toInstant(),
                url,
                blankToNull(posting.descriptionPlain())));
    }

    static String location(AshbyJobBoard.Posting posting, List<String> locationNames) {
        String joined = locationNames.isEmpty() ? null : String.join("; ", locationNames);
        if ("remote".equalsIgnoreCase(posting.workplaceType()) == false
                || locationNames.stream().anyMatch(AshbyNormalizer::mentionsRemote)) {
            return joined;
        }
        String country = posting.address() == null || posting.address().postalAddress() == null
                ? null
                : blankToNull(posting.address().postalAddress().addressCountry());
        return "Remote"
                + (joined == null ? "" : " - " + joined)
                + (country == null ? "" : " (" + country + ")");
    }

    private static List<String> locationNames(AshbyJobBoard.Posting posting) {
        Stream<String> secondaryNames = posting.secondaryLocations() == null
                ? Stream.empty()
                : posting.secondaryLocations().stream().map(AshbyJobBoard.SecondaryLocation::location);
        return Stream.concat(Stream.ofNullable(posting.location()), secondaryNames)
                .map(PostingText::blankToNull)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private static boolean mentionsRemote(String locationName) {
        return locationName.toLowerCase(Locale.ROOT).contains("remote");
    }
}
