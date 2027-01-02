package dev.anwarelouardini.ebankbot.credit;

public class ChatNotLinkedException extends CreditRefusedException {
    public ChatNotLinkedException() {
        super("Ce chat n'est pas encore lié à votre compte E-Bank. Connectez-vous au site, ouvrez la page Telegram, "
                + "puis envoyez ici : /lier suivi du code affiché.");
    }
}
