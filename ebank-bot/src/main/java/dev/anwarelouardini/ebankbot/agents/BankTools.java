package dev.anwarelouardini.ebankbot.agents;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

// Le bot appelle les outils avec son propre compte : c'est ici que les droits de l'utilisateur sont appliqués
@Component
public class BankTools {
    private static final Set<String> CUSTOMER_TOOLS = Set.of("listerComptesDuClient", "calculerSoldeTotal");

    private final ToolCallbackProvider tools;

    public BankTools(ToolCallbackProvider tools) {
        this.tools = tools;
    }

    public List<ToolCallback> forUser(BankUser user) {
        if (user.advisor()) return List.of(tools.getToolCallbacks());
        if (user.customerId() == null) return List.of();
        return Stream.of(tools.getToolCallbacks())
                .filter(tool -> CUSTOMER_TOOLS.contains(tool.getToolDefinition().name()))
                .<ToolCallback>map(tool -> new OwnAccountsTool(tool, user.customerId()))
                .toList();
    }

}
