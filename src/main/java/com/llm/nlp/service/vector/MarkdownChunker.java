package com.llm.nlp.service.vector;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.text.TextContentRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
public class MarkdownChunker {

    private final Parser parser = Parser.builder().build();
    private final TextContentRenderer textRenderer = TextContentRenderer.builder().build();
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    @Value("${deepseek.api-key}")
    private String deepseekApiKey;
    
    @Value("${deepseek.api-url}")
    private String deepseekApiUrl;
    
    @Value("${deepseek.max-tokens:16384}")
    private int deepseekMaxTokens;
    
    @Value("${deepseek.timeout-ms:300000}")
    private int deepseekTimeoutMs;
    
    @Value("${deepseek.single-call-limit:20000}")
    private int singleCallLimit;

    public static class Chunk {
        public final int index;
        public final String md;
        public final String text;

        public Chunk(int index, String md, String text) {
            this.index = index;
            this.md = md;
            this.text = text;
        }
    }

    public List<Chunk> chunk(String markdown, int chunkSize, int overlap) {
        if (markdown == null) {
            markdown = "";
        }

        // 0) 先调用大模型进行智能分段，确保语义完整性
        System.out.println("=== 开始智能分段 ===");
        System.out.println("文档长度: " + markdown.length() + " 字符");
        System.out.println("DeepSeek 配置: max_tokens=" + deepseekMaxTokens + ", timeout=" + (deepseekTimeoutMs/1000) + "秒");
        List<String> intelligentSections = callDeepSeekForSegmentation(markdown, chunkSize);
        if (intelligentSections != null && !intelligentSections.isEmpty()) {
            // 使用大模型分段结果
            System.out.println("使用 DeepSeek 智能分段结果");
            return processIntelligentSections(intelligentSections, chunkSize, overlap);
        }

        // 1) 归一化换行，严格按 "\n\n#"（或文首的 "#"）进行分段（兜底逻辑）
        System.out.println("使用传统兜底分段逻辑");
        String mdNormalized = markdown.replace("\r", "\n");
        // 在文首或出现 "\n\n#" 时开始新的分段（不强制要求 # 后有空格）
        String[] mdSections = mdNormalized.split("(?=(?:^|\\n\\n)#)");

        // 2) 逐段落（基于 header 分段）再做句子级别切分，保证不超过 chunkSize，并支持最多 100 overlap
        int limit = chunkSize > 0 ? chunkSize : 400;
        int overlapChars = Math.max(0, Math.min(100, overlap));
        int minSectionChars = Math.max(60, (int) Math.floor(limit * 0.2));

        // 先将过小的 header 段与后续段落合并（不丢弃），避免产生独立的极小段
        List<String> mergedMdSections = new ArrayList<>();
        String pendingMd = null;
        int pendingLen = 0;
        for (String sec : mdSections) {
            if (sec == null) sec = "";
            // 估算该段的可读字符数
            Node mdoc = parser.parse(sec);
            String mplain = textRenderer.render(mdoc)
                    .replace("\r", "\n")
                    .replaceAll("\n{3,}", "\n\n");
            // 保留图片地址：将 ![alt](url "title") 替换为 url
            mplain = mplain.replaceAll("!\\[[^\\]]*\\]\\(([^)\\s]+)[^)]*\\)", "$1");
            mplain = mplain.replaceAll("[\\u0000-\\u0009\\u000B-\\u001F]", " ");
            mplain = mplain.replaceAll("\u00A0", " ");
            mplain = mplain.replaceAll("\t", " ");
            mplain = mplain.replace("\u000B", " ");
            int secLen = mplain.replaceAll("[ ]{2,}", " ").replaceAll("\\s+", " ").trim().length();

            if (secLen >= minSectionChars && pendingLen == 0) {
                mergedMdSections.add(sec);
                continue;
            }
            if (pendingMd == null) {
                pendingMd = sec;
                pendingLen = secLen;
            } else {
                pendingMd = pendingMd + sec;
                pendingLen += secLen;
            }
            if (pendingLen >= minSectionChars) {
                mergedMdSections.add(pendingMd);
                pendingMd = null;
                pendingLen = 0;
            }
        }
        if (pendingMd != null && !pendingMd.isEmpty()) {
            mergedMdSections.add(pendingMd);
        }

        // 每个章节独立收集窗口，避免跨章节合并/重叠（已在上一步进行合并的小段被并入相邻段）
        List<List<String>> sectionWindowsList = new ArrayList<>();

        for (String mdSection : mergedMdSections) {
            if (mdSection == null) mdSection = "";

            // Markdown -> 文本，并做轻量清洗（保留换行作为段落边界）
            Node doc = parser.parse(mdSection);
            String plain = textRenderer.render(doc)
                    .replace("\r", "\n")
                    .replaceAll("\n{3,}", "\n\n");

            // 保留图片地址：将 ![alt](url "title") 替换为 url
            plain = plain.replaceAll("!\\[[^\\]]*\\]\\(([^)\\s]+)[^)]*\\)", "$1");
            plain = plain.replaceAll("[\\u0000-\\u0009\\u000B-\\u001F]", " ");
            plain = plain.replaceAll("\u00A0", " ");
            plain = plain.replaceAll("\t", " ");
            plain = plain.replace("\u000B", " ");
            // HTML 表格等清理：保留单元格文本，行 -> 换行，单元格 -> 空格，删除其余标签
            plain = plain.replaceAll("(?is)</tr\\s*>", "\n");
            plain = plain.replaceAll("(?is)</t[hd]\\s*>", " ");
            plain = plain.replaceAll("(?is)<t[hd][^>]*>", "");
            plain = plain.replaceAll("(?is)<tr[^>]*>", "");
            plain = plain.replaceAll("(?is)</?table[^>]*>", "\n");
            plain = plain.replaceAll("(?is)</?(?:thead|tbody|tfoot)[^>]*>", "\n");
            plain = plain.replaceAll("(?is)<br\\s*/?>", "\n");
            plain = plain.replaceAll("(?is)<p[^>]*>", "");
            plain = plain.replaceAll("(?is)</p>", "\n");
            // 清除剩余任何 HTML 标签
            plain = plain.replaceAll("(?is)<[^>]+>", " ");
            plain = plain.replaceAll("[ ]{2,}", " ").trim();

            String[] paragraphs = plain.split("\n\\s*\n+");
            List<String> sectionWindows = new ArrayList<>();
            StringBuilder buf = new StringBuilder(limit + 64);
            for (String p : paragraphs) {
                if (p == null) continue;
                p = p.trim();
                if (p.isEmpty()) continue;

                // 仅当句点后跟随空白或行尾时才按英文句点分句，避免 URL 内部分割
                String[] sents = p.split("(?<=[。！？；;!?]|\\.(?=\\s|$))");
                for (String s : sents) {
                    String sv = s == null ? "" : s.trim();
                    if (sv.isEmpty()) continue;

                    if (sv.length() > limit) {
                        flushBuf(sectionWindows, buf, overlapChars);
                        flushWithCut(sectionWindows, sv, limit, overlapChars);
                        continue;
                    }

                    int extraSpace = buf.length() > 0 ? 1 : 0;
                    if (buf.length() + extraSpace + sv.length() > limit) {
                        flushBuf(sectionWindows, buf, overlapChars);
                    }
                    if (buf.length() > 0) buf.append(' ');
                    buf.append(sv);
                }
            }

            // 分段边界不跨越 overlap，强制结清当前缓冲
            flushBuf(sectionWindows, buf, 0);
            sectionWindowsList.add(sectionWindows);
        }

        // 3) 小块合并：在每个章节内，尽量避免产生“几个字”的微小块
        //    规则：若相邻窗口有任一长度 < minChunk，则在不超过 limit 的前提下尝试与前一窗口合并
        List<String> windows = new ArrayList<>();
        int minChunk = Math.max(60, (int) Math.floor(limit * 0.4));
        for (List<String> sectionWindows : sectionWindowsList) {
            if (sectionWindows.isEmpty()) continue;
            List<String> merged = new ArrayList<>();
            String carry = null;
            for (String w : sectionWindows) {
                if (w == null) w = "";
                w = w.trim();
                if (w.isEmpty()) continue;
                if (carry == null) {
                    carry = w;
                    continue;
                }
                boolean eitherSmall = carry.length() < minChunk || w.length() < minChunk;
                if (eitherSmall && carry.length() + 1 + w.length() <= limit) {
                    carry = carry + " " + w;
                } else if (carry.length() + 1 + w.length() <= limit) {
                    carry = carry + " " + w;
                } else {
                    merged.add(carry);
                    carry = w;
                }
            }
            if (carry != null && !carry.isEmpty()) {
                merged.add(carry);
            }
            windows.addAll(merged);
        }

        // 4) attach indexes
        List<Chunk> chunks = new ArrayList<>();
        for (int idx = 0; idx < windows.size(); idx++) {
            chunks.add(new Chunk(idx, null, windows.get(idx)));
        }
        return chunks;
    }

