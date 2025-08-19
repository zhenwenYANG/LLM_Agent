package com.llm.nlp.service.vector;

import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.text.TextContentRenderer;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class MarkdownChunker {

    private final Parser parser = Parser.builder().build();
    private final TextContentRenderer textRenderer = TextContentRenderer.builder().build();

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

        // 1) 归一化换行，严格按 "\n\n#"（或文首的 "#"）进行分段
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
            mplain = mplain.replaceAll("!\\[[^\\]]*\\]\\([^\\)]*\\)", " ");
            mplain = mplain.replaceAll("https?://\\S+\\.(?:png|jpg|jpeg|gif|svg)", " ");
            mplain = mplain.replaceAll("images/\\S+\\.(?:png|jpg|jpeg|gif|svg)", " ");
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

            plain = plain.replaceAll("!\\[[^\\]]*\\]\\([^\\)]*\\)", " ");
            plain = plain.replaceAll("https?://\\S+\\.(?:png|jpg|jpeg|gif|svg)", " ");
            plain = plain.replaceAll("images/\\S+\\.(?:png|jpg|jpeg|gif|svg)", " ");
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

                String[] sents = p.split("(?<=[。！？；;!?.])");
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
}