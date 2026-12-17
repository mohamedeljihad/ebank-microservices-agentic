package ma.enset.ebankchatbot.telegram;

import ma.enset.ebankchatbot.agent.EbankAgent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.interfaces.LongPollingUpdateConsumer;
import org.telegram.telegrambots.longpolling.starter.SpringLongPollingBot;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.photo.PhotoSize;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.InputStream;
import java.util.Comparator;

/**
 * Client Telegram (long polling). Accepte du texte et des photos : la plus grande taille de la photo
 * est téléchargée et envoyée à l'agent avec sa légende (multimodal).
 * Actif seulement si TELEGRAM_BOT_TOKEN est défini.
 */
@Component
@ConditionalOnExpression("!'${telegram.bot.token:}'.isEmpty()")
public class TelegramBot implements SpringLongPollingBot, LongPollingSingleThreadUpdateConsumer {

    private static final Logger log = LoggerFactory.getLogger(TelegramBot.class);
    private static final int TELEGRAM_MAX_LENGTH = 4096;

    private final String botToken;
    private final TelegramClient telegramClient;
    private final EbankAgent agent;

    public TelegramBot(@Value("${telegram.bot.token}") String botToken, EbankAgent agent) {
        this.botToken = botToken;
        this.telegramClient = new OkHttpTelegramClient(botToken);
        this.agent = agent;
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    @Override
    public LongPollingUpdateConsumer getUpdatesConsumer() {
        return this;
    }

    @Override
    public void consume(Update update) {
        if (!update.hasMessage()) return;
        Message message = update.getMessage();
        String chatId = message.getChatId().toString();
        try {
            telegramClient.execute(SendChatAction.builder().chatId(chatId).action(ActionType.TYPING.toString()).build());
            String answer;
            if (message.hasPhoto()) {
                String caption = message.getCaption() != null ? message.getCaption() : "Que vois-tu sur cette image ?";
                answer = agent.ask("telegram-" + chatId, caption, downloadLargestPhoto(message));
            } else if (message.hasText()) {
                answer = agent.ask("telegram-" + chatId, message.getText());
            } else {
                return;
            }
            if (answer.length() > TELEGRAM_MAX_LENGTH) answer = answer.substring(0, TELEGRAM_MAX_LENGTH);
            telegramClient.execute(SendMessage.builder().chatId(chatId).text(answer).build());
        } catch (Exception e) {
            log.error("Traitement du message Telegram impossible", e);
        }
    }

    private byte[] downloadLargestPhoto(Message message) throws Exception {
        PhotoSize largest = message.getPhoto().stream()
                .max(Comparator.comparing(PhotoSize::getFileSize))
                .orElseThrow();
        File file = telegramClient.execute(new GetFile(largest.getFileId()));
        try (InputStream in = telegramClient.downloadFileAsStream(file)) {
            return in.readAllBytes();
        }
    }
}
