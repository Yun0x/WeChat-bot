package com.yuno.aichat.file;

import com.yuno.aichat.common.StringUtil;
import com.yuno.aichat.config.FileWorkspaceProperties;
import com.yuno.aichat.conversation.ConversationContext;
import com.yuno.aichat.repository.GeneratedFileRepository;
import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class GeneratedFileService {
    private final FileWorkspaceProperties properties;
    private final GeneratedFileRepository repository;

    public GeneratedFileService(FileWorkspaceProperties properties, GeneratedFileRepository repository) {
        this.properties = properties;
        this.repository = repository;
    }

    public GeneratedFileResult writeTextFile(String fileName, String content, String ext, ConversationContext context) {
        byte[] bytes = content == null ? new byte[0] : content.getBytes(StandardCharsets.UTF_8);
        return writeBytesFile(fileName, bytes, ext, context);
    }

    public GeneratedFileResult writeBytesFile(String fileName, byte[] bytes, String ext, ConversationContext context) {
        try {
            byte[] safeBytes = bytes == null ? new byte[0] : bytes;
            String safeExt = normalizeExt(StringUtil.firstNotBlank(ext, extensionOf(fileName), "txt"));
            assertAllowedExt(safeExt);
            assertSize(safeBytes);

            String safeFileName = sanitizeFileName(fileName, safeExt);
            String tracePrefix = StringUtil.firstNotBlank(context.getTraceId(), StringUtil.traceId());
            String fileKey = "file_" + tracePrefix + "_" + System.currentTimeMillis();
            String datePath = new SimpleDateFormat("yyyy/MM/dd").format(new Date());
            Path workspace = workspaceRoot();
            Path dir = workspace.resolve(datePath).normalize();
            Files.createDirectories(dir);

            String physicalName = fileKey + "_" + safeFileName;
            Path target = dir.resolve(physicalName).normalize();
            if (!target.startsWith(workspace)) {
                throw new IllegalArgumentException("非法文件路径");
            }
            Files.write(target, safeBytes);

            String relativePath = datePath + "/" + physicalName;
            GeneratedFileResult result = new GeneratedFileResult();
            result.setFileKey(fileKey);
            result.setFileName(safeFileName);
            result.setFileType(safeExt);
            result.setFilePath(relativePath);
            result.setAbsolutePath(target.toString());
            result.setMimeType(mimeType(safeExt));
            result.setFileSize(Long.valueOf(safeBytes.length));
            result.setSha256(sha256(safeBytes));
            repository.insert(context, result, "command");
            System.out.println("文件生成完成：traceId=" + context.getTraceId()
                    + ", fileName=" + safeFileName
                    + ", ext=" + safeExt
                    + ", fileSize=" + safeBytes.length);
            return result;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("写入文件失败：" + e.getMessage(), e);
        }
    }

    // === text format helpers ===

    public GeneratedFileResult writeMarkdownFile(String fileName, String content, ConversationContext context) {
        return writeTextFile(fileName, content, "md", context);
    }

    public GeneratedFileResult writeLogFile(String fileName, String content, ConversationContext context) {
        return writeTextFile(fileName, content, "log", context);
    }

    // === html ===

    public GeneratedFileResult writeHtmlFile(String fileName, String bodyContent, ConversationContext context) {
        if (!bodyContent.contains("<body") && !bodyContent.contains("<html")) {
            bodyContent = wrapHtml(bodyContent, fileName);
        }
        return writeTextFile(fileName, bodyContent, "html", context);
    }

    private String wrapHtml(String content, String title) {
        String escaped = content
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br>\n");
        return "<!doctype html>\n<html lang=\"zh-CN\">\n<head>\n"
                + "<meta charset=\"utf-8\">\n"
                + "<title>" + safeTitle(title) + "</title>\n"
                + "<style>\nbody { font-family: -apple-system, BlinkMacSystemFont, \"Microsoft YaHei\", sans-serif; line-height: 1.7; padding: 32px; max-width: 800px; margin: 0 auto; }\n</style>\n"
                + "</head>\n<body>\n" + escaped + "\n</body>\n</html>";
    }

    private String safeTitle(String title) {
        String t = StringUtil.trimToEmpty(title).replace("<", "").replace(">", "").replace("&", "");
        return StringUtil.limit(t, 100);
    }

    // === xml ===

    public GeneratedFileResult writeXmlFile(String fileName, String content, ConversationContext context) {
        if (!content.trim().startsWith("<")) {
            content = wrapXml(content);
        }
        return writeTextFile(fileName, content, "xml", context);
    }

    private String wrapXml(String content) {
        String escaped = content
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<document>\n  <content>" + escaped + "</content>\n</document>";
    }

    // === json ===

    public GeneratedFileResult writeJsonFile(String fileName, String content, ConversationContext context) {
        if (!content.trim().startsWith("{") && !content.trim().startsWith("[")) {
            content = "{\n  \"content\": " + escapeJsonValue(content) + "\n}";
        }
        return writeTextFile(fileName, content, "json", context);
    }

    private String escapeJsonValue(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\"";
    }

    // === csv ===

    public GeneratedFileResult writeCsvFile(String fileName, List<String[]> rows, ConversationContext context) {
        StringBuilder sb = new StringBuilder();
        if (rows != null) {
            for (String[] row : rows) {
                java.util.List<String> cells = new java.util.ArrayList<String>();
                if (row != null) {
                    for (String cell : row) {
                        cells.add(csvCell(cell));
                    }
                }
                sb.append(String.join(",", cells)).append('\n');
            }
        }
        return writeTextFile(fileName, sb.toString(), "csv", context);
    }

    public GeneratedFileResult writeCsvFromAiContent(String fileName, String aiContent, ConversationContext context) {
        java.util.List<String[]> rows = parseMarkdownTable(aiContent);
        if (rows.isEmpty()) {
            rows = linesToCsvRows(aiContent);
        }
        return writeCsvFile(fileName, rows, context);
    }

    private java.util.List<String[]> parseMarkdownTable(String content) {
        java.util.List<String[]> result = new java.util.ArrayList<String[]>();
        String[] lines = content.split("\\r?\\n");
        boolean inTable = false;
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("|") && trimmed.endsWith("|")) {
                if (trimmed.matches("\\|[\\s\\-:]+\\|.*")) {
                    continue; // separator row
                }
                String[] cells = trimmed.substring(1, trimmed.length() - 1).split("\\|");
                String[] row = new String[cells.length];
                for (int i = 0; i < cells.length; i++) {
                    row[i] = cells[i].trim();
                }
                result.add(row);
                inTable = true;
            } else {
                inTable = false;
            }
        }
        return result;
    }

    private java.util.List<String[]> linesToCsvRows(String content) {
        java.util.List<String[]> result = new java.util.ArrayList<String[]>();
        result.add(new String[]{"序号", "内容"});
        String[] lines = content.split("\\r?\\n");
        int index = 1;
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.length() > 0) {
                result.add(new String[]{String.valueOf(index++), trimmed});
            }
        }
        return result;
    }

    // === xlsx ===

    public GeneratedFileResult writeXlsxFile(String fileName, java.util.List<String> headers,
                                              java.util.List<java.util.List<String>> rows, ConversationContext context) {
        try {
            XSSFWorkbook workbook = new XSSFWorkbook();
            XSSFSheet sheet = workbook.createSheet("Sheet1");
            int rowIndex = 0;
            if (headers != null && !headers.isEmpty()) {
                Row row = sheet.createRow(rowIndex++);
                for (int i = 0; i < headers.size(); i++) {
                    Cell cell = row.createCell(i);
                    cell.setCellValue(headers.get(i));
                }
            }
            if (rows != null) {
                for (java.util.List<String> sourceRow : rows) {
                    Row row = sheet.createRow(rowIndex++);
                    if (sourceRow == null) continue;
                    for (int i = 0; i < sourceRow.size(); i++) {
                        row.createCell(i).setCellValue(sourceRow.get(i));
                    }
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            workbook.close();
            return writeBytesFile(fileName, out.toByteArray(), "xlsx", context);
        } catch (Throwable e) {
            throw new IllegalStateException("写入 xlsx 文件失败：" + e.getMessage(), e);
        }
    }

    public GeneratedFileResult writeXlsxFromAiContent(String fileName, String aiContent, ConversationContext context) {
        try {
            java.util.List<String[]> tableRows = parseMarkdownTable(aiContent);
            if (!tableRows.isEmpty()) {
                java.util.List<String> headers = new java.util.ArrayList<String>();
                String[] first = tableRows.get(0);
                for (String h : first) headers.add(h);
                java.util.List<java.util.List<String>> dataRows = new java.util.ArrayList<java.util.List<String>>();
                for (int i = 1; i < tableRows.size(); i++) {
                    dataRows.add(java.util.Arrays.asList(tableRows.get(i)));
                }
                return writeXlsxFile(fileName, headers, dataRows, context);
            }
            java.util.List<String> headers = new java.util.ArrayList<String>();
            headers.add("序号"); headers.add("内容");
            java.util.List<java.util.List<String>> rows = new java.util.ArrayList<java.util.List<String>>();
            String[] lines = aiContent.split("\\r?\\n");
            int index = 1;
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.length() > 0) {
                    java.util.List<String> row = new java.util.ArrayList<String>();
                    row.add(String.valueOf(index++)); row.add(trimmed);
                    rows.add(row);
                }
            }
            return writeXlsxFile(fileName, headers, rows, context);
        } catch (Throwable e) {
            System.err.println("XLSX 生成失败，尝试降级为 CSV：" + e.getMessage());
            try {
                return writeCsvFromAiContent(changeExtension(fileName, "csv"), aiContent, context);
            } catch (Exception csvError) {
                System.err.println("CSV 降级失败，降级为 TXT：" + csvError.getMessage());
                return writeTextFile(changeExtension(fileName, "txt"), aiContent, "txt", context);
            }
        }
    }

    // === pdf ===

    public GeneratedFileResult writePdfFile(String fileName, String content, ConversationContext context) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Document document = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter.getInstance(document, out);
            document.open();

            Font pdfFont = new Font(Font.TIMES_ROMAN, 12, Font.NORMAL);
            try {
                BaseFont bf = BaseFont.createFont("STSong-Light", "UniGB-UCS2-H", BaseFont.NOT_EMBEDDED);
                pdfFont = new Font(bf, 12, Font.NORMAL);
            } catch (Exception e) {
                // fallback to default font, CJK may not render
            }

            String[] paragraphs = content.split("\\r?\\n");
            for (String para : paragraphs) {
                String trimmed = para.trim();
                if (trimmed.length() == 0) {
                    document.add(new Paragraph(" "));
                } else {
                    try {
                        document.add(new Paragraph(trimmed, pdfFont));
                    } catch (Exception e) {
                        document.add(new Paragraph(trimmed));
                    }
                }
            }

            document.close();
            return writeBytesFile(fileName, out.toByteArray(), "pdf", context);
        } catch (Throwable e) {
            System.err.println("PDF 生成失败，降级为 TXT：" + e.getMessage());
            return writeTextFile(changeExtension(fileName, "txt"), content, "txt", context);
        }
    }

    // === docx ===

    public GeneratedFileResult writeDocxFile(String fileName, String content, ConversationContext context) {
        try {
            XWPFDocument document = new XWPFDocument();
            String[] paragraphs = content.split("\\r?\\n");
            for (String para : paragraphs) {
                XWPFParagraph paragraph = document.createParagraph();
                XWPFRun run = paragraph.createRun();
                String trimmed = para.trim();
                if (trimmed.length() > 0) {
                    run.setText(trimmed);
                    // first line as heading
                    if (paragraphs.length > 1 && para == paragraphs[0] && trimmed.length() < 80) {
                        run.setBold(true);
                        run.setFontSize(16);
                    } else {
                        run.setFontSize(12);
                    }
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.write(out);
            document.close();
            return writeBytesFile(fileName, out.toByteArray(), "docx", context);
        } catch (Throwable e) {
            System.err.println("DOCX 生成失败，降级为 TXT：" + e.getMessage());
            return writeTextFile(changeExtension(fileName, "txt"), content, "txt", context);
        }
    }

    // === unified entry ===

    public GeneratedFileResult writeGeneratedFile(String fileName, String content, String format, ConversationContext context) {
        String ext = normalizeExt(StringUtil.firstNotBlank(format, extensionOf(fileName)));
        switch (ext) {
            case "md":    return writeMarkdownFile(fileName, content, context);
            case "log":   return writeLogFile(fileName, content, context);
            case "html":  return writeHtmlFile(fileName, content, context);
            case "xml":   return writeXmlFile(fileName, content, context);
            case "json":  return writeJsonFile(fileName, content, context);
            case "csv":   return writeCsvFromAiContent(fileName, content, context);
            case "xlsx":  return writeXlsxFromAiContent(fileName, content, context);
            case "pdf":   return writePdfFile(fileName, content, context);
            case "docx":  return writeDocxFile(fileName, content, context);
            default:      return writeTextFile(fileName, content, ext, context);
        }
    }

    public static final java.util.List<String> SUPPORTED_FORMATS = java.util.Arrays.asList(
            "txt", "md", "log", "json", "csv", "html", "xml", "pdf", "docx", "xlsx"
    );

    // === lookup ===

    public GeneratedFileResult findLatestByFileName(ConversationContext context, String fileName) {
        String safeFileName = sanitizeFileName(fileName, extensionOf(fileName));
        return repository.findLatestBySessionAndFileName(context, safeFileName);
    }

    // === internal ===

    private Path workspaceRoot() {
        return Paths.get(StringUtil.firstNotBlank(properties.getWorkspace(), "./data/bot-files")).toAbsolutePath().normalize();
    }

    private void assertAllowedExt(String ext) {
        Set<String> allowed = new HashSet<String>();
        String configured = StringUtil.firstNotBlank(properties.getAllowedExtensions(),
                "txt,md,log,json,csv,html,xml,pdf,docx,xlsx,png,jpg,jpeg,webp,gif");
        for (String item : configured.split(",")) {
            if (StringUtil.isNotBlank(item)) {
                allowed.add(item.trim().toLowerCase(Locale.ROOT).replace(".", ""));
            }
        }
        if (!allowed.contains(ext)) {
            throw new IllegalArgumentException("不允许的文件类型：" + ext);
        }
    }

    private void assertSize(byte[] bytes) {
        int maxMb = properties.getMaxFileSizeMb() == null ? 20 : properties.getMaxFileSizeMb();
        long maxBytes = maxMb * 1024L * 1024L;
        if (bytes.length > maxBytes) {
            throw new IllegalArgumentException("文件超过大小限制：" + maxMb + "MB");
        }
    }

    String sanitizeFileName(String fileName, String ext) {
        String name = StringUtil.firstNotBlank(fileName, "文件." + ext).trim();
        name = name.replace("\\", "_").replace("/", "_").replace(":", "_");
        name = name.replaceAll("[\\r\\n\\t]", "_");
        name = name.replaceAll("\\.\\.+", ".");
        while (name.startsWith(".")) name = name.substring(1);
        if (name.length() == 0) name = "文件." + ext;
        String normalizedExt = normalizeExt(StringUtil.firstNotBlank(ext, extensionOf(name), "txt"));
        if (!name.toLowerCase(Locale.ROOT).endsWith("." + normalizedExt)) {
            name = stripExtension(name) + "." + normalizedExt;
        }
        return StringUtil.limit(name, 120);
    }

    public String extensionOf(String fileName) {
        String name = StringUtil.trimToEmpty(fileName);
        int index = name.lastIndexOf('.');
        if (index < 0 || index == name.length() - 1) return "";
        return normalizeExt(name.substring(index + 1));
    }

    private String stripExtension(String fileName) {
        String name = StringUtil.trimToEmpty(fileName);
        int index = name.lastIndexOf('.');
        if (index <= 0) return name;
        return name.substring(0, index);
    }

    private String changeExtension(String fileName, String ext) {
        String normalizedExt = normalizeExt(ext);
        String base = stripExtension(StringUtil.firstNotBlank(fileName, "文件." + normalizedExt));
        if (StringUtil.isBlank(base)) {
            base = "文件";
        }
        return base + "." + normalizedExt;
    }

    String normalizeExt(String ext) {
        return StringUtil.trimToEmpty(ext).toLowerCase(Locale.ROOT).replace(".", "");
    }

    private String csvCell(String value) {
        String cell = value == null ? "" : value;
        if (cell.contains(",") || cell.contains("\"") || cell.contains("\n") || cell.contains("\r")) {
            return "\"" + cell.replace("\"", "\"\"") + "\"";
        }
        return cell;
    }

    private String mimeType(String ext) {
        Map<String, String> map = new LinkedHashMap<String, String>();
        map.put("txt", "text/plain");
        map.put("md", "text/markdown");
        map.put("log", "text/plain");
        map.put("json", "application/json");
        map.put("csv", "text/csv");
        map.put("html", "text/html");
        map.put("xml", "application/xml");
        map.put("pdf", "application/pdf");
        map.put("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        map.put("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        map.put("png", "image/png");
        map.put("jpg", "image/jpeg");
        map.put("jpeg", "image/jpeg");
        map.put("webp", "image/webp");
        map.put("gif", "image/gif");
        return map.getOrDefault(ext, "application/octet-stream");
    }

    private String sha256(byte[] bytes) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(bytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : hash) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
