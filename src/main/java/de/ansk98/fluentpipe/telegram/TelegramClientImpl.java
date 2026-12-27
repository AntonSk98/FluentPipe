package de.ansk98.fluentpipe.telegram;

import de.ansk98.fluentpipe.service.api.TelegramClient;
import de.ansk98.fluentpipe.service.api.commands.SendImagesWithCaptionCommand;
import de.ansk98.fluentpipe.service.api.commands.SendMessageCommand;
import de.ansk98.fluentpipe.service.api.commands.SendNewsFeedCommand;
import de.ansk98.fluentpipe.service.api.commands.SendQuizQuestionCommand;
import de.ansk98.fluentpipe.service.api.commands.EditQuizAnswerCommand;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.send.SendMediaGroup;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageReplyMarkup;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.media.InputMedia;
import org.telegram.telegrambots.meta.api.objects.media.InputMediaPhoto;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Default implementation of {@link TelegramClient} delegating to the Telegram Bot API.
 *
 * @author ansk98
 */
@Component
public class TelegramClientImpl implements TelegramClient {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final org.telegram.telegrambots.meta.generics.TelegramClient client;

    /**
     * Constructor.
     *
     * @param client the underlying Telegram Bot API client
     */
    public TelegramClientImpl(org.telegram.telegrambots.meta.generics.TelegramClient client) {
        this.client = client;
    }

    @EventListener(SendNewsFeedCommand.class)
    public void onSendNewsFeedCommand(SendNewsFeedCommand command) {
        sendNewsFeed(command);
    }

    @Override
    public void sendMessage(SendMessageCommand sendMessageCommand) {
        SendMessage sendMessage = new SendMessage(sendMessageCommand.channelId(), sendMessageCommand.message());
        execute(sendMessage);
    }

    @Override
    public void sendQuizQuestion(SendQuizQuestionCommand command) {
        String questionText = command.question()
                + "\n\nA. " + command.optionA().text()
                + "\n\nB. " + command.optionB().text()
                + "\n\nC. " + command.optionC().text()
                + "\n\nD. " + command.optionD().text();
        InlineKeyboardRow answerButtons = new InlineKeyboardRow(
                createAnswerButton("A", command.optionA().callbackData()),
                createAnswerButton("B", command.optionB().callbackData()),
                createAnswerButton("C", command.optionC().callbackData()),
                createAnswerButton("D", command.optionD().callbackData()));
        InlineKeyboardMarkup answerKeyboard = InlineKeyboardMarkup.builder()
                .keyboardRow(answerButtons)
                .build();
        SendMessage quizMessage = SendMessage.builder()
                .chatId(command.channelId())
                .text(questionText)
                .replyMarkup(answerKeyboard)
                .build();
        execute(quizMessage);
    }

    @Override
    public void answerQuizCallback(String callbackQueryId, String message) {
        if (message == null) {
            throw new IllegalStateException("Callback answer message must not be null");
        }
        AnswerCallbackQuery request = new AnswerCallbackQuery(callbackQueryId);
        request.setText(message);
        try {
            client.execute(request);
        } catch (TelegramApiException e) {
            throw new IllegalStateException("Failed to acknowledge inline callback", e);
        }
    }

    @Override
    public void editQuizAnswer(EditQuizAnswerCommand command) {
        String text = escapeHtml(command.question())
                + "\n\n✅ <b>" + escapeHtml(command.correctAnswer()) + "</b>";
        if (command.detail() != null && !command.detail().isBlank()) {
            text += "\n\n<i>" + escapeHtml(command.detail()) + "</i>";
        }
        EditMessageText request = EditMessageText.builder()
                .chatId(command.channelId())
                .messageId(command.messageId())
                .text(text)
                .parseMode("HTML")
                .replyMarkup(InlineKeyboardMarkup.builder().keyboard(List.of()).build())
                .build();
        try {
            client.execute(request);
        } catch (TelegramApiException e) {
            throw new IllegalStateException("Failed to edit quiz answer message", e);
        }
    }

    @Override
    public void removeQuizKeyboard(String channelId, int messageId) {
        EditMessageReplyMarkup request = EditMessageReplyMarkup.builder()
                .chatId(channelId)
                .messageId(messageId)
                .replyMarkup(InlineKeyboardMarkup.builder().keyboard(List.of()).build())
                .build();
        try {
            client.execute(request);
        } catch (TelegramApiException e) {
            throw new IllegalStateException("Failed to remove inline keyboard", e);
        }
    }

