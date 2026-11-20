package com.zwezensky.backend.scoring;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessage;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.StructuredOutputConfig;
import com.anthropic.models.messages.StructuredTextBlock;
import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.PayRangeFormatter;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class ClaudeScorerService {

    // Placeholder
    private static final String SYSTEM_PROMPT = "You rate how well a job posting fits a candidate. Be honest and specific.";

    private final AnthropicClient client;
    private final ScoringProperties properties;

    public ClaudeScorerService(AnthropicClient client, ScoringProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    public FitResult scoreJob(String profile, Job job) {
        StructuredMessageCreateParams<FitResult> requestParams = buildRequestParams(profile, job);

        StructuredMessage<FitResult> claudeResponse = client.messages().create(requestParams);

        StopReason stopReason = claudeResponse.stopReason().orElse(null);
        if (StopReason.END_TURN.equals(stopReason) == false) {
            throw new ScoringException("Claude stopped with reason: " + stopReason);
        }

        return claudeResponse.content().stream()
                .flatMap(block -> block.text().stream())
                .map(StructuredTextBlock::text)
                .findFirst()
                .orElseThrow(() -> new ScoringException("Claude's reply had no text block"));
    }

    StructuredMessageCreateParams<FitResult> buildRequestParams(String profile, Job job) {
        return MessageCreateParams.builder()
                .model(properties.model())
                .maxTokens(properties.maxTokens())
                .system(SYSTEM_PROMPT)
                .outputConfig(StructuredOutputConfig.<FitResult>builder()
                        .format(FitResult.class)
                        .effort(OutputConfig.Effort.of(properties.effort()))
                        .build())
                .addUserMessage(buildUserMessage(profile, job))
                .build();
    }

    // XML-style tags tell Claude where the profile ends and the posting starts.
    private static String buildUserMessage(String profile, Job job) {
        return """
                <profile>
                %s
                </profile>

                <job>
                Company: %s
                Title: %s
                Location: %s
                Remote: %s
                Pay: %s
                Description:
                %s
                </job>
                """.formatted(
                profile,
                job.getCompany(),
                job.getTitle(),
                Objects.requireNonNullElse(job.getLocation(), "not listed"),
                job.isRemote() ? "yes" : "no",
                PayRangeFormatter.format(job.getPayMin(), job.getPayMax()),
                Objects.requireNonNullElse(job.getDescription(), "not provided"));
    }
}
