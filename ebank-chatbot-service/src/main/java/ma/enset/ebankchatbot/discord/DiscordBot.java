package ma.enset.ebankchatbot.discord;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import ma.enset.ebankchatbot.agent.EbankAgent;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

/**
 * Client Discord (JDA). Répond en message privé, quand on le mentionne, ou aux messages qui
 * commencent par « !agent ». Actif seulement si DISCORD_BOT_TOKEN est défini
 * (activer l'intent « Message Content » dans le portail développeur Discord).
 */
@Component
@ConditionalOnExpression("!'${discord.bot.token:}'.isEmpty()")
public class DiscordBot extends ListenerAdapter {

    private static final int DISCORD_MAX_LENGTH = 2000;
    private static final String COMMAND = "!agent";

    private final String botToken;
    private final EbankAgent agent;
    private JDA jda;

    public DiscordBot(@Value("${discord.bot.token}") String botToken, EbankAgent agent) {
        this.botToken = botToken;
        this.agent = agent;
    }

    @PostConstruct
    public void start() {
        jda = JDABuilder.createDefault(botToken)
                .enableIntents(GatewayIntent.MESSAGE_CONTENT, GatewayIntent.DIRECT_MESSAGES)
                .addEventListeners(this)
                .build();
    }

    @PreDestroy
    public void stop() {
        if (jda != null) jda.shutdown();
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) return;
        String content = event.getMessage().getContentRaw().trim();
        boolean privateMessage = event.isFromType(ChannelType.PRIVATE);
        boolean mentioned = event.getMessage().getMentions().isMentioned(event.getJDA().getSelfUser());
        boolean command = content.startsWith(COMMAND);
        if (!privateMessage && !mentioned && !command) return;

        String question = content
                .replace(COMMAND, "")
                .replace(event.getJDA().getSelfUser().getAsMention(), "")
                .trim();
        if (question.isEmpty()) return;

        event.getChannel().sendTyping().queue();
        String answer = agent.ask("discord-" + event.getChannel().getId(), question);
        if (answer.length() > DISCORD_MAX_LENGTH) answer = answer.substring(0, DISCORD_MAX_LENGTH);
        event.getMessage().reply(answer).queue();
    }
}
