package com.demo.MailReader;

//package com.mailreader.emailreader.repository;

//import com.mailreader.emailreader.model.EmailEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailRepository extends JpaRepository<EmailEntity, Long> {
}

