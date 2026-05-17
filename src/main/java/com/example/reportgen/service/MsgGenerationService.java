package com.example.reportgen.service;

import ch.astorm.jotlmsg.OutlookMessage;
import ch.astorm.jotlmsg.OutlookMessageRecipient.Type;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;

@Service
public class MsgGenerationService {

    public byte[] generateMsg(String subject, String fromEmail, String fromName,
                              List<String> to, List<String> cc,
                              String htmlBody, byte[] pdfAttachment) {
        try (ByteArrayOutputStream os = new ByteArrayOutputStream()) {
            OutlookMessage msg = new OutlookMessage();
            msg.setSubject(subject);
            msg.setFrom(fromEmail);

            if (to != null) {
                for (String addr : to) {
                    if (addr != null && !addr.isBlank()) {
                        msg.addRecipient(Type.TO, addr);
                    }
                }
            }
            if (cc != null) {
                for (String addr : cc) {
                    if (addr != null && !addr.isBlank()) {
                        msg.addRecipient(Type.CC, addr);
                    }
                }
            }

            msg.setHtmlBody(htmlBody);

            if (pdfAttachment != null && pdfAttachment.length > 0) {
                msg.addAttachment("report.pdf", "application/pdf",
                        new ByteArrayInputStream(pdfAttachment));
            }

            msg.writeTo(os);
            return os.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("MSG generation failed", e);
        }
    }
}
