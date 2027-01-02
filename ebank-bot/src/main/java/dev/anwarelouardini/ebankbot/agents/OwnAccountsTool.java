package dev.anwarelouardini.ebankbot.agents;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;

// L'id du client vient du token : le modèle ne le voit pas et ne peut pas en choisir un autre
class OwnAccountsTool implements ToolCallback {
    private final ToolCallback tool;
    private final String input;

    OwnAccountsTool(ToolCallback tool, Long customerId) {
        this.tool = tool;
        this.input = "{\"clientId\":" + customerId + "}";
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return ToolDefinition.builder()
                .name(tool.getToolDefinition().name())
                .description(tool.getToolDefinition().description() + " Porte toujours sur le client connecté.")
                .inputSchema("{\"type\":\"object\",\"properties\":{}}")
                .build();
    }

    @Override
    public String call(String ignored) {
        return tool.call(input);
    }

    @Override
    public String call(String ignored, ToolContext context) {
        return tool.call(input, context);
    }

}