    private static void flushBuf(List<String> windows, StringBuilder buf, int overlapChars) {
        if (buf.length() == 0) return;
        String out = buf.toString();
        windows.add(out);
        if (overlapChars > 0) {
            String tail = out.substring(Math.max(0, out.length() - overlapChars));
            buf.setLength(0);
            buf.append(tail);
        } else {
            buf.setLength(0);
        }
    }

    private static void flushWithCut(List<String> windows, String text, int limit, int overlapChars) {
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(text.length(), start + limit);
            windows.add(text.substring(start, end));
            if (end == text.length()) break;
            start = Math.max(0, end - overlapChars);
        }
    }

    /**
     * 调用 DeepSeek 大模型进行智能分段
     * 让大模型动态判断文档结构和语义，决定是否需要分段
     * 支持多轮处理超大文档
     */
    private List<String> callDeepSeekForSegmentation(String markdown, int chunkSize) {
        try {
            // 提高默认目标大小到4000，确保单一主题文档不会因长度被拆分
            int targetSize = chunkSize > 0 ? Math.max(chunkSize, 4000) : 4000;
            
            // 只有极短文本（<500字符）直接返回，其他都交给大模型判断
            if (markdown.length() < 500) {
                List<String> result = new ArrayList<>();
                result.add(markdown);
                return result;
            }
            
            // 多轮处理：如果文档超过单次调用限制，先进行粗分
            if (markdown.length() > singleCallLimit) {
                System.out.println("文档过长 (" + markdown.length() + " > " + singleCallLimit + 
                                   ")，启动多轮处理");
                return multiRoundSegmentation(markdown, targetSize);
            }
            
            // 单次调用处理（文档长度在限制内）
            return singleCallSegmentation(markdown, targetSize);
        } catch (Exception e) {
            System.err.println("调用 DeepSeek API 失败: " + e.getMessage());
            return null;
        }
    }

    /**
     * 处理大模型返回的智能分段结果
     * 信任大模型的分段判断，只在极端情况下进行二次切分
     */
    private List<Chunk> processIntelligentSections(List<String> sections, int chunkSize, int overlap) {
        List<Chunk> chunks = new ArrayList<>();
        int limit = chunkSize > 0 ? Math.max(chunkSize, 4000) : 4000;
        
        for (String section : sections) {
            if (section == null || section.trim().isEmpty()) {
                continue;
            }
            
            String trimmed = section.trim();
            
            // 只有极端超长的分段才进行二次切分（超过目标长度的5倍，即20000字符）
            // 绝大部分情况下完全信任大模型的语义判断
            if (trimmed.length() > limit * 5) {
                System.out.println("分段过长 (" + trimmed.length() + " 字符，超过" + (limit * 5) + "），进行二次切分");
                List<String> subChunks = splitLargeSection(trimmed, limit, overlap);
                for (String subChunk : subChunks) {
                    chunks.add(new Chunk(chunks.size(), null, subChunk));
                }
            } else {
                // 信任大模型判断，保持语义完整性
                System.out.println("保持分段完整 (" + trimmed.length() + " 字符)");
                chunks.add(new Chunk(chunks.size(), null, trimmed));
            }
        }
        
        return chunks;
    }

    /**
     * 对过长的分段进行二次切分
     */
    private List<String> splitLargeSection(String text, int limit, int overlap) {
        List<String> result = new ArrayList<>();
        int overlapChars = Math.max(0, Math.min(100, overlap));
        
        // 按段落分割
        String[] paragraphs = text.split("\n\\s*\n+");
        StringBuilder buf = new StringBuilder(limit + 64);
        
        for (String p : paragraphs) {
            if (p == null) continue;
            p = p.trim();
            if (p.isEmpty()) continue;
            
            if (p.length() > limit) {
                // 段落本身就很长，先flush当前buffer，然后强制切分
                if (buf.length() > 0) {
                    result.add(buf.toString());
                    buf.setLength(0);
                }
                flushWithCut(result, p, limit, overlapChars);
                continue;
            }
            
            int extraSpace = buf.length() > 0 ? 1 : 0;
            if (buf.length() + extraSpace + p.length() > limit) {
                result.add(buf.toString());
                buf.setLength(0);
                if (overlapChars > 0 && !result.isEmpty()) {
                    String lastChunk = result.get(result.size() - 1);
                    String tail = lastChunk.substring(Math.max(0, lastChunk.length() - overlapChars));
                    buf.append(tail).append(" ");
                }
            }
            if (buf.length() > 0) buf.append(" ");
            buf.append(p);
        }
        
        if (buf.length() > 0) {
            result.add(buf.toString());
        }
        
        return result;
    }

    /**
     * 多轮分段处理：先粗分成大块，再对每块精细分段
     */
    private List<String> multiRoundSegmentation(String markdown, int targetSize) {
        try {
            System.out.println("=== 第一轮：粗分大章节 ===");
            
            // 第一轮：让大模型按大章节粗分
            List<String> coarseChunks = coarseSegmentation(markdown);
            if (coarseChunks == null || coarseChunks.isEmpty()) {
                System.err.println("粗分失败，使用兜底逻辑");
                return null;
            }
            
            System.out.println("粗分完成：共 " + coarseChunks.size() + " 个大章节");
            
            // 第二轮：对每个大章节进行精细分段
            List<String> finalResult = new ArrayList<>();
            for (int i = 0; i < coarseChunks.size(); i++) {
                String chunk = coarseChunks.get(i);
                System.out.println("=== 第二轮 (" + (i+1) + "/" + coarseChunks.size() + 
                                   ")：精细分段，长度 " + chunk.length() + " 字符 ===");
                
                // 如果单个章节仍然很大，继续递归调用
                if (chunk.length() > singleCallLimit) {
                    System.out.println("章节仍然过大，继续递归处理");
                    List<String> subResult = multiRoundSegmentation(chunk, targetSize);
                    if (subResult != null && !subResult.isEmpty()) {
                        finalResult.addAll(subResult);
                    } else {
                        finalResult.add(chunk);
                    }
                } else {
                    // 单个章节不太大，直接精细分段
                    List<String> fineResult = singleCallSegmentation(chunk, targetSize);
                    if (fineResult != null && !fineResult.isEmpty()) {
                        finalResult.addAll(fineResult);
                    } else {
                        finalResult.add(chunk);
                    }
                }
            }
            
            System.out.println("多轮处理完成：共 " + finalResult.size() + " 个最终分段");
            return finalResult;
            
        } catch (Exception e) {
            System.err.println("多轮分段失败: " + e.getMessage());
            return null;
        }
    }

    /**
     * 粗分：将超大文档按大章节分割
     */
    private List<String> coarseSegmentation(String markdown) {
        try {
            String prompt = "你是一个文档分析专家。请将这个超大文档按照主要章节进行粗略划分。\n\n" +
                    "【任务】：识别文档的主要章节边界，将文档分成几个大块。\n\n" +
                    "【原则】：\n" +
                    "1. 按照明显的章节标题（如 # 标题、一级标题、章节号等）进行划分\n" +
                    "2. 每个大块应该是一个完整的章节或主题\n" +
                    "3. 不要拆分章节内部的内容\n" +
                    "4. 如果没有明显章节，按照主题变化进行划分\n\n" +
                    "【输出格式】：\n" +
                    "- 用 '===SEGMENT===' 分隔每个大章节\n" +
                    "- 直接返回原文内容，保持格式\n" +
                    "- 不要添加任何解释\n\n" +
                    "文档内容：\n" + markdown;

            return callDeepSeekAPI(prompt);
            
        } catch (Exception e) {
            System.err.println("粗分调用失败: " + e.getMessage());
            return null;
        }
    }

    /**
     * 单次调用精细分段（文档长度在限制内）
     */
    private List<String> singleCallSegmentation(String markdown, int targetSize) {
        try {
            System.out.println("单次调用分段，文档长度: " + markdown.length() + " 字符");
            String prompt = "你是一个文档分段专家。请深度分析文档的整体主题，判断是否需要分段。\n\n" +
                    "【核心判断标准】：\n" +
                    "问自己：这个文档在讲述一个主题，还是多个不同的主题？\n\n" +
                    "【单一主题的判断依据】（以下情况应作为一个整体，不分段）：\n" +
                    "1. 文档标题/开头表明是一个完整的事物：\n" +
                    "   - 《某某管理办法》→ 这是一个完整的法规，所有条款都属于这个法规\n" +
                    "   - 「某某岗位职责」→ 这是一个岗位的所有职责\n" +
                    "   - 「某某工作内容」→ 这是一项工作的所有内容\n" +
                    "   - 「某个方法的说明」→ 这是一个方法的完整描述\n\n" +
                    "2. 所有内容都围绕同一个主体展开：\n" +
                    "   - 即使有很多条款（第一条、第二条...），但都是在阐述同一个法规/制度\n" +
                    "   - 即使有很多列表项（4.1、4.2...），但都是同一个岗位/主题的内容\n\n" +
                    "【多主题的判断依据】（以下情况才需要分段）：\n" +
                    "1. 文档明确包含多个独立的章节/模块，每个章节讲不同的事情：\n" +
                    "   - 「第一章：A系统介绍」「第二章：B系统介绍」→ 两个不同系统\n" +
                    "   - 「部分1：项目管理」「部分2：技术规范」→ 两个不同主题\n" +
                    "   - 手册中的多个独立章节，每章讲不同主题\n\n" +
                    "【分段原则】：\n" +
                    "- 目标长度：每段约" + targetSize + "字符\n" +
                    "- 但是：如果是单一主题，即使超过" + targetSize + "字符，也必须保持完整，不要拆分！\n" +
                    "- 语义完整性永远优先于长度限制\n\n" +
                    "【输出格式】：\n" +
                    "- 单一主题：直接返回完整原文（不要添加 ===SEGMENT=== ）\n" +
                    "- 多主题：用 '===SEGMENT===' 分隔不同主题\n" +
                    "- 不要添加任何解释\n\n" +
                    "文档内容：\n" + markdown;

            List<String> result = callDeepSeekAPI(prompt);
            if (result != null && !result.isEmpty()) {
                System.out.println("DeepSeek 分段成功：共 " + result.size() + " 个分段");
            }
            return result;
            
        } catch (Exception e) {
            System.err.println("精细分段调用失败: " + e.getMessage());
            return null;
        }
    }

    /**
     * 调用 DeepSeek API 的通用方法
     */
    private List<String> callDeepSeekAPI(String prompt) throws Exception {
        URL url = new URL(deepseekApiUrl);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Authorization", "Bearer " + deepseekApiKey);
        conn.setDoOutput(true);
        conn.setConnectTimeout(30000);
        conn.setReadTimeout(deepseekTimeoutMs);

        String requestBody = String.format(
                "{\"model\":\"deepseek-chat\",\"messages\":[{\"role\":\"user\",\"content\":%s}],\"temperature\":0.1,\"max_tokens\":%d}",
                objectMapper.writeValueAsString(prompt),
                deepseekMaxTokens
        );

        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = requestBody.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        int responseCode = conn.getResponseCode();
        if (responseCode != 200) {
            System.err.println("DeepSeek API 调用失败: " + responseCode);
            return null;
        }

        JsonNode responseJson = objectMapper.readTree(conn.getInputStream());
        String content = responseJson.path("choices").get(0).path("message").path("content").asText();
        
        if (content == null || content.trim().isEmpty()) {
            return null;
        }

        // 按分隔符切分
        String[] segments = content.split("===SEGMENT===");
        List<String> result = new ArrayList<>();
        for (String segment : segments) {
            String trimmed = segment.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }

        return result.isEmpty() ? null : result;
    }
}