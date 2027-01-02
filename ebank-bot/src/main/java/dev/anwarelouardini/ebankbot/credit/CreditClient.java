package dev.anwarelouardini.ebankbot.credit;

import java.math.BigDecimal;
import java.util.List;

// Le client est toujours désigné par son chatId, donné par Telegram : jamais par ce qu'il écrit
public interface CreditClient {

    void link(String code, long chatId);

    CreditSummary submit(long chatId, BigDecimal amount, int durationMonths);

    List<CreditSummary> findAll(long chatId);
}
