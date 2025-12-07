package com.example.WorkSphere.services;

import com.example.WorkSphere.model.Email;
import com.google.api.services.gmail.model.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
// *** ADD THIS IMPORT ***
import jakarta.mail.Message.RecipientType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.Properties;
import com.example.WorkSphere.model.EmailCluster;
import com.example.WorkSphere.model.SendEmailDto;
import com.example.WorkSphere.model.User;
import com.example.WorkSphere.repositories.EmailRepository;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.googleapis.auth.oauth2.GoogleCredential;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.Base64;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.ListMessagesResponse;
import com.google.api.services.gmail.model.MessagePart;
import com.google.api.services.gmail.model.MessagePartHeader;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

@Service
public class EmailServices {

    @Autowired private EmailRepository emailRepository;
    @Autowired private EmailClusterServices emailClusterService;

    private static final String APPLICATION_NAME = "WorkSphere";

    @Transactional
    public void syncUserEmails(User user, OAuth2AuthorizedClient authorizedClient) throws IOException {
        Gmail gmailService = buildGmailService(authorizedClient);
        String userId = "me";
        List<Message> messages;

        try {
            System.out.println("--- Attempting to fetch message list from Gmail API... ---");
            ListMessagesResponse response = gmailService.users().messages().list(userId).setMaxResults(50L).execute(); // Fetching 50 emails
            messages = response.getMessages() == null ? Collections.emptyList() : response.getMessages();
            System.out.println("--- Successfully fetched " + messages.size() + " message IDs from Gmail. ---");
        } catch (Exception e) {
            System.err.println("---!!! FAILED to fetch message list from Gmail API !!!---");
            e.printStackTrace();
            throw new IOException("Failed to fetch message list from Gmail.", e);
        }


        for (Message message : messages) {
            Message fullMessage = gmailService.users().messages().get(userId, message.getId()).setFormat("full").execute();

            if (fullMessage.getPayload() == null || fullMessage.getPayload().getHeaders() == null) {
                System.out.println("Skipping message ID " + message.getId() + " due to missing payload or headers.");
                continue; // Skip this email if payload or headers are missing
            }

            String subject = "";
            String sender = "";

            for (MessagePartHeader header : fullMessage.getPayload().getHeaders()) {
                if ("Subject".equals(header.getName())) subject = header.getValue();
                if ("From".equals(header.getName())) sender = header.getValue();
            }

            String body = getTextFromMessage(fullMessage);

            System.out.println("----------------------------------------------------");
            System.out.println("Processing email with Subject: " + subject);
            // System.out.println("Extracted Body Length: " + (body != null ? body.length() : 0)); // Log body length safely
            System.out.println("----------------------------------------------------");

            // Safely get snippet, default to empty string if null
            String snippet = fullMessage.getSnippet() != null ? fullMessage.getSnippet() : "";

            EmailCluster cluster = emailClusterService.determineClusterWithAI(subject, snippet, user).block();

            Email emailToSave = emailRepository.findByExternalMessageIdAndOwner(message.getId(), user)
                                  .orElse(new Email());

            emailToSave.setExternalMessageId(fullMessage.getId());
            emailToSave.setOwner(user);
            emailToSave.setSubject(subject);
            emailToSave.setSender(sender);
            emailToSave.setSnippet(snippet);
            emailToSave.setBody(body); // body can be empty string if extraction failed

            // --- BUG FIX: Use the actual email timestamp from Google ---
            long internalDateTimestamp = fullMessage.getInternalDate(); // This should generally exist
            LocalDateTime receivedTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(internalDateTimestamp), ZoneId.systemDefault());
            emailToSave.setReceivedTimestamp(receivedTime);
            // --- END OF BUG FIX ---

            emailToSave.setCluster(cluster);
            emailRepository.save(emailToSave);
        }
    }

    @Transactional
    public void sendEmail(User owner, SendEmailDto emailDto, OAuth2AuthorizedClient authorizedClient) throws MessagingException, IOException {
        Gmail gmailService = buildGmailService(authorizedClient);

        // 1. Create the MimeMessage using JavaMail
        Properties props = new Properties();
        Session session = Session.getDefaultInstance(props, null);
        MimeMessage mimeMessage = new MimeMessage(session);

        mimeMessage.setFrom(new InternetAddress(owner.getEmail()));

        // --- MODIFICATION START ---
        // Use InternetAddress.parse() to handle comma-separated recipients
        // Assumes Gemini/ChatLogServices provides recipients potentially separated by commas
        String recipients = emailDto.getRecipient();
        if (recipients == null || recipients.isBlank()) {
            throw new MessagingException("Recipient address cannot be empty.");
        }
        // Simple replacement of " and " with "," - adjust if needed for more complex cases
        recipients = recipients.replace(" and ", ",").trim();
        // Remove trailing commas if any
        if (recipients.endsWith(",")) {
            recipients = recipients.substring(0, recipients.length() - 1);
        }
        mimeMessage.setRecipients(RecipientType.TO, InternetAddress.parse(recipients));
        // --- MODIFICATION END ---


        mimeMessage.setSubject(emailDto.getSubject() != null ? emailDto.getSubject() : ""); // Handle null subject
        mimeMessage.setText(emailDto.getBody() != null ? emailDto.getBody() : ""); // Handle null body

        // 2. Encode the MimeMessage to a Base64 URL-safe string
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        mimeMessage.writeTo(buffer);
        byte[] rawMessageBytes = buffer.toByteArray();
        String encodedEmail = Base64.encodeBase64URLSafeString(rawMessageBytes);

        // 3. Create a Gmail API Message and send it
        Message message = new Message();
        message.setRaw(encodedEmail);

        System.out.println("Attempting to send email via Gmail API to: " + recipients); // Added log
        Message sentMessage = gmailService.users().messages().send("me", message).execute();
        System.out.println("Email sent successfully via Gmail API. Message ID: " + sentMessage.getId()); // Added log

        // 4. Save a copy of the sent email to the local database
        Email email = new Email();
        email.setExternalMessageId(sentMessage.getId());
        email.setOwner(owner);
        email.setSender(owner.getEmail()); // The sender is the current user
        email.setSubject(emailDto.getSubject() != null ? emailDto.getSubject() : "");
        email.setBody(emailDto.getBody() != null ? emailDto.getBody() : "");

        // Simple snippet generation
        String snippet = emailDto.getBody();
        if (snippet != null && snippet.length() > 100) {
            snippet = snippet.substring(0, 100) + "...";
        } else if (snippet == null) {
            snippet = "";
        }
        email.setSnippet(snippet);
        email.setReceivedTimestamp(LocalDateTime.now()); // Timestamp for sent email

        // 5. Find or create the "Sent" cluster and associate the email with it
        EmailCluster sentCluster = emailClusterService.findOrCreateCluster("Sent", owner);
        email.setCluster(sentCluster);

        emailRepository.save(email);
        System.out.println("Sent email saved locally to 'Sent' cluster."); // Added log
    }

    private String getTextFromMessage(Message message) {
        StringBuilder buffer = new StringBuilder();
        MessagePart payload = message.getPayload();
        if (payload == null) {
             System.err.println("Warning: Message payload is null for message ID: " + message.getId());
             return "";
        }

        try {
            // Prefer HTML, fallback to plain text
            getPart(payload, "text/html", buffer);
            if (buffer.length() == 0) {
                 getPart(payload, "text/plain", buffer);
            }
        } catch (Exception e) {
            System.err.println("Error parsing email body for message ID " + message.getId() + ": " + e.getMessage());
            // Don't print stack trace here usually, let syncUserEmails handle overall errors
        }
        return buffer.toString();
    }

    private void getPart(MessagePart part, String mimeType, StringBuilder buffer) throws IOException {
        if (part == null) return;

        // Direct match for mime type and body data exists
        if (mimeType.equals(part.getMimeType()) && part.getBody() != null && part.getBody().getData() != null) {
            byte[] data = Base64.decodeBase64(part.getBody().getData());
            buffer.append(new String(data, StandardCharsets.UTF_8));
            return; // Found the content, no need to look further down this branch
        }

        // Handle multipart/* types (like multipart/alternative, multipart/related)
        if (part.getMimeType() != null && part.getMimeType().startsWith("multipart/") && part.getParts() != null) {
            for (MessagePart subPart : part.getParts()) {
                getPart(subPart, mimeType, buffer);
                // If we found the desired content type in a subpart, stop searching siblings
                if (buffer.length() > 0 && mimeType.equals(subPart.getMimeType())) {
                   return;
                }
            }
        }
        // Note: This simplified version doesn't handle nested multiparts perfectly,
        // especially for complex structures or attachments, but covers common cases.
    }


    @Scheduled(fixedRate = 3600000) // Example: run every hour
    @Transactional
    public void scheduledOtpDeletion() {
        // Placeholder for future OTP deletion logic if needed
         System.out.println("Scheduled OTP Deletion task running (currently no-op)...");
    }

    public Page<Email> getEmailsForUser(User user, Pageable pageable) {
        return emailRepository.findByOwner(user, pageable);
    }

    public Optional<Email> getEmailById(String id) {
        return emailRepository.findById(id);
    }

    public Gmail buildGmailService(OAuth2AuthorizedClient authorizedClient) {
        String accessToken = authorizedClient.getAccessToken().getTokenValue();
        Credential credential = new GoogleCredential().setAccessToken(accessToken);
        return new Gmail.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance(), credential)
                .setApplicationName(APPLICATION_NAME)
                .build();
    }
}