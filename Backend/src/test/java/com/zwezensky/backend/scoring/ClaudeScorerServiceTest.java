package com.zwezensky.backend.scoring;

import com.anthropic.client.AnthropicClient;
import com.anthropic.errors.AnthropicInvalidDataException;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredContentBlock;
import com.anthropic.models.messages.StructuredMessage;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.StructuredTextBlock;
import com.anthropic.services.blocking.MessageService;
import com.zwezensky.backend.job.Job;
import com.zwezensky.backend.job.JobSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ClaudeScorerServiceTest {

    private static final FitAssessment ASSESSMENT = TestAssessments.allMet(2);

    private final AnthropicClient client = mock(AnthropicClient.class);
    private final MessageService messageService = mock(MessageService.class);
    private ClaudeScorerService claudeScorerService;

    @BeforeEach
    void setUp() throws Exception {
        when(client.messages()).thenReturn(messageService);
        ScoringProperties properties = new ScoringProperties("claude-haiku-5-5", 4096, "low", 50, Path.of("profile.md"));
        claudeScorerService = new ClaudeScorerService(
                client, properties, new ByteArrayResource("System prompt.".getBytes()));
    }

    @Test
    void returnsAssessmentFromTextBlockAfterThinking() {
        replyWith(StopReason.END_TURN, List.of(thinkingBlock(), textBlock(ASSESSMENT)));

        assertThat(claudeScorerService.assessJob("profile", job())).isEqualTo(ASSESSMENT);
    }

    @Test
    void rejectsReplyCutOffAtMaxTokens() {
        replyWith(StopReason.MAX_TOKENS, List.of(thinkingBlock()));

        assertThatThrownBy(() -> claudeScorerService.assessJob("profile", job()))
                .isInstanceOf(ScoringException.class)
                .hasMessageContaining("max_tokens");
    }

    @Test
    void rejectsRefusal() {
        replyWith(StopReason.REFUSAL, List.of());

        assertThatThrownBy(() -> claudeScorerService.assessJob("profile", job()))
                .isInstanceOf(ScoringException.class)
                .hasMessageContaining("refusal");
    }

    @Test
    void rejectsReplyWithoutTextBlock() {
        replyWith(StopReason.END_TURN, List.of(thinkingBlock()));

        assertThatThrownBy(() -> claudeScorerService.assessJob("profile", job()))
                .isInstanceOf(ScoringException.class)
                .hasMessage("Claude's reply had no text block");
    }

    @Test
    void turnsUnparseableReplyIntoScoringExceptionWithReadableMessage() {
        StructuredTextBlock<FitAssessment> textBlock = mock();
        when(textBlock.text()).thenThrow(new AnthropicInvalidDataException(
                "Error parsing JSON: {...}", new IllegalArgumentException("flagPenalty must be 0-5, was 9")));
        StructuredContentBlock<FitAssessment> block = mock();
        when(block.text()).thenReturn(Optional.of(textBlock));
        replyWith(StopReason.END_TURN, List.of(block));

        assertThatThrownBy(() -> claudeScorerService.assessJob("profile", job()))
                .isInstanceOf(ScoringException.class)
                .hasMessage("Claude's reply was not a valid FitAssessment: flagPenalty must be 0-5, was 9");
    }

    @Test
    void buildsRequestFromProperties() {
        MessageCreateParams request = claudeScorerService.buildRequestParams("My profile", job()).rawParams();

        assertThat(request.model().asString()).isEqualTo("claude-haiku-5-5");
        assertThat(request.maxTokens()).isEqualTo(4096);
        assertThat(request.system().orElseThrow().asString()).isEqualTo("System prompt.");
        assertThat(request.outputConfig().orElseThrow().effort()).contains(OutputConfig.Effort.LOW);
        assertThat(request.messages().getFirst().content().asString())
                .contains("<profile>\nMy profile\n</profile>")
                .contains("Title: Senior Java Engineer");
    }

    private void replyWith(StopReason stopReason, List<StructuredContentBlock<FitAssessment>> content) {
        StructuredMessage<FitAssessment> reply = mock();
        when(reply.stopReason()).thenReturn(Optional.of(stopReason));
        when(reply.content()).thenReturn(content);
        when(messageService.create(any(StructuredMessageCreateParams.class))).thenReturn(reply);
    }

    private static StructuredContentBlock<FitAssessment> thinkingBlock() {
        StructuredContentBlock<FitAssessment> block = mock();
        when(block.text()).thenReturn(Optional.empty());
        return block;
    }

    private static StructuredContentBlock<FitAssessment> textBlock(FitAssessment assessment) {
        StructuredTextBlock<FitAssessment> textBlock = mock();
        when(textBlock.text()).thenReturn(assessment);
        StructuredContentBlock<FitAssessment> block = mock();
        when(block.text()).thenReturn(Optional.of(textBlock));
        return block;
    }

    private static Job job() {
        return new Job(JobSource.GREENHOUSE, "1", "Acme", "Senior Java Engineer", "Remote", true,
                null, null, null, "https://example.com/1", "Spring Boot services.");
    }
}
