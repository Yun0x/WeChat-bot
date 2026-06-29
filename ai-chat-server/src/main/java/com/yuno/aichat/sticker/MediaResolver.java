package com.yuno.aichat.sticker;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.configcenter.BotConfigCenter;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.domain.MediaAsset;
import com.yuno.aichat.dto.ChatEntranceResponse;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class MediaResolver {
    private static final Pattern STICKER_PATTERN = Pattern.compile("\\[sticker:([a-zA-Z0-9_-]+)]");
    private static final Set<String> SENSITIVE_STICKERS = new HashSet<String>();

    static {
        SENSITIVE_STICKERS.add("shot");
        SENSITIVE_STICKERS.add("punch_you");
        SENSITIVE_STICKERS.add("bite_dead");
        SENSITIVE_STICKERS.add("dog_bark");
    }

    private final BotConfigCenter configCenter;
    private final Random random = new Random();

    public MediaResolver(BotConfigCenter configCenter) {
        this.configCenter = configCenter;
    }

    public ChatEntranceResponse buildResponse(ConversationContext context, String reply, String reason) {
        String cleanReply = stripStickerMarker(reply);
        ChatEntranceResponse response = ChatEntranceResponse.text(cleanReply, reason);
        if (!isStickerEnabled(context)) {
            return response;
        }

        List<MediaAsset> stickers = enabledStickers();
        if (stickers.isEmpty()) {
            return response;
        }

        String markerKey = firstMarker(reply);
        boolean explicitRequest = isExplicitStickerRequest(context.getContent());
        boolean serious = isSeriousContext(context, cleanReply, reason) && !explicitRequest;

        MediaAsset selected = null;
        String selectedReason = reason;
        if (StringUtil.isNotBlank(markerKey) && !serious) {
            MediaAsset markerAsset = findSticker(stickers, markerKey);
            if (markerAsset != null && allowedInCurrentText(markerAsset, context.getContent(), cleanReply)) {
                selected = markerAsset;
                selectedReason = "sticker_marker";
            }
        }

        if (selected == null && !serious) {
            StickerCandidate candidate = bestTriggeredSticker(stickers, context.getContent(), cleanReply);
            if (candidate != null && shouldSendSticker(context, explicitRequest, candidate.strong)) {
                selected = candidate.asset;
                selectedReason = "sticker_trigger";
            }
        }

        if (selected == null) {
            return response;
        }

        ChatEntranceResponse.OutboundFile file = toOutboundFile(selected);
        response.setFiles(Collections.singletonList(file));
        response.setStickerKey(selected.getAssetKey());
        response.setStickerPath(selected.getFilePath());
        response.setReplyReason(selectedReason);
        if (StringUtil.isBlank(cleanReply)) {
            response.setReplyType("file");
            response.setReply(null);
        } else {
            response.setReplyType("mixed_file");
            response.setReply(cleanReply);
        }
        return response;
    }

    private boolean isStickerEnabled(ConversationContext context) {
        if ("private".equals(context.getChatType()) && context.getContactConfig() != null && context.getContactConfig().getStickerEnabled() != null) {
            return context.getContactConfig().getStickerEnabled() == 1;
        }
        if ("room".equals(context.getChatType()) && context.getRoomConfig() != null && context.getRoomConfig().getStickerEnabled() != null) {
            return context.getRoomConfig().getStickerEnabled() == 1;
        }
        return true;
    }

    private List<MediaAsset> enabledStickers() {
        List<MediaAsset> result = new ArrayList<MediaAsset>();
        List<MediaAsset> assets = configCenter.getSnapshot().getMediaAssets();
        for (MediaAsset asset : assets) {
            if (asset != null && "sticker".equals(asset.getAssetType()) && asset.getEnabled() != null && asset.getEnabled() == 1) {
                result.add(asset);
            }
        }
        return result;
    }

    private String firstMarker(String reply) {
        Matcher matcher = STICKER_PATTERN.matcher(reply == null ? "" : reply);
        return matcher.find() ? matcher.group(1) : "";
    }

    private String stripStickerMarker(String reply) {
        return STICKER_PATTERN.matcher(reply == null ? "" : reply).replaceAll("").trim();
    }

    private MediaAsset findSticker(List<MediaAsset> assets, String key) {
        for (MediaAsset asset : assets) {
            if (key.equals(asset.getAssetKey())) {
                return asset;
            }
        }
        return null;
    }

    private StickerCandidate bestTriggeredSticker(List<MediaAsset> stickers, String userText, String reply) {
        StickerCandidate best = null;
        for (MediaAsset asset : stickers) {
            int score = triggerScore(asset, userText, reply);
            if (score <= 0) {
                continue;
            }
            if (!allowedInCurrentText(asset, userText, reply)) {
                continue;
            }
            int weightedScore = score + (asset.getWeight() == null ? 10 : asset.getWeight());
            StickerCandidate current = new StickerCandidate(asset, weightedScore, score >= 2);
            if (best == null || current.score > best.score) {
                best = current;
            }
        }
        return best;
    }

    private int triggerScore(MediaAsset asset, String userText, String reply) {
        String combined = StringUtil.trimToEmpty(userText) + "\n" + StringUtil.trimToEmpty(reply);
        int score = 0;
        String words = asset.getTriggerWords();
        if (StringUtil.isBlank(words)) {
            return 0;
        }
        String[] parts = words.split(",");
        for (String part : parts) {
            String word = StringUtil.trimToEmpty(part);
            if (word.length() > 0 && combined.contains(word)) {
                score++;
            }
        }
        return score;
    }

    private boolean shouldSendSticker(ConversationContext context, boolean explicitRequest, boolean strongTrigger) {
        int probability;
        if (explicitRequest) {
            probability = 60;
        } else if (strongTrigger) {
            probability = 25;
        } else if ("private".equals(context.getChatType())) {
            probability = 12;
        } else {
            probability = 8;
        }
        return random.nextInt(100) < probability;
    }

    private boolean isExplicitStickerRequest(String text) {
        String content = StringUtil.trimToEmpty(text);
        return content.contains("发表情")
                || content.contains("来个表情")
                || content.contains("表情包")
                || content.contains("图呢")
                || content.contains("可爱一点");
    }

    private boolean isSeriousContext(ConversationContext context, String reply, String reason) {
        String combined = (StringUtil.trimToEmpty(context.getContent()) + "\n" + StringUtil.trimToEmpty(reply)).toLowerCase(Locale.ROOT);
        if ("summary".equals(reason) || "command".equals(reason)) {
            return true;
        }
        return combined.contains("sql")
                || combined.contains("代码")
                || combined.contains("报错")
                || combined.contains("异常")
                || combined.contains("日志")
                || combined.contains("排查")
                || combined.contains("接口")
                || combined.contains("总结")
                || combined.contains("error")
                || combined.contains("exception")
                || combined.contains("```");
    }

    private boolean allowedInCurrentText(MediaAsset asset, String userText, String reply) {
        if (!SENSITIVE_STICKERS.contains(asset.getAssetKey())) {
            return true;
        }
        String combined = StringUtil.trimToEmpty(userText) + "\n" + StringUtil.trimToEmpty(reply);
        boolean sensitiveViolence = combined.contains("杀")
                || combined.contains("枪")
                || combined.contains("打死")
                || combined.contains("威胁")
                || combined.contains("攻击")
                || combined.contains("伤害")
                || combined.contains("弄死");
        if (sensitiveViolence) {
            return false;
        }
        return random.nextInt(100) < 20;
    }

    private ChatEntranceResponse.OutboundFile toOutboundFile(MediaAsset asset) {
        ChatEntranceResponse.OutboundFile file = new ChatEntranceResponse.OutboundFile();
        file.setFileKey(asset.getAssetKey());
        file.setFileName(fileName(asset.getFilePath()));
        file.setFileType("sticker");
        file.setFilePath(asset.getFilePath());
        file.setMimeType(mimeType(asset.getFilePath()));
        file.setFileSize(null);
        return file;
    }

    private String fileName(String path) {
        String value = StringUtil.trimToEmpty(path).replace("\\", "/");
        int index = value.lastIndexOf('/');
        return index >= 0 ? value.substring(index + 1) : value;
    }

    private String mimeType(String path) {
        String lower = StringUtil.trimToEmpty(path).toLowerCase(Locale.ROOT);
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        return "application/octet-stream";
    }

    private static class StickerCandidate {
        private final MediaAsset asset;
        private final int score;
        private final boolean strong;

        private StickerCandidate(MediaAsset asset, int score, boolean strong) {
            this.asset = asset;
            this.score = score;
            this.strong = strong;
        }
    }
}
