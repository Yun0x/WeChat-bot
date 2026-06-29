package com.yuno.aichat.reply;

import com.yuno.aichat.common.StringUtil;
import org.springframework.stereotype.Component;

@Component
public class ReplyPostProcessor {
    public String clean(String reply) {
        if (reply == null) {
            return "";
        }
        String result = reply.trim();
        result = result.replaceFirst("^@\\S+\\s*", "");
        result = result.replaceAll("[~～]{2,}", "～");
        int waveCount = count(result, '～') + count(result, '~');
        if (waveCount > 2 && result.length() < 300) {
            result = result.replace("～", "").replace("~", "");
        }
        result = result.replaceAll("(嘿嘿|哈哈|呀|呢|哦|啦)([，。！!]?\\s*)\\1+", "$1$2");
        return StringUtil.trimToEmpty(result);
    }

    private int count(String value, char target) {
        int count = 0;
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) == target) {
                count++;
            }
        }
        return count;
    }
}
