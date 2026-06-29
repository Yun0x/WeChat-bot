package com.yuno.aichat.command;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.identity.IdentityProfileService;
import org.springframework.stereotype.Component;

@Component
public class SelfIdentifyCommandHandler implements CommandHandler {
    private final IdentityProfileService identityProfileService;

    public SelfIdentifyCommandHandler(IdentityProfileService identityProfileService) {
        this.identityProfileService = identityProfileService;
    }

    public boolean supports(String commandText) {
        return commandText != null && commandText.startsWith("/我是");
    }

    public CommandResult handle(CommandContext context) {
        String nickname = context.getCommandText().replaceFirst("^/我是\\s*", "").trim();
        if (StringUtil.isBlank(nickname)) {
            return CommandResult.handled(commandName(), "格式是：/我是 你的昵称");
        }
        String error = identityProfileService.selfIdentify(context.getConversationContext(), nickname);
        if (StringUtil.isNotBlank(error)) {
            return CommandResult.handled(commandName(), error);
        }
        return CommandResult.handled(commandName(), "好，之后我会把你记成：" + nickname);
    }

    public String commandName() {
        return "self_identify";
    }
}
