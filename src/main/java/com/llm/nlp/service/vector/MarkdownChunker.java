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
        // 1) Markdown -> Plain text，尽量保留标题与段落换行，后续切句更稳
        Node doc = parser.parse(markdown);
        String plain = textRenderer.render(doc)
                .replace("\r", "\n")
                .replaceAll("\n{3,}", "\n\n");

        // 2) 轻量清洗（不使用 Jsoup，避免丢失换行和额外内存）
        plain = plain.replaceAll("!\\[[^\\]]*\\]\\([^\\)]*\\)", " ");
        plain = plain.replaceAll("https?://\\S+\\.(?:png|jpg|jpeg|gif|svg)", " ");
        plain = plain.replaceAll("images/\\S+\\.(?:png|jpg|jpeg|gif|svg)", " ");
        plain = plain.replaceAll("[\\u0000-\\u0009\\u000B-\\u001F]", " ");
        plain = plain.replaceAll("\u00A0", " ");
        plain = plain.replaceAll("\t", " ");
        plain = plain.replace("\u000B", " ");
        // 保留换行用于段落边界
        plain = plain.replaceAll("[ ]{2,}", " ").trim();

        // 3) 流式分段：按段->句遍历，边累积边输出窗口
        int limit = chunkSize > 0 ? Math.min(chunkSize, 600) : 400;
        int overlapChars = Math.max(0, overlap);
        List<String> windows = new ArrayList<>();
        StringBuilder buf = new StringBuilder(limit + 64);
        String[] paragraphs = plain.split("\n\s*\n+");
        for (String p : paragraphs) {
            if (p == null) continue;
            p = p.trim();
            if (p.isEmpty()) continue;
            if (p.startsWith("#")) {
                flushWithCut(windows, p, limit, overlapChars);
                continue;
            }
            String[] sents = p.split("(?<=[。！？；;!?.])");
            for (String s : sents) {
                String sv = s == null ? "" : s.trim();
                if (sv.isEmpty()) continue;
                if (sv.length() > limit) {
                    flushBuf(windows, buf, overlapChars);
                    flushWithCut(windows, sv, limit, overlapChars);
                    continue;
                }
                if (buf.length() + (buf.length() > 0 ? 1 : 0) + sv.length() > limit) {
                    flushBuf(windows, buf, overlapChars);
                }
                if (buf.length() > 0) buf.append(' ');
                buf.append(sv);
            }
        }
        flushBuf(windows, buf, 0);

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