package dev.anwarelouardini.ebankbot.telegram;

import dev.anwarelouardini.ebankbot.agents.BankUser;
import dev.anwarelouardini.ebankbot.agents.EbankAIAgent;
import dev.anwarelouardini.ebankbot.credit.CreditConversation;
import jakarta.annotation.PostConstruct;
import net.dv8tion.jda.api.utils.SplitUtil;
import net.dv8tion.jda.api.utils.SplitUtil.Strategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class TelegramBot extends TelegramLongPollingBot {
    private static final Logger log = LoggerFactory.getLogger(TelegramBot.class);
    private static final int MAX_LENGTH = 4096;
    @Value("${telegram.token}")
    private String telegramBotToken;
    private EbankAIAgent aiAgent;
    private final CreditConversation creditConversation;

    public TelegramBot(EbankAIAgent aiAgent, CreditConversation creditConversation) {
        this.aiAgent = aiAgent;
        this.creditConversation = creditConversation;
    }
    @PostConstruct
    public void registerTelegramBot(){
        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void onUpdateReceived(Update telegraRequest) {
        try {
            if(!telegraRequest.hasMessage()) return;
            String messageText = telegraRequest.getMessage().getText();
            Long chatId = telegraRequest.getMessage().getChatId();
            // La liaison, le dépôt et le suivi d'un crédit ne passent pas par le modèle d'IA
            if (messageText != null) {
                Optional<String> creditReply = creditConversation.reply(chatId, messageText);
                if (creditReply.isPresent()) {
                    sendTextMessage(chatId, creditReply.get());
                    return;
                }
            }
            List<PhotoSize> photos = telegraRequest.getMessage().getPhoto();
            List<Media> mediaList = new ArrayList<>();
            String caption =null;
            if (photos!=null){
                caption = telegraRequest.getMessage().getCaption();
                if (caption==null) caption="What do see in this image";

                for (PhotoSize ps : photos){
                    String fileId = ps.getFileId();
                    GetFile getFile = new GetFile();
                    getFile.setFileId(fileId);
                    File file = execute(getFile);
                    String filePath = file.getFilePath();
                    String textUrl = "https://api.telegram.org/file/bot"
                            +getBotToken()+"/"+filePath;
                    URL fileUrl = new URL(textUrl);
                    mediaList.add(Media.builder()
                            .id(fileId)
                            .mimeType(MimeTypeUtils.IMAGE_PNG)
                            .data(new UrlResource(fileUrl))
                            .build());
                }
            }
            String query = messageText!=null?messageText:caption;
            if (query == null) {
                // Autocollant, message vocal, fichier... Dans un groupe, le bot les ignore
                if (chatId > 0) sendTextMessage(chatId, "Je lis seulement le texte et les photos.");
                return;
            }
            UserMessage userMessage = UserMessage.builder()
                    .text(query)
                    .media(mediaList)
                    .build();
            sendTypingQuestion(chatId);
            String answer = aiAgent.chat(new Prompt(userMessage), BankUser.unknown("telegram:" + chatId));
            sendTextMessage(chatId, answer);
        } catch (Exception e) {
            // Seulement le type : le texte d'une erreur peut contenir l'adresse d'une photo, donc le token du bot
            log.error("Message Telegram non traité : {}", e.getClass().getName());
            apologize(telegraRequest.getMessage().getChatId());
        }
    }

    private void apologize(long chatId) {
        try {
            sendTextMessage(chatId, "Le service est indisponible pour le moment. Réessayez dans un instant.");
        } catch (TelegramApiException e) {
            log.error("Telegram est injoignable : {}", e.getClass().getName());
        }
    }

    @Override
    public String getBotUsername() {
        return "AnwarAIBot";
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }

    private void sendTextMessage(long chatId, String text) throws TelegramApiException {
        // Telegram refuse un message trop long : on l'envoie en plusieurs parties
        for (String part : SplitUtil.split(text, MAX_LENGTH, Strategy.NEWLINE, Strategy.WHITESPACE, Strategy.ANYWHERE)) {
            execute(new SendMessage(String.valueOf(chatId), part));
        }
    }
    private void sendTypingQuestion(long chatId) throws TelegramApiException {
        SendChatAction sendChatAction = new SendChatAction();
        sendChatAction.setChatId(String.valueOf(chatId));
        sendChatAction.setAction(ActionType.TYPING);
        execute(sendChatAction);
    }
}