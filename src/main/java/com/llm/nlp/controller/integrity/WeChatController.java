package com.llm.nlp.controller.integrity;

import com.llm.nlp.service.integrity.AgentChatService;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.xml.parsers.DocumentBuilderFactory;
import java.security.MessageDigest;
import java.util.Arrays;

/**
 * 微信服务器回调入口（明文模式）。
 * 在公众号后台将 URL 配置为 https://your-domain/wechat/{agentId}
 */
@RestController
@RequestMapping({"/wechat/{agentId}", "/llmapi/wechat/{agentId}"})
public class WeChatController {

    @Value("${wechat.token:jszfl123}")
    private String token;

    @Resource
    private AgentChatService agentChatService;

    /**
     * 微信 URL 验证
     */
    @GetMapping
    public ResponseEntity<String> verify(
            @PathVariable String agentId,
            @RequestParam("signature") String signature,
            @RequestParam("timestamp") String timestamp,
            @RequestParam("nonce") String nonce,
            @RequestParam("echostr") String echostr) {
        if (checkSignature(signature, timestamp, nonce)) {
            return ResponseEntity.ok(echostr);
        }
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("verification failed");
    }

    /**
     * 接收并处理用户消息（仅处理文本）。
     */
    @PostMapping(consumes = {MediaType.APPLICATION_XML_VALUE, "text/xml", MediaType.ALL_VALUE}, produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> receiveMessage(@PathVariable String agentId, @RequestBody String xmlBody) {
        String toUser;
        String fromUser;
        String msgType;
        String content = null;
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setExpandEntityReferences(false);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            var builder = factory.newDocumentBuilder();
            var doc = builder.parse(new org.xml.sax.InputSource(new java.io.StringReader(xmlBody)));
            toUser = text(doc, "ToUserName");
            fromUser = text(doc, "FromUserName");
            msgType = text(doc, "MsgType");
            if ("text".equalsIgnoreCase(msgType)) {
                content = text(doc, "Content");
            }
        } catch (Exception e) {
            return ResponseEntity.ok(""); // 解析失败返回空串，微信不重试
        }

        // 1. 仅对文本消息调用智能体；
        // 2. 对菜单点击等 Event 消息，直接返回空串，避免阻塞导致菜单不展示。
        if (!"text".equalsIgnoreCase(msgType)) {
            return ResponseEntity.ok("");
        }

        String replyText;
        try {
            replyText = agentChatService.chat(agentId, content);
        } catch (Exception e) {
            replyText = "系统繁忙，请稍后再试";
        }

        long now = System.currentTimeMillis() / 1000;
        String respXml = "<xml>" +
                "<ToUserName><![CDATA[" + fromUser + "]]></ToUserName>" +
                "<FromUserName><![CDATA[" + toUser + "]]></FromUserName>" +
                "<CreateTime>" + now + "</CreateTime>" +
                "<MsgType><![CDATA[text]]></MsgType>" +
                "<Content><![CDATA[" + replyText + "]]></Content>" +
                "</xml>";
        return ResponseEntity.ok(respXml);
    }

    // ---------------- private helpers ----------------
    private boolean checkSignature(String signature, String timestamp, String nonce) {
        try {
            String[] arr = {token, timestamp, nonce};
            Arrays.sort(arr);
            String str = String.join("", arr);
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(str.getBytes());
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                String h = Integer.toHexString(b & 0xff);
                if (h.length() < 2) hex.append('0');
                hex.append(h);
            }
            return hex.toString().equalsIgnoreCase(signature);
        } catch (Exception e) {
            return false;
        }
    }

    private String text(org.w3c.dom.Document doc, String tag) {
        var list = doc.getElementsByTagName(tag);
        if (list == null || list.getLength() == 0) return "";
        return list.item(0).getTextContent();
    }
}
