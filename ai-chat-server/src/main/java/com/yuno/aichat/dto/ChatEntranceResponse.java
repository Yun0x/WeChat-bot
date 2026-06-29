package com.yuno.aichat.dto;

import java.util.List;

public class ChatEntranceResponse {
    private Boolean needReply;
    private String replyType;
    private String reply;
    private String stickerKey;
    private String stickerPath;
    private String voicePath;
    private List<OutboundFile> files;
    private String replyReason;
    private String traceId;

    public static ChatEntranceResponse none(String reason) {
        ChatEntranceResponse response = new ChatEntranceResponse();
        response.setNeedReply(false);
        response.setReplyType("none");
        response.setReply(null);
        response.setStickerKey(null);
        response.setStickerPath(null);
        response.setVoicePath(null);
        response.setReplyReason(reason);
        return response;
    }

    public static ChatEntranceResponse text(String reply, String reason) {
        ChatEntranceResponse response = new ChatEntranceResponse();
        response.setNeedReply(true);
        response.setReplyType("text");
        response.setReply(reply);
        response.setReplyReason(reason);
        return response;
    }

    public Boolean getNeedReply() {
        return needReply;
    }

    public void setNeedReply(Boolean needReply) {
        this.needReply = needReply;
    }

    public String getReplyType() {
        return replyType;
    }

    public void setReplyType(String replyType) {
        this.replyType = replyType;
    }

    public String getReply() {
        return reply;
    }

    public void setReply(String reply) {
        this.reply = reply;
    }

    public String getStickerKey() {
        return stickerKey;
    }

    public void setStickerKey(String stickerKey) {
        this.stickerKey = stickerKey;
    }

    public String getStickerPath() {
        return stickerPath;
    }

    public void setStickerPath(String stickerPath) {
        this.stickerPath = stickerPath;
    }

    public String getVoicePath() {
        return voicePath;
    }

    public void setVoicePath(String voicePath) {
        this.voicePath = voicePath;
    }

    public List<OutboundFile> getFiles() {
        return files;
    }

    public void setFiles(List<OutboundFile> files) {
        this.files = files;
    }

    public String getReplyReason() {
        return replyReason;
    }

    public void setReplyReason(String replyReason) {
        this.replyReason = replyReason;
    }

    public String getTraceId() {
        return traceId;
    }

    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    public static class OutboundFile {
        private String fileKey;
        private String fileName;
        private String fileType;
        private String filePath;
        private String mimeType;
        private Long fileSize;

        public String getFileKey() { return fileKey; }
        public void setFileKey(String fileKey) { this.fileKey = fileKey; }
        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName; }
        public String getFileType() { return fileType; }
        public void setFileType(String fileType) { this.fileType = fileType; }
        public String getFilePath() { return filePath; }
        public void setFilePath(String filePath) { this.filePath = filePath; }
        public String getMimeType() { return mimeType; }
        public void setMimeType(String mimeType) { this.mimeType = mimeType; }
        public Long getFileSize() { return fileSize; }
        public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    }
}
