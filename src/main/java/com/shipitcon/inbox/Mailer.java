package com.shipitcon.inbox;

import com.shipitcon.config.AppProperties;
import com.shipitcon.team.Organiser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Plain-text email to an organiser. Ready only when SMTP ({@code SPRING_MAIL_HOST}) and {@code MAIL_FROM} are set;
 * otherwise, and for anyone with no email, it does nothing: the inbox is still the record. A failed send is logged and
 * never fails what the person was doing. Inside a transaction it waits until the commit, so a save that rolls back
 * sends nothing.
 */
@Service
public class Mailer {

    private static final Logger log = LoggerFactory.getLogger(Mailer.class);

    private final ObjectProvider<JavaMailSender> sender;
    private final AppProperties properties;

    public Mailer(ObjectProvider<JavaMailSender> sender, AppProperties properties) {
        this.sender = sender;
        this.properties = properties;
    }

    public boolean isReady() {
        return sender.getIfAvailable() != null && properties.mailFrom() != null && !properties.mailFrom().isBlank();
    }

    /** {@code path} starting with "/" becomes a full link when {@code APP_URL} is set. */
    public String link(String path) {
        String base = properties.baseUrl();
        if (base == null || base.isBlank() || path == null) {
            return null;
        }
        return base.replaceAll("/+$", "") + path;
    }

    /** Sends it, or not (see the class). Returns whether it was handed to the mail server (or will be, on commit). */
    public boolean send(Organiser to, String subject, String body) {
        if (!isReady() || to == null || to.getEmail() == null || to.getEmail().isBlank()) {
            return false;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.mailFrom());
        message.setTo(to.getEmail());
        message.setSubject(subject);
        message.setText(body);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deliver(message, to);
                }
            });
            return true;
        }
        return deliver(message, to);
    }

    private boolean deliver(SimpleMailMessage message, Organiser to) {
        try {
            sender.getObject().send(message);
            return true;
        } catch (MailException e) {
            log.warn("Couldn't email {}: {}", to.getUsername(), e.getMessage());
            return false;
        }
    }
}
