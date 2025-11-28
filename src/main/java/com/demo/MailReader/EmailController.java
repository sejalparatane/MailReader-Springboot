package com.demo.MailReader;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
public class EmailController {

    private final EmailReaderService service;
    private final EmailRepository repository;

    // Injecting both Service and Repository here
    public EmailController(EmailReaderService service, EmailRepository repository) {
        this.service = service;
        this.repository = repository;
    }

    // 1. Endpoint to read emails
    @GetMapping("/read-mails")
    public String readMails() {
        return service.readEmails();
    }

    // 2. New endpoint to view database data (Use this instead of H2 Console)
    @GetMapping("/view-db")
    public List<EmailEntity> viewDatabase() {
        return repository.findAll();
    }
}