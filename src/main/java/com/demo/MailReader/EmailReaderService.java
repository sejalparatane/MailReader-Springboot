package com.demo.MailReader;

import jakarta.mail.*;
import jakarta.mail.internet.MimeBodyPart;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.Properties;

@Service
public class EmailReaderService {

    @Value("${mail.imap.host}")
    private String host;

    @Value("${mail.imap.user}")
    private String user;

    @Value("${mail.imap.password}")
    private String password;

    // Path to save attachments.
    // If this folder does not exist, the code will create it automatically.
    private final String SAVE_DIRECTORY = "E:/DownloadedAttachments/";

    private final EmailRepository repository;

    public EmailReaderService(EmailRepository repository) {
        this.repository = repository;
    }

    public String readEmails() {
        try {
            // Create folder if it doesn't exist
            File saveDir = new File(SAVE_DIRECTORY);
            if (!saveDir.exists()) {
                saveDir.mkdirs();
            }

            Properties props = new Properties();
            props.put("mail.store.protocol", "imaps");

            Session session = Session.getInstance(props);
            Store store = session.getStore("imaps");

            // Connect using App Password
            store.connect(host, user, password);

            Folder inbox = store.getFolder("INBOX");
            inbox.open(Folder.READ_ONLY);

            // Count total emails in INBOX
            int totalMessages = inbox.getMessageCount();

            // Fetch only the last 1 email (Faster for testing)
            int start = totalMessages; 
            int end = totalMessages;

            // Check if Inbox is empty to avoid errors
            if (totalMessages == 0) {
                inbox.close(false);
                store.close();
                return "Inbox is empty!";
            }

            Message[] messages = inbox.getMessages(start, end);
            
            for (Message msg : messages) {
                EmailEntity email = new EmailEntity();

                email.setSubject(msg.getSubject());
                
                // Sender and Receiver with null check
                if(msg.getFrom() != null && msg.getFrom().length > 0) {
                    email.setSender(msg.getFrom()[0].toString());
                }
                if(msg.getAllRecipients() != null && msg.getAllRecipients().length > 0) {
                    email.setReceiver(msg.getAllRecipients()[0].toString());
                }
                
                email.setSendDate(msg.getSentDate().toString());

                // Process content (for both Body and Attachments)
                Object content = msg.getContent();
                if (content instanceof Multipart) {
                    processMultipart((Multipart) content, email);
                } else if (content instanceof String) {
                    email.setBody((String) content);
                }

                repository.save(email);
            }

            inbox.close(false);
            store.close();

            return "Emails read and attachments saved successfully into " + SAVE_DIRECTORY;

        } catch (Exception e) {
            e.printStackTrace();
            return "Error reading emails: " + e.getMessage();
        }
    }

    // Helper method to separate Attachments and Body
    private void processMultipart(Multipart multipart, EmailEntity email) throws Exception {
        for (int i = 0; i < multipart.getCount(); i++) {
            BodyPart bodyPart = multipart.getBodyPart(i);

            // If the part is an attachment
            if (Part.ATTACHMENT.equalsIgnoreCase(bodyPart.getDisposition()) || 
               (bodyPart.getFileName() != null && !bodyPart.getFileName().isEmpty())) {
                
                String fileName = bodyPart.getFileName();
                // Added timestamp for unique name
                String filePath = SAVE_DIRECTORY + System.currentTimeMillis() + "_" + fileName; 
                
                ((MimeBodyPart) bodyPart).saveFile(filePath);

                // Set database entity fields
                email.setAttachmentName(fileName);
                email.setAttachmentPath(filePath);
            
            } else if (bodyPart.isMimeType("text/plain")) {
                // This is just the body
                email.setBody(bodyPart.getContent().toString());
            } else if (bodyPart.isMimeType("text/html") && email.getBody() == null) {
                // If plain text is not available, take HTML body
                email.setBody(bodyPart.getContent().toString());
            } else if (bodyPart.getContent() instanceof Multipart) {
                // Check recursively for nested multipart
                processMultipart((Multipart) bodyPart.getContent(), email);
            }
        }
    }
}