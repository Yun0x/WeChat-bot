package com.yuno.aichat.persona;

import com.yuno.aichat.common.StringUtil;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class PersonaPreviewService {
    public Map<String, Object> preview(String content) {
        Map<String, Object> result = new HashMap<String, Object>();
        result.put("contentLength", StringUtil.length(content));
        result.put("safePreview", StringUtil.limit(StringUtil.trimToEmpty(content), 120));
        result.put("tips", StringUtil.length(content) > 3000 ? "人设偏长，建议压缩到 3000 字以内。" : "长度正常。");
        return result;
    }
}
