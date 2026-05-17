package com.example.reportgen.service;

import jakarta.activation.DataHandler;
import jakarta.activation.DataSource;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Properties;

@Service
public class EmlGenerationService {

    public byte[] generateEml(String subject, String fromEmail, String fromName,
                              List<String> to, List<String> cc,
                              String htmlBody, byte[] pdfAttachment) {
        try {
            Properties props = new Properties();
            Session session = Session.getInstance(props, null);
            MimeMessage message = new MimeMessage(session);

            message.setFrom(new InternetAddress(fromEmail, fromName));
            message.setSubject(subject);

            if (to != null) {
                for (String addr : to) {
                    if (addr != null && !addr.isBlank()) {
                        message.addRecipient(Message.RecipientType.TO, new InternetAddress(addr));
                    }
                }
            }
            if (cc != null) {
                for (String addr : cc) {
                    if (addr != null && !addr.isBlank()) {
                        message.addRecipient(Message.RecipientType.CC, new InternetAddress(addr));
                    }
                }
            }

            MimeMultipart multipart = new MimeMultipart("mixed");

            MimeBodyPart htmlPart = new MimeBodyPart();
            htmlPart.setContent(htmlBody, "text/html; charset=utf-8");
            multipart.addBodyPart(htmlPart);

            if (pdfAttachment != null && pdfAttachment.length > 0) {
                MimeBodyPart att = new MimeBodyPart();
                DataSource ds = new ByteArrayDataSource(pdfAttachment, "application/pdf");
                att.setDataHandler(new DataHandler(ds));
                att.setFileName("report.pdf");
                multipart.addBodyPart(att);
            }

            message.setContent(multipart);
            message.saveChanges();

            ByteArrayOutputStream os = new ByteArrayOutputStream();
            message.writeTo(os);
            return os.toByteArray();
        } catch (MessagingException | IOException e) {
            throw new RuntimeException("EML generation failed", e);
        }
    }
}