package com.securemail.email.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.mail.*;
import jakarta.mail.internet.MimeMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

@Component
@Slf4j
public class ImapClient {

    @Value("${email.imap.host:localhost}")
    private String imapHost;

    @Value("${email.imap.port:3143}")
    private int imapPort;

    @Value("${spring.mail.username:testuser@securemail.local}")
    private String username;

    @Value("${spring.mail.password:testpass}")
    private String password;

    public List<FetchedEmail> fetchUnseen(String folderName) {
        List<FetchedEmail> result = new ArrayList<>();
        Properties props = new Properties();
        props.setProperty("mail.imap.host", imapHost);
        props.setProperty("mail.imap.port", String.valueOf(imapPort));

        try {
            Session session = Session.getInstance(props);
            Store store = session.getStore("imap");
            store.connect(imapHost, imapPort, username, password);

            Folder folder = store.getFolder(folderName);
            folder.open(Folder.READ_ONLY);

            Message[] messages = folder.getMessages();
            for (Message msg : messages) {
                MimeMessage mime = (MimeMessage) msg;
                FetchedEmail email = new FetchedEmail();
                email.messageId = mime.getMessageID();
                email.subject = mime.getSubject();
                Address[] from = mime.getFrom();
                email.fromAddress = (from != null && from.length > 0) ? from[0].toString() : "unknown";
                email.hasAttachment = false;
                result.add(email);
            }

            folder.close(false);
            store.close();
            log.info("IMAP fetched {} messages from {}", result.size(), folderName);
        } catch (Exception e) {
            log.error("IMAP fetch failed: {}", e.getMessage(), e);
        }
        return result;
    }

    public static class FetchedEmail {
        public String messageId;
        public String subject;
        public String fromAddress;
        public boolean hasAttachment;
    }
}
