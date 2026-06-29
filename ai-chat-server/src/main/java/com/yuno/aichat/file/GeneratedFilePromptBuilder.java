package com.yuno.aichat.file;

import com.yuno.aichat.common.StringUtil;
import org.springframework.stereotype.Component;

@Component
public class GeneratedFilePromptBuilder {

    public String build(String fileName, String requirement, String ext) {
        String safeExt = StringUtil.trimToEmpty(ext).toLowerCase();
        StringBuilder sb = new StringBuilder();
        sb.append("你现在要根据用户要求生成一个完整文档，将写入文件：").append(fileName).append("\n\n");
        sb.append("用户要求：\n").append(requirement).append("\n\n");
        sb.append("输出要求：\n");

        switch (safeExt) {
            case "html":
                sb.append("- 只输出 body 内部可展示的 HTML 内容片段，不要输出完整 HTML 文档。\n");
                sb.append("- 不要输出 ```html 代码块围栏。\n");
                sb.append("- 内容结构清晰，中文自然。\n");
                break;
            case "json":
                sb.append("- 尽量输出合法 JSON 对象或数组，不要代码块。\n");
                sb.append("- 如果不是 JSON 数据，也要输出结构良好的 JSON。\n");
                break;
            case "csv":
            case "xlsx":
                sb.append("- 尽量输出 Markdown 表格格式，包含表头和数据行。\n");
                sb.append("- 内容适合转为表格使用，数据清晰。\n");
                break;
            case "log":
                sb.append("- 输出适合日志格式的文本，每行可包含时间/级别/内容。\n");
                sb.append("- 或根据用户要求格式生成文本内容。\n");
                break;
            case "xml":
                sb.append("- 尽量输出合法 XML 结构。\n");
                sb.append("- 不要输出 ```xml 代码块。\n");
                break;
            case "pdf":
            case "docx":
                sb.append("- 输出完整正文，结构清晰，有标题、小节和正文。\n");
                sb.append("- 不要输出 Markdown 代码块围栏。\n");
                sb.append("- 中文内容自然流畅。\n");
                break;
            default:
                sb.append("- 输出完整正文，结构清晰，有标题、小节和正文。\n");
                sb.append("- 不要输出解释，不要输出 Markdown 代码块围栏。\n");
                sb.append("- 内容结构清晰，中文自然。\n");
                break;
        }

        sb.append("\n不要输出\"好的，我来生成...\"之类的开场白，直接输出正文内容。");
        return sb.toString();
    }
}
