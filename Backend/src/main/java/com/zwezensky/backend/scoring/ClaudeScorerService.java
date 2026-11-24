package com.zwezensky.backend.scoring;

import com.anthropic.client.AnthropicClient;
import com.anthropic.errors.AnthropicInvalidDataException;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessage;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.StructuredOutputConfig;
import com.anthropic.models.messages.StructuredTextBlock;
import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.PayRangeFormatter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

@Service
public class ClaudeScorerService {

    private final AnthropicClient client;
    private final ScoringProperties properties;
    private final String systemPrompt;

    // The system prompt is read once at startup; a missing file fails startup.
    public ClaudeScorerService(AnthropicClient client,
                               ScoringProperties properties,
                               @Value("classpath:prompts/scoring-system-prompt.md") Resource systemPromptFile)
            throws IOException {
        this.client = client;
        this.properties = properties;
        this.systemPrompt = systemPromptFile.getContentAsString(StandardCharsets.UTF_8);
    }

    public FitAssessment assessJob(String profile, Job job) {
        StructuredMessageCreateParams<FitAssessment> requestParams = buildRequestParams(profile, job);

        StructuredMessage<FitAssessment> claudeResponse = client.messages().create(requestParams);

        StopReason stopReason = claudeResponse.stopReason().orElse(null);
        if (StopReason.END_TURN.equals(stopReason) == false) {
            throw new ScoringException("Claude stopped with reason: " + stopReason);
        }

        try {
            return claudeResponse.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(StructuredTextBlock::text)
                    .findFirst()
                    .orElseThrow(() -> new ScoringException("Claude's reply had no text block"));
        } catch (AnthropicInvalidDataException e) {
            throw new ScoringException("Claude's reply was not a valid FitAssessment: " + rootCauseMessage(e), e);
        }
    }

    private static String rootCauseMessage(Throwable throwable) {
        Throwable rootCause = throwable;
        while (rootCause.getCause() != null) {
            rootCause = rootCause.getCause();
        }
        return rootCause.getMessage();
    }

    StructuredMessageCreateParams<FitAssessment> buildRequestParams(String profile, Job job) {
        return MessageCreateParams.builder()
                .model(properties.model())
                .maxTokens(properties.maxTokens())
                .system(systemPrompt)
                .outputConfig(StructuredOutputConfig.<FitAssessment>builder()
                        .format(FitAssessment.class)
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