    @Override
    public void sendMessageWithJsonPayload(SendMessageCommand sendMessageCommand) {
        String payload = OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(sendMessageCommand.payload());
        String htmlPayload = "<pre><code class=\"language-json\">" + escapeHtml(payload) + "</code></pre>";
        SendMessage sendMessage = new SendMessage(sendMessageCommand.channelId(), sendMessageCommand.message() + "\n" + htmlPayload);
        sendMessage.setParseMode("HTML");
        execute(sendMessage);
    }

    @Override
    public void sendImagesWithCaption(SendImagesWithCaptionCommand command) {
        publishCardImages(command.channelId(), command.caption(), command.imageBinaries());
    }

    @Override
    public void sendNewsFeed(SendNewsFeedCommand command) {
        String sourceHashtag = "#" + command.sourceTag().replaceAll("\\s+", "");

        String newsFeedPreview =
                String.format("<b>%s</b>\n\n", command.title()) +
                        String.format("%s\n\n", command.description()) +
                        String.format("%s", sourceHashtag);

        InlineKeyboardButton urlKeyboardButton = InlineKeyboardButton.builder()
                .text("📖 Weiterlesen")
                .url(command.feedUrl())
                .build();

        InlineKeyboardMarkup keyboard = InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(urlKeyboardButton))
                .build();

        SendMessage sendMessage = SendMessage.builder()
                .chatId(command.channelId())
                .text(newsFeedPreview)
                .parseMode("HTML")
                .replyMarkup(keyboard)
                .build();


        try {
            client.execute(sendMessage);
        } catch (TelegramApiException e) {
            throw new IllegalStateException("Failed to send news feed", e);
        }
    }

    private void publishCardImages(String channelId, String caption, List<byte[]> images) {
        if (images.isEmpty()) {
            return;
        }

        if (images.size() == 1) {
            sendSinglePhoto(channelId, caption, images.getFirst());
        } else {
            sendMediaGroups(channelId, caption, images);
        }
    }

    private static InlineKeyboardButton createAnswerButton(String label, String callbackData) {
        return InlineKeyboardButton.builder()
                .text(label)
                .callbackData(callbackData)
                .build();
    }

    private void sendSinglePhoto(String channelId, String caption, byte[] imageBytes) {
        InputFile photoFile = new InputFile(new ByteArrayInputStream(imageBytes), "card.jpg");
        SendPhoto sendPhoto = SendPhoto.builder()
                .chatId(channelId)
                .photo(photoFile)
                .caption(caption)
                .build();

        try {
            client.execute(sendPhoto);
        } catch (TelegramApiException e) {
            throw new IllegalStateException("Failed to send photo card", e);
        }
    }

    private void sendMediaGroups(String channelId, String caption, List<byte[]> images) {
        int groupSize = 10;

        for (int offset = 0; offset < images.size(); offset += groupSize) {
            List<byte[]> group = images.subList(offset, Math.min(offset + groupSize, images.size()));
            boolean isFirstGroup = (offset == 0);

            sendSingleMediaGroup(channelId, isFirstGroup ? caption : null, group);
        }
    }

    private void sendSingleMediaGroup(String channelId, String caption, List<byte[]> imageGroup) {
        List<InputMedia> mediaList = new ArrayList<>();

        for (int i = 0; i < imageGroup.size(); i++) {
            InputMediaPhoto photo = new InputMediaPhoto(new ByteArrayInputStream(imageGroup.get(i)), "image_" + i + ".jpg");
            if (i == 0 && caption != null) {
                photo.setCaption(caption);
            }
            mediaList.add(photo);
        }

        SendMediaGroup sendMediaGroup = SendMediaGroup.builder()
                .chatId(channelId)
                .medias(mediaList)
                .build();

        try {
            client.execute(sendMediaGroup);
        } catch (TelegramApiException e) {
            throw new IllegalStateException("Failed to send media group", e);
        }
    }

    /**
     * Escapes HTML special characters for safe rendering in messages.
     *
     * @param value the raw text
     * @return the escaped text
     */
    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    /**
     * Executes a send-message request, wrapping any API exception.
     *
     * @param sendMessage the send message request
     */
    private void execute(SendMessage sendMessage) {
        try {
            client.execute(sendMessage);
        } catch (TelegramApiException e) {
            throw new IllegalStateException(e);
        }
    }
}
