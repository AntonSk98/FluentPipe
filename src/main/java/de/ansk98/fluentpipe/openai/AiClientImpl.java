package de.ansk98.fluentpipe.openai;

import de.ansk98.fluentpipe.config.AiPromptProperties;
import de.ansk98.fluentpipe.service.api.AiClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Service;
import tools.jackson.core.exc.StreamReadException;

import java.util.Map;

/**
 * Implementation of {@link AiClient}.
 *
 * @author ansk98
 */
@Service
public class AiClientImpl implements AiClient {

    private static final Logger LOGGER = LoggerFactory.getLogger(AiClientImpl.class);

    private final ChatClient chatClient;

    /**
     * Constructor.
     *
     * @param chatClientBuilder the chat client builder
     */
    public AiClientImpl(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    @Override
    @Retryable(includes = StreamReadException.class, maxRetries = 2)
    public <T> T execute(String template, Map<String, String> variables, Class<T> responseType) {
        try {
            String prompt = AiPromptProperties.resolve(template, variables);
            return chatClient.prompt().user(prompt).call().entity(responseType);
        } catch (Exception e) {
            LOGGER.error("Failed to execute AI prompt", e);
            throw e;
        }
    }
}
