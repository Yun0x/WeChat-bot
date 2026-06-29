package com.yuno.aichat.repository;

import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.file.GeneratedFileResult;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;

@Repository
public class GeneratedFileRepository {
    private final JdbcTemplate jdbcTemplate;

    public GeneratedFileRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void insert(ConversationContext context, GeneratedFileResult file, String sourceType) {
        jdbcTemplate.update("INSERT INTO bot_generated_file (trace_id, file_key, file_name, file_ext, mime_type, relative_path, absolute_path, file_size, file_sha256, chat_type, room_name, contact_name, sender_name, source_type, enabled) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)",
                context.getTraceId(),
                file.getFileKey(),
                file.getFileName(),
                file.getFileType(),
                file.getMimeType(),
                file.getFilePath(),
                file.getAbsolutePath(),
                file.getFileSize(),
                file.getSha256(),
                context.getChatType(),
                context.getRoomName(),
                context.getContactName(),
                context.getSenderName(),
                sourceType == null ? "command" : sourceType);
    }

    public GeneratedFileResult findLatestBySessionAndFileName(ConversationContext context, String fileName) {
        try {
            if ("room".equals(context.getChatType())) {
                return jdbcTemplate.queryForObject("SELECT * FROM bot_generated_file WHERE enabled = 1 AND chat_type = 'room' "
                                + "AND room_name = ? AND file_name = ? ORDER BY id DESC LIMIT 1",
                        mapper(), context.getRoomName(), fileName);
            }
            return jdbcTemplate.queryForObject("SELECT * FROM bot_generated_file WHERE enabled = 1 AND chat_type = 'private' "
                            + "AND contact_name = ? AND file_name = ? ORDER BY id DESC LIMIT 1",
                    mapper(), context.getContactName(), fileName);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    private RowMapper<GeneratedFileResult> mapper() {
        return new RowMapper<GeneratedFileResult>() {
            public GeneratedFileResult mapRow(ResultSet rs, int rowNum) throws SQLException {
                GeneratedFileResult result = new GeneratedFileResult();
                result.setFileKey(rs.getString("file_key"));
                result.setFileName(rs.getString("file_name"));
                result.setFileType(rs.getString("file_ext"));
                result.setMimeType(rs.getString("mime_type"));
                result.setFilePath(rs.getString("relative_path"));
                result.setAbsolutePath(rs.getString("absolute_path"));
                result.setFileSize(rs.getLong("file_size"));
                result.setSha256(rs.getString("file_sha256"));
                return result;
            }
        };
    }
}
