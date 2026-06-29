package com.yuno.aichat.file;

import com.yuno.aichat.dto.ChatEntranceResponse;

public class GeneratedFileResult {
    private String fileKey;
    private String fileName;
    private String fileType;
    private String filePath;
    private String absolutePath;
    private String mimeType;
    private Long fileSize;
    private String sha256;

    public ChatEntranceResponse.OutboundFile toOutboundFile() {
        ChatEntranceResponse.OutboundFile file = new ChatEntranceResponse.OutboundFile();
        file.setFileKey(fileKey);
        file.setFileName(fileName);
        file.setFileType(fileType);
        file.setFilePath(filePath);
        file.setMimeType(mimeType);
        file.setFileSize(fileSize);
        return file;
    }

    public String getFileKey() { return fileKey; }
    public void setFileKey(String fileKey) { this.fileKey = fileKey; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getAbsolutePath() { return absolutePath; }
    public void setAbsolutePath(String absolutePath) { this.absolutePath = absolutePath; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public String getSha256() { return sha256; }
    public void setSha256(String sha256) { this.sha256 = sha256; }
}
