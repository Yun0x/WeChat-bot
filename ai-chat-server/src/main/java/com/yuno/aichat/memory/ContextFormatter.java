package com.yuno.aichat.memory;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.domain.ChatMessageRecord;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.List;

@Component
public class ContextFormatter {
    public String formatForSummary(List<ChatMessageRecord> records, int maxChars) {
        StringBuilder sb = new StringBuilder();
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        if (records == null) {
            return "";
        }
        for (ChatMessageRecord record : records) {
            String time = record.getCreateTime() == null ? "" : format.format(record.getCreateTime());
            String sender = "assistant".equals(record.getRole()) ? "机器人" : StringUtil.firstNotBlank(record.getSenderName(), "未知发送人");
            String line = "[" + time + "] " + sender + "：" + StringUtil.limit(record.getContent(), 600);
            if (sb.length() + line.length() + 1 > maxChars) {
                break;
            }
            sb.append(line).append('\n');
        }
        return sb.toString();
    }
}
