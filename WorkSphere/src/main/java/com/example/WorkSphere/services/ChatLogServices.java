package com.example.WorkSphere.services;

import com.example.WorkSphere.model.*;
import com.example.WorkSphere.repositories.EmailRepository; // NEW IMPORT
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference; // Make sure this is imported
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.time.LocalDate; // NEW IMPORT
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Comparator; // NEW IMPORT
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;


@Service
public class ChatLogServices {

    @Autowired private EmailServices emailService;
    @Autowired private CalendarEventServices calendarService;
    @Autowired private WorkloadMetricServices workloadService;
    @Autowired private OAuth2AuthorizedClientService authorizedClientService;

    // --- NEW DEPENDENCIES ---
    @Autowired private DailyRoutineServices dailyRoutineService;
    @Autowired private EmailRepository emailRepository;
    // --- END NEW DEPENDENCIES ---

    private final WebClient webClient;
    // Use TypeReference for parsing nested maps
    private static final TypeReference<Map<String, Object>> MAP_TYPE_REFERENCE = new TypeReference<>() {};
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Store pending actions AND potential chained secondary actions
    private final Map<String, Map<String, Object>> pendingActions = new ConcurrentHashMap<>(); // Value changed to Map<String, Object>

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    // Constants for internal state tracking
    private static final String PENDING_STATE_KEY = "_pendingState";
    private static final String STATE_AWAITING_REVISION = "AWAITING_REVISION";
    private static final String STATE_AWAITING_CONFIRMATION = "AWAITING_CONFIRMATION";
    private static final String SECONDARY_ACTION_KEY = "_secondaryAction"; // Key for nested action

    public ChatLogServices(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.baseUrl("https://generativelanguage.googleapis.com").build();
    }

    /**
     * Main entry point. Processes query, gets intent, handles action.
     */
    public Mono<ChatbotResponseDto> processQuery(String query, User user, Authentication authentication) {
        // Fetch pending action, now potentially containing nested objects
        Map<String, Object> pendingAction = pendingActions.getOrDefault(user.getId(), null);
        return getIntentFromGemini(query, pendingAction)
                .flatMap(action -> handleAction(action, user, query, authentication));
    }

    /**
     * Central handler for routing actions based on intent. Manages state transitions and chained actions.
     */
    @SuppressWarnings("unchecked") // Suppress warnings for casting Object back to Map
    private Mono<ChatbotResponseDto> handleAction(ChatbotActionDto action, User user, String originalQuery, Authentication authentication) {
        String userId = user.getId();
        String intent = action.getIntent();
        // Use Object for entities map value to accommodate nested _secondaryAction map
        Map<String, Object> entities = new HashMap<>(Optional.ofNullable(action.getEntities()).orElse(Collections.emptyMap()));

        Map<String, Object> pending = pendingActions.get(userId);
        String originalPendingIntent = null;
        String currentState = null;
        Map<String, Object> secondaryActionToChain = null;

        // --- Extract potential secondary action from initial Gemini response ---
        if (entities.containsKey(SECONDARY_ACTION_KEY) && entities.get(SECONDARY_ACTION_KEY) instanceof Map) {
             secondaryActionToChain = (Map<String, Object>) entities.remove(SECONDARY_ACTION_KEY); // Remove it from primary entities
             System.out.println("Detected secondary action: " + secondaryActionToChain.getOrDefault("intent", "unknown"));
        }
        // --- End extraction ---

        if (pending != null) {
            originalPendingIntent = (String) pending.getOrDefault("intent", "unknown");
            currentState = (String) pending.get(PENDING_STATE_KEY);

            System.out.println("Pending action found for user " + userId + ". Original Intent: " + originalPendingIntent + ", Current State: " + currentState);

            // --- State-based merging/handling ---
            if (STATE_AWAITING_REVISION.equals(currentState) && !"cancel".equalsIgnoreCase(intent) && !"confirmation_no".equalsIgnoreCase(intent)) {
                System.out.println("User provided revision instructions. Query: " + originalQuery);
                entities = new HashMap<>(pending); // Use pending data
                entities.put("_revisionInstructions", originalQuery); // Store instructions
                intent = "regenerate_content"; // Use a special internal intent

            } else if (STATE_AWAITING_CONFIRMATION.equals(currentState)) {
                if ("edit_details".equalsIgnoreCase(intent)) {
                    System.out.println("User requested edit during confirmation for user " + userId);
                    entities = new HashMap<>(pending);
                    entities.put("intent", "edit_details");
                } else if ("confirmation_yes".equalsIgnoreCase(intent) || "confirmation_no".equalsIgnoreCase(intent) || "cancel".equalsIgnoreCase(intent)) {
                    System.out.println("Processing confirmation/cancel for pending action for user " + userId);
                    entities = new HashMap<>(pending);
                    entities.put("intent", intent);
                    // Carry over any chained secondary action if present in the original pending state
                    if (pending.containsKey(SECONDARY_ACTION_KEY)) {
                         entities.put(SECONDARY_ACTION_KEY, pending.get(SECONDARY_ACTION_KEY));
                    }
                } else {
                     System.out.println("Unexpected input '" + intent + "' received while awaiting confirmation for user " + userId + ". Re-prompting.");
                     entities = new HashMap<>(pending);
                     intent = originalPendingIntent; // Revert to original intent for re-prompt
                }
            } else if ("provide_details".equalsIgnoreCase(intent)) {
                System.out.println("Merging provided details into pending action for user " + userId);
                pending.putAll(entities); // Merge the new entity (e.g., {"subject": "value"})

                // --- MODIFIED: More robust state clearing ---
                String detailAwaited = (String) pending.get(PENDING_STATE_KEY);
                boolean detailProvided = false;
                // Check if the actual entity expected by the state was provided in the Gemini response
                if ("AWAITING_RECIPIENT".equals(detailAwaited) && entities.containsKey("recipient")) detailProvided = true;
                else if ("AWAITING_SUBJECT".equals(detailAwaited) && entities.containsKey("subject")) detailProvided = true;
                else if ("AWAITING_BODY".equals(detailAwaited) && entities.containsKey("body")) detailProvided = true;
                else if ("AWAITING_TITLE".equals(detailAwaited) && entities.containsKey("title")) detailProvided = true;
                else if ("AWAITING_STARTTIME".equals(detailAwaited) && entities.containsKey("startTime")) detailProvided = true;
                else if ("AWAITING_ENDTIME".equals(detailAwaited) && entities.containsKey("endTime")) detailProvided = true;

                if (detailProvided) {
                     pending.remove(PENDING_STATE_KEY); // Remove the state key ONLY if the expected detail was provided
                     System.out.println("Cleared state key: " + detailAwaited);
                } else {
                     System.out.println("State key " + detailAwaited + " not cleared as expected entity was not found in Gemini response entities: " + entities);
                     // Keep the pending state if the expected entity wasn't extracted by Gemini
                }
                // --- END MODIFICATION ---

                entities = pending; // Use the updated pending map
                intent = originalPendingIntent; // Restore original intent
                entities.put("intent", intent); // Keep entities map consistent

                // Carry over any chained secondary action if present
                if (pending.containsKey(SECONDARY_ACTION_KEY)) {
                     entities.put(SECONDARY_ACTION_KEY, pending.get(SECONDARY_ACTION_KEY));
                }

                // Re-run the appropriate handler with the updated entities (and potentially cleared state)
                System.out.println("Re-evaluating pending action '" + originalPendingIntent + "' after receiving details for user " + userId);
                if ("send_email".equalsIgnoreCase(originalPendingIntent)) {
                    return handleSendEmail(entities, user); // handleSendEmail will check if all details are now present
                } else if ("create_event".equalsIgnoreCase(originalPendingIntent)) {
                    return handleCreateEvent(entities, user); // handleCreateEvent will check if all details are now present
                } else {
                     // Fallback/Error handling if original intent is unknown
                     System.err.println("Error: 'provide_details' processed but original pending intent '" + originalPendingIntent + "' is unknown/unhandled after merging. Clearing state.");
                     pendingActions.remove(userId);
                     return Mono.just(new ChatbotResponseDto("Sorry, I got confused. Could you please start over?"));
                }
                // NOTE: No longer need the redundant block after this for 'provide_details'
            } else {
                System.out.println("Unexpected intent '" + intent + "' received while action pending (State: "+currentState+") for user " + userId + ". Clearing state.");
                pendingActions.remove(userId);
                originalPendingIntent = null;
            }
        } else {
             System.out.println("No pending action for user " + userId + ". Processing new request.");
             // If there's a secondary action from the initial parse, store it in entities for now
             if (secondaryActionToChain != null) {
                 entities.put(SECONDARY_ACTION_KEY, secondaryActionToChain);
                 System.out.println("Storing secondary action within primary action's entities.");
             }
        }
        // --- End state-based handling ---


        System.out.println("Processing Intent: " + intent + ", Entities: " + entities + " for user: " + userId);

        // --- Intent Routing ---
        switch (intent.toLowerCase()) {
            case "send_email":
            case "create_event":
                 // Pass the full entities map (which might contain _secondaryAction)
                return (intent.equalsIgnoreCase("send_email"))
                    ? handleSendEmail(entities, user)
                    : handleCreateEvent(entities, user);

            case "get_workload":
                 pendingActions.remove(userId); // One-off action
                return handleGetWorkload(entities, user);

            // --- NEW CASES ---
            case "get_schedule":
                pendingActions.remove(userId); // One-off action
                return handleGetSchedule(entities, user);

            case "summarize_emails":
                pendingActions.remove(userId); // One-off action
                return handleSummarizeEmails(entities, user);
            // --- END NEW CASES ---

            case "edit_details": // User explicitly asked to edit during confirmation
                Map<String, Object> currentPendingForEdit = pendingActions.get(userId);
                if (currentPendingForEdit != null) {
                    currentPendingForEdit.put(PENDING_STATE_KEY, STATE_AWAITING_REVISION); // Update state
                    pendingActions.put(userId, currentPendingForEdit); // Save state
                    // Ask user HOW they want to revise
                    return Mono.just(new ChatbotResponseDto("Okay, please tell me how you'd like to revise the email content (e.g., change tone, add details, remove my name)."));
                } else {
                    return Mono.just(new ChatbotResponseDto("Sorry, there was nothing for me to edit. Please start over."));
                }

            case "regenerate_content": // Internal intent triggered after receiving revision instructions
                 Map<String, Object> pendingForRegen = pendingActions.get(userId);
                 if (pendingForRegen != null) {
                     String revisionInstructions = (String) entities.get("_revisionInstructions");
                     String originalIntentForRegen = (String) pendingForRegen.getOrDefault("intent", "unknown");
                      // Ensure pendingForRegen entities are Strings for regeneration context
                     Map<String, String> stringEntitiesForRegen = pendingForRegen.entrySet().stream()
                        .filter(entry -> entry.getValue() instanceof String && !entry.getKey().equals(SECONDARY_ACTION_KEY) && !entry.getKey().equals(PENDING_STATE_KEY))
                        .collect(Collectors.toMap(Map.Entry::getKey, e -> (String) e.getValue()));

                     return regenerateEmailContentWithGemini(stringEntitiesForRegen, revisionInstructions)
                         .flatMap(updatedStringEntities -> {
                              if (updatedStringEntities.isEmpty()) {
                                  // Handle regeneration failure
                                  return Mono.just(new ChatbotResponseDto("Sorry, I couldn't revise the content based on your instructions. Please try again or start over."));
                              }
                              // Update pending state with regenerated content
                              pendingForRegen.putAll(updatedStringEntities);
                              // IMPORTANT: Keep the secondary action if it was there
                              // No need to explicitly re-add as pendingForRegen still holds it if it existed.
                              pendingActions.put(userId, pendingForRegen);
                              // Re-run the original handler to ask for confirmation again
                              if ("send_email".equalsIgnoreCase(originalIntentForRegen)) {
                                  return handleSendEmail(pendingForRegen, user);
                              } else { // Assuming only email regeneration for now
                                   System.err.println("Regeneration called for unhandled original intent: " + originalIntentForRegen);
                                   pendingActions.remove(userId);
                                   return Mono.just(new ChatbotResponseDto("Sorry, something went wrong during regeneration. Please start over."));
                              }
                         });
                 } else {
                     System.err.println("Regenerate intent triggered, but no pending action found for user " + userId);
                     return Mono.just(new ChatbotResponseDto("Sorry, I lost track of what we were editing. Please start over."));
                 }


            case "confirmation_yes":
                 // Pass the potential secondary action along
                return handleConfirmationYes(entities, user, authentication);
            case "confirmation_no":
            case "cancel":
                pendingActions.remove(userId);
                return Mono.just(new ChatbotResponseDto(action.getReply())); // Use Gemini's reply for cancel

            case "provide_details":
                 // This case should ideally be fully handled by the logic block earlier.
                 // If we reach here, it likely means the state wasn't cleared correctly or
                 // the original intent couldn't be re-evaluated properly.
                 System.err.println("Error: Reached 'provide_details' case unexpectedly after state handling. Original Intent: '" + originalPendingIntent + "'. Clearing state.");
                 pendingActions.remove(userId);
                 return Mono.just(new ChatbotResponseDto("Sorry, I got confused. Could you please start over?"));

            case "reply":
            case "unknown":
            default:
                pendingActions.remove(userId); // Clear state for simple replies or unknowns
                return Mono.just(new ChatbotResponseDto(action.getReply()));
        }
    }


    // --- Handler Methods ---

    /**
     * Handles send_email intent. Stores potential secondary action. Sets state to AWAITING_CONFIRMATION if complete.
     */
    @SuppressWarnings("unchecked") // For the List cast
    private Mono<ChatbotResponseDto> handleSendEmail(Map<String, Object> entities, User user) {
        String userId = user.getId();
        
        // --- THIS IS THE FIX ---
        Object recipientObj = entities.get("recipient");
        String recipient;
        if (recipientObj instanceof List) {
            // Join the list of recipients with a comma
            recipient = String.join(", ", (List<String>) recipientObj);
        } else {
            // Otherwise, cast as a String (which could be null)
            recipient = (String) recipientObj;
        }
        // --- END OF FIX ---

        String subject = (String) entities.get("subject");
        String body = (String) entities.get("body");

        entities.put("intent", "send_email"); // Ensure intent is set

        // Store secondary action if present
        if (entities.containsKey(SECONDARY_ACTION_KEY)) {
             System.out.println("Storing secondary action in pending state during handleSendEmail.");
             // No explicit action needed here, it's already in the 'entities' map passed around
        }


        if (recipient == null || recipient.isBlank()) {
            entities.put(PENDING_STATE_KEY, "AWAITING_RECIPIENT");
            pendingActions.put(userId, entities); // Save state including potential secondary action
            return Mono.just(new ChatbotResponseDto("Who should I send the email to?"));
        }
        if (subject == null || subject.isBlank()) {
             entities.put(PENDING_STATE_KEY, "AWAITING_SUBJECT");
             pendingActions.put(userId, entities);
            return Mono.just(new ChatbotResponseDto("What should the subject of the email be?"));
        }
        if (body == null || body.isBlank()) {
             entities.put(PENDING_STATE_KEY, "AWAITING_BODY");
             pendingActions.put(userId, entities);
            return Mono.just(new ChatbotResponseDto("What should the body of the email say?"));
        }
        
        // --- Store the (potentially joined) recipient string back into entities ---
        entities.put("recipient", recipient);
        // --- ---

        // All details present - Set state to AWAITING_CONFIRMATION
        entities.put("actionType", "send_email_confirm");
        entities.put(PENDING_STATE_KEY, STATE_AWAITING_CONFIRMATION);
        pendingActions.put(userId, entities); // Save state including potential secondary action

        // Replace placeholder for display
        String bodyForConfirmation = body;
        if (user.getFullName() != null && !user.getFullName().isBlank()) {
             bodyForConfirmation = body.replace("[Your Name]", user.getFullName()).replace("[Your name]", user.getFullName()).replace("[your name]", user.getFullName());
        } else {
             bodyForConfirmation = body.replace("[Your Name]", "").replace("[Your name]", "").replace("[your name]", "");
        }

        String confirmationMsg = String.format(
            "Okay, I'm ready to send an email to '%s' with subject '%s' and the following body:\n\n\"%s\"\n\nShould I proceed? (yes/no) Or tell me what to change.",
            recipient, subject, bodyForConfirmation
        );
        return Mono.just(new ChatbotResponseDto(confirmationMsg));
    }

    /**
     * Handles create_event intent. Stores potential secondary action. Sets state to AWAITING_CONFIRMATION if complete.
     */
     private Mono<ChatbotResponseDto> handleCreateEvent(Map<String, Object> entities, User user) {
        String userId = user.getId();
        String title = (String) entities.get("title");
        String startTimeStr = (String) entities.get("startTime");
        String endTimeStr = (String) entities.get("endTime"); // Can be null

        entities.put("intent", "create_event"); // Ensure intent is set

        // Store secondary action if present
        if (entities.containsKey(SECONDARY_ACTION_KEY)) {
             System.out.println("Storing secondary action in pending state during handleCreateEvent.");
             // No explicit action needed here, it's already in the 'entities' map passed around
        }

        if (title == null || title.isBlank()) {
             entities.put(PENDING_STATE_KEY, "AWAITING_TITLE");
             pendingActions.put(userId, entities); // Save state including potential secondary action
            return Mono.just(new ChatbotResponseDto("What should the title of the event be?"));
        }
        if (startTimeStr == null || startTimeStr.isBlank()) {
             entities.put(PENDING_STATE_KEY, "AWAITING_STARTTIME");
             pendingActions.put(userId, entities);
            return Mono.just(new ChatbotResponseDto("When should the event start? (e.g., 'tomorrow 2pm' or 'YYYY-MM-DDTHH:mm:ss')"));
        }

         LocalDateTime startTime = parseDateTime(startTimeStr);
         if (startTime == null) {
             entities.remove("startTime"); // Remove invalid time
             entities.put(PENDING_STATE_KEY, "AWAITING_STARTTIME");
             pendingActions.put(userId, entities);
             return Mono.just(new ChatbotResponseDto("I couldn't understand the start time format '" + startTimeStr + "'. Please use YYYY-MM-DDTHH:mm:ss"));
         }

         LocalDateTime endTime;
         if (endTimeStr != null && !endTimeStr.isBlank()) {
             endTime = parseDateTime(endTimeStr);
             if (endTime == null) {
                 entities.remove("endTime");
                 entities.put(PENDING_STATE_KEY, "AWAITING_ENDTIME");
                 pendingActions.put(userId, entities);
                 return Mono.just(new ChatbotResponseDto("I couldn't understand the end time format '" + endTimeStr + "'. Please use YYYY-MM-DDTHH:mm:ss or leave blank."));
             }
             if (!endTime.isAfter(startTime)) {
                 entities.remove("endTime");
                 entities.put(PENDING_STATE_KEY, "AWAITING_ENDTIME");
                 pendingActions.put(userId, entities);
                 return Mono.just(new ChatbotResponseDto("End time must be after start time. Please provide a valid end time or leave blank."));
             }
         } else {
             // Default end time if not provided
             endTime = startTime.plusHours(1);
             // Store the calculated end time back into entities
             entities.put("endTime", endTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
         }

        // All details present - Set state to AWAITING_CONFIRMATION
        entities.put("actionType", "create_event_confirm");
        entities.put(PENDING_STATE_KEY, STATE_AWAITING_CONFIRMATION);
        pendingActions.put(userId, entities); // Save state including potential secondary action

        String confirmationMsg = String.format(
            "Okay, I'm ready to schedule '%s' starting at %s and ending at %s. Is that correct? (yes/no) Or tell me what to change.",
            title,
            startTime.format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a")),
            endTime.format(DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a"))
        );
        return Mono.just(new ChatbotResponseDto(confirmationMsg));
    }

    // parseDateTime (unchanged)
    private LocalDateTime parseDateTime(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.isBlank()) return null;
        try {
            // Attempt ISO format first
            return LocalDateTime.parse(dateTimeStr, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        } catch (Exception e) {
             System.err.println("Could not parse datetime string '"+ dateTimeStr + "' with ISO format. Error: " + e.getMessage());
             // Add fallback parsing logic here if needed (e.g., using relative terms like "tomorrow 2pm")
             // For simplicity, we'll return null for now if ISO fails.
            return null;
        }
    }

    // handleGetWorkload (unchanged)
    private Mono<ChatbotResponseDto> handleGetWorkload(Map<String, Object> entities, User user) {
        String period = (String) entities.getOrDefault("period", "weekly");
        try {
            WorkLoadstatsdto stats = workloadService.calculateWorkloadStats(user, period);
            String response = String.format("Your %s workload score is %.0f/100. Emails Received: %d, Meetings Attended: %d, Tasks Completed: %d.",
                    period, stats.getWorkloadScore(),
                    Optional.ofNullable(stats.getEmailStats()).map(m -> (long)m.getOrDefault("totalReceived", 0L)).orElse(0L),
                    Optional.ofNullable(stats.getMeetingStats()).map(m -> (long)m.getOrDefault("attended", 0L)).orElse(0L),
                    Optional.ofNullable(stats.getTaskStats()).map(m -> (long)m.getOrDefault("completed", 0L)).orElse(0L) );
            return Mono.just(new ChatbotResponseDto(response));
        } catch (Exception e) {
             System.err.println("Error calculating workload stats via chatbot: " + e.getMessage()); e.printStackTrace();
            return Mono.just(new ChatbotResponseDto("Sorry, I couldn't calculate your workload stats right now."));
        }
    }

    // --- NEW HANDLER METHODS ---

    /**
     * Handles get_schedule intent. Fetches today's or a specific date's routine.
     */
    private Mono<ChatbotResponseDto> handleGetSchedule(Map<String, Object> entities, User user) {
        String dateStr = (String) entities.get("date"); // e.g., "today", "tomorrow", or "YYYY-MM-DD"
        LocalDate date;
        
        if (dateStr == null || dateStr.isBlank() || "today".equalsIgnoreCase(dateStr)) {
            date = LocalDate.now();
            dateStr = "today";
        } else if ("tomorrow".equalsIgnoreCase(dateStr)) {
            date = LocalDate.now().plusDays(1);
        } else {
            try {
                date = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (Exception e) {
                return Mono.just(new ChatbotResponseDto("I couldn't understand that date. Please use 'today', 'tomorrow', or 'YYYY-MM-DD'."));
            }
        }

        Optional<DailyRoutine> routineOpt = dailyRoutineService.getRoutineForDate(user, date);

        if (routineOpt.isEmpty()) {
            // For a simple query, just report it's not found.
            return Mono.just(new ChatbotResponseDto("No routine found for " + dateStr));
        }

        DailyRoutine routine = routineOpt.get();
        if (routine.getItems() == null || routine.getItems().isEmpty()) {
            return Mono.just(new ChatbotResponseDto("Your schedule for " + dateStr + " is clear!"));
        }

        String scheduleSummary = routine.getItems().stream()
            .sorted(Comparator.comparing(RoutineItem::getStartTime))
            .map(item -> String.format("- %s to %s: %s (%s)",
                item.getStartTime().format(DateTimeFormatter.ofPattern("hh:mm a")),
                item.getEndTime().format(DateTimeFormatter.ofPattern("hh:mm a")),
                item.getTaskDescription(),
                item.getSourceType().name())
            )
            .collect(Collectors.joining("\n"));

        return Mono.just(new ChatbotResponseDto("Here is your schedule for " + dateStr + ":\n" + scheduleSummary));
    }

    /**
     * Handles summarize_emails intent. Fetches emails and asks Gemini to summarize.
     */
    private Mono<ChatbotResponseDto> handleSummarizeEmails(Map<String, Object> entities, User user) {
        String sender = (String) entities.get("sender");
        if (sender == null || sender.isBlank()) {
            return Mono.just(new ChatbotResponseDto("Who do you want me to summarize emails from?"));
        }

        List<Email> emails = emailRepository.findByOwnerAndSenderContainingIgnoreCase(user, sender);

        if (emails.isEmpty()) {
            return Mono.just(new ChatbotResponseDto("I couldn't find any emails from a sender matching '" + sender + "'."));
        }
        
        // Limit to 5 emails to avoid huge prompts
        List<Email> emailsToSummarize = emails.stream().limit(5).collect(Collectors.toList());

        return summarizeEmailsWithGemini(emailsToSummarize, user)
            .map(summary -> new ChatbotResponseDto("Here's a summary of the last " + emailsToSummarize.size() + " emails from '" + sender + "':\n\n" + summary));
    }


    /**
     * Executes the confirmed primary action and then triggers the secondary action if one exists.
     */
    @SuppressWarnings("unchecked")
    private Mono<ChatbotResponseDto> handleConfirmationYes(Map<String, Object> confirmedEntities, User user, Authentication authentication) {
        String userId = user.getId();
        // Retrieve the full pending action, including potential secondary action
        Map<String, Object> actionToExecute = pendingActions.remove(userId);

        if (actionToExecute == null) {
            return Mono.just(new ChatbotResponseDto("There was nothing for me to confirm. What would you like to do?"));
        }

        String actionType = (String) actionToExecute.get("actionType");
        Map<String, Object> secondaryAction = actionToExecute.containsKey(SECONDARY_ACTION_KEY) ?
            (Map<String, Object>) actionToExecute.get(SECONDARY_ACTION_KEY) : null;

        System.out.println("Executing confirmed action '" + actionType + "' for user " + userId +
                           (secondaryAction != null ? ". Secondary action pending: " + secondaryAction.get("intent") : "."));

        // Authentication checks (unchanged)
        if (!(authentication instanceof OAuth2AuthenticationToken)) {
            return Mono.just(new ChatbotResponseDto("Sorry, authentication issue. Please try again."));
         }
        OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
        String clientRegistrationId = oauthToken.getAuthorizedClientRegistrationId();
        String principalName = oauthToken.getName();
        OAuth2AuthorizedClient authorizedClient = authorizedClientService.loadAuthorizedClient(clientRegistrationId, principalName);

        if (authorizedClient == null) {
             return Mono.just(new ChatbotResponseDto("Sorry, couldn't get authorization. Please re-authenticate."));
        }

        // --- Execute Primary Action Logic ---
        Mono<String> primaryActionResultMono; // Mono to hold the success/failure message of the primary action

        if ("send_email_confirm".equals(actionType)) {
            SendEmailDto emailDto = new SendEmailDto();
            emailDto.setRecipient((String)actionToExecute.get("recipient")); // Already a (potentially comma-joined) string
            emailDto.setSubject((String)actionToExecute.get("subject"));
            String originalBody = (String)actionToExecute.get("body");
            String finalBody = originalBody;
             if (user.getFullName() != null && !user.getFullName().isBlank()) {
                 finalBody = originalBody.replace("[Your Name]", user.getFullName()).replace("[Your name]", user.getFullName()).replace("[your name]", user.getFullName());
             } else { finalBody = originalBody.replace("[Your Name]", "").replace("[Your name]", "").replace("[your name]", ""); }
            emailDto.setBody(finalBody);
            try {
                emailService.sendEmail(user, emailDto, authorizedClient);
                primaryActionResultMono = Mono.just("Okay, I've sent the email.");
            } catch (Exception e) {
                 System.err.println("Error sending email: " + e.getMessage()); e.printStackTrace();
                 primaryActionResultMono = Mono.just("Sorry, error sending email: " + e.getMessage());
                 secondaryAction = null; // Don't proceed with secondary action if primary failed
             }
        } else if ("create_event_confirm".equals(actionType)) {
             CreateEventDto eventDto = new CreateEventDto();
             eventDto.setTitle((String)actionToExecute.get("title"));
             LocalDateTime startTime = parseDateTime((String)actionToExecute.get("startTime"));
             LocalDateTime endTime = parseDateTime((String)actionToExecute.get("endTime")); // endTime should be calculated and stored by handleCreateEvent if missing initially

             if(startTime == null || endTime == null) {
                  primaryActionResultMono = Mono.just("Sorry, error with event times. Please start over.");
                  secondaryAction = null; // Don't proceed
             } else {
                 eventDto.setStartTime(startTime);
                 eventDto.setEndTime(endTime);
                 eventDto.setDescription((String)actionToExecute.getOrDefault("description", ""));
                 try {
                     Optional<CalendarEvent> createdEventOpt = calendarService.createNewEvent(eventDto, user, authorizedClient);
                     if (createdEventOpt.isPresent()) {
                        primaryActionResultMono = Mono.just("Okay, I've scheduled the event: '" + createdEventOpt.get().getTitle() + "'.");
                        // If secondary action is send_email, inject event details
                        if (secondaryAction != null && "send_email".equals(secondaryAction.get("intent"))) {
                             String eventTitle = createdEventOpt.get().getTitle();
                             String eventTime = createdEventOpt.get().getStartTime().format(DateTimeFormatter.ofPattern("MMM dd 'at' hh:mm a"));
                             // Modify secondary action's body or subject if needed
                             String existingBody = (String) secondaryAction.getOrDefault("body", "");
                             if (existingBody.isBlank() || existingBody.contains("this meeting") || existingBody.contains("the meeting")) { // Auto-generate/update body
                                  secondaryAction.put("body", String.format("Hi,\n\nPlease attend the meeting '%s' scheduled for %s.\n\nThanks,\n%s",
                                       eventTitle, eventTime, user.getFullName() != null ? user.getFullName() : ""));
                             }
                             if (!secondaryAction.containsKey("subject") || ((String)secondaryAction.get("subject")).isBlank()) {
                                 secondaryAction.put("subject", "Meeting Invitation: " + eventTitle);
                             }
                             System.out.println("Updated secondary email action with event details.");
                        }
                     } else {
                         primaryActionResultMono = Mono.just("Sorry, couldn't schedule the event, a conflict was detected.");
                         secondaryAction = null; // Don't proceed
                     }
                 } catch (Exception e) {
                      System.err.println("Error creating event: " + e.getMessage()); e.printStackTrace();
                      primaryActionResultMono = Mono.just("Sorry, error scheduling event: " + e.getMessage());
                      secondaryAction = null; // Don't proceed
                 }
             }
        } else {
             System.err.println("Confirmation 'yes' for unknown actionType: " + actionType);
             primaryActionResultMono = Mono.just("I'm not sure what I was confirming. Please try again.");
             secondaryAction = null; // Don't proceed
        }

        // --- Chain Secondary Action ---
        final Map<String, Object> finalSecondaryAction = secondaryAction; // Need final variable for lambda

        return primaryActionResultMono.flatMap(primaryResultMessage -> {
            if (finalSecondaryAction != null) {
                System.out.println("Primary action successful. Initiating secondary action: " + finalSecondaryAction.get("intent"));
                // Create a synthetic ChatbotActionDto for the secondary action
                ChatbotActionDto secondaryActionDto = new ChatbotActionDto(
                    (String) finalSecondaryAction.get("intent"),
                    // Convert Map<String, Object> back to Map<String, String> if possible
                    finalSecondaryAction.entrySet().stream()
                        .filter(entry -> entry.getValue() instanceof String)
                        .collect(Collectors.toMap(Map.Entry::getKey, e -> (String) e.getValue())),
                    "" // Reply will be generated by the handler
                );
                // Call handleAction recursively, prepending the primary result message
                return handleAction(secondaryActionDto, user, "", authentication) // originalQuery is irrelevant here
                         .map(secondaryResponse -> new ChatbotResponseDto(primaryResultMessage + "\n\n" + secondaryResponse.getResponse()));
            } else {
                // No secondary action, just return the primary result
                return Mono.just(new ChatbotResponseDto(primaryResultMessage));
            }
        });
    }


    /**
     * Calls Gemini API. Prompt updated to detect primary and secondary actions.
     */
    @SuppressWarnings("unchecked")
    private Mono<ChatbotActionDto> getIntentFromGemini(String query, Map<String, Object> pendingActionContext) { // Changed to Map<String, Object>
        String url = "/v1/models/gemini-2.5-flash:generateContent?key=" + geminiApiKey;

        // --- UPDATED PROMPT ---
        String baseInstruction = """
            You are an assistant for the WorkSphere app. Goal: understand requests to perform actions like sending emails or creating events, handle confirmations, edits, and potentially identify a primary AND a secondary action in one query.
            Analyze query based on context. Determine the 'intent' of the PRIMARY action, extract its 'entities', generate a 'reply'.
            If a secondary, distinct action (e.g., send an email AFTER creating an event) is mentioned, include its details as a nested JSON object under the '_secondaryAction' key within the primary action's 'entities'.
            Return ONLY valid JSON: {"intent": "...", "entities": {"primary_entity": "...", "_secondaryAction": {"intent": "...", "entities": {...}}}, "reply": "..."}.
            If no secondary action, omit '_secondaryAction'.
            """;

        String possibleIntents;
        String contextInstruction = "";
        String intentToGuide = "unknown";
        boolean needsConfirmation = false;
        boolean isPending = (pendingActionContext != null && !pendingActionContext.isEmpty());
        String currentState = isPending ? (String) pendingActionContext.get(PENDING_STATE_KEY) : null;

        if (isPending && !STATE_AWAITING_REVISION.equals(currentState)) {
            intentToGuide = (String) pendingActionContext.getOrDefault("intent", "unknown");
            possibleIntents = "Possible intents: 'provide_details', 'confirmation_yes', 'confirmation_no', 'edit_details', 'cancel'.";
            String missingInfo = "";

            if ("send_email".equals(intentToGuide)) {
                needsConfirmation = pendingActionContext.containsKey("recipient") && pendingActionContext.containsKey("subject") && pendingActionContext.containsKey("body");
                if (!needsConfirmation) missingInfo = "recipient, subject, or body";
            } else if ("create_event".equals(intentToGuide)) {
                 needsConfirmation = pendingActionContext.containsKey("title") && pendingActionContext.containsKey("startTime");
                 if (!needsConfirmation) missingInfo = "title or start time";
            }

            if (STATE_AWAITING_CONFIRMATION.equals(currentState) || needsConfirmation) {
                contextInstruction = "User was asked for confirmation (yes/no) for pending '" + intentToGuide + "'. Determine if the query is 'confirmation_yes', 'confirmation_no', 'edit_details' (any request for changes), or 'cancel'.";
                possibleIntents = "Possible intents: 'confirmation_yes', 'confirmation_no', 'edit_details', 'cancel'.";
            } else if (!missingInfo.isEmpty()){
                 if ("send_email".equals(intentToGuide)) { /* ... find specific missing field ... */ }
                 else if ("create_event".equals(intentToGuide)) { /* ... find specific missing field ... */ }
                contextInstruction = "User was asked for " + missingInfo + " for pending '" + intentToGuide + "'. If query provides this, set intent='provide_details' and extract the value.";
            } else {
                 contextInstruction = "Pending '" + intentToGuide + "' action (State: "+currentState+"). Understand if user is confirming, cancelling, editing, or providing details.";
            }

        } else if (STATE_AWAITING_REVISION.equals(currentState)) {
             System.out.println("Treating user query as revision instructions.");
             Map<String, Object> revisionEntities = Map.of("_revisionInstructions", query);
             // Return ChatbotActionDto with Map<String, Object>
             return Mono.just(new ChatbotActionDto("regenerate_content", revisionEntities, "Okay, let me revise based on that..."));

        } else { // No pending action
            // --- MODIFIED ---
            possibleIntents = "Possible PRIMARY intents: 'send_email', 'create_event', 'get_workload', 'get_schedule', 'summarize_emails', 'reply', 'unknown'.";
            contextInstruction = "This is a new request. Identify the primary action and potentially a secondary action.";
        }

        // Entity instruction (Updated for _secondaryAction and new intents)
        String entityInstruction = """
            Entities:
            - Primary 'send_email': 'recipient' (string OR array of strings), 'subject' (string), 'body' (string). *Generate body if only topic given.*
            - Primary 'create_event': 'title', 'startTime' (Strict ISO YYYY-MM-DDTHH:mm:ss from relative, today=%s), 'endTime' (Strict ISO YYYY-MM-DDTHH:mm:ss, optional, default 1hr).
            - Primary 'get_workload': 'period' ('daily'/'weekly').
            - Primary 'get_schedule': 'date' (Extract "today", "tomorrow", or ISO YYYY-MM-DD. Default "today").
            - Primary 'summarize_emails': 'sender' (The name or email of the person to summarize emails from).
            - 'provide_details': Extract the specific missing value (e.g., {"subject": "value"}).
            - 'edit_details', 'confirmation_yes', 'confirmation_no', 'cancel': *No entity extraction needed.*
            - '_secondaryAction': If present, MUST be a JSON object: {"intent": "...", "entities": {...}}. Extract details for secondary 'send_email' or 'create_event'.

            *Extract ALL available entities for BOTH primary and secondary actions in first turn.*
            """.formatted(LocalDate.now());

        String confirmationHandling = """
            Confirmation/Edit Handling:
            - If context requires confirmation: Detect 'confirmation_yes', 'confirmation_no', or 'edit_details' (if user asks to change anything).
            """;

        // Reply instruction (Updated for new intents)
        String replyInstruction = """
            Reply Generation ('reply'):
            - If asking for info: Ask clearly for the primary action's missing info.
            - If asking for confirmation: Summarize the PRIMARY action, ask "Should I proceed? (yes/no) Or tell me what to change." (DO NOT mention secondary action yet).
            - If 'edit_details': Reply "Okay, asking for revision details."
            - 'confirmation_yes': "Okay, proceeding..." (Backend handles secondary action message).
            - 'confirmation_no'/'cancel': "Okay, cancelled."
            - 'get_workload': "Okay, getting stats..."
            - 'get_schedule': "Okay, let me check your schedule..."
            - 'summarize_emails': "Okay, summarizing emails from [sender]..." (If sender missing, ask "Who from?").
            - 'reply'/'unknown': Conversational response.
            """;

        String prompt = baseInstruction + "\n\n" + contextInstruction + "\n\n" + possibleIntents + "\n\n" + entityInstruction + "\n\n" + confirmationHandling + "\n\n" + replyInstruction + "\n\nUser Query: '" + query + "'";
        // --- END OF UPDATED PROMPT ---

        // Build Request & Send (Remains the same)
        PartDto part = new PartDto(); part.setText(prompt);
        ContentDto content = new ContentDto(); content.setParts(List.of(part));
        GeminiRequestDto requestDto = new GeminiRequestDto(); requestDto.setContents(List.of(content));

        // Logging (Remains the same)
        System.out.println("\n=========================================================");
        System.out.println("Calling Gemini - Pending Action Context: " + isPending + ", State: " + currentState);
        System.out.println("---- Sending Prompt Snippet ----\n" + prompt.substring(0, Math.min(prompt.length(), 1000)) + "...\n" + "------------------------------");
        // try { String requestBodyJson = objectMapper.writeValueAsString(requestDto); System.out.println("---- Sending Request Body JSON Snippet ----\n" + requestBodyJson.substring(0, Math.min(requestBodyJson.length(), 500)) + "...\n" + "-----------------------------------------"); } catch (JsonProcessingException e) { System.err.println("!!! Error serializing request DTO for logging: " + e.getMessage()); }
        System.out.println("=========================================================");


        return webClient.post()
                .uri(url).contentType(MediaType.APPLICATION_JSON).body(BodyInserters.fromValue(requestDto))
                .retrieve()
                .bodyToMono(JsonNode.class)
                 .doOnError(error -> { /* ... Enhanced logging ... */
                    System.err.println("\n!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!");
                    System.err.println("!!! Gemini API Call Failed!");
                    System.err.println("!!! Pending Action Context was: " + isPending + ", State: " + currentState);
                    System.err.println("!!! Error: " + error.getMessage());
                    System.err.println("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!\n");
                 })
                .map(responseNode -> { // Process successful response
                     System.out.println("---- Received Raw Gemini Response ----\n" + responseNode.toPrettyString() + "\n------------------------------------");
                     try {
                        if (responseNode.has("candidates") && responseNode.get("candidates").isArray() && !responseNode.get("candidates").isEmpty()) {
                            JsonNode textNode = responseNode.path("candidates").get(0).path("content").path("parts").get(0).path("text");
                             if (textNode.isMissingNode()){ return new ChatbotActionDto("unknown", Collections.emptyMap(), "Sorry, bad AI response structure."); }
                             String jsonResponse = textNode.asText();
                             if (jsonResponse.startsWith("```json")) jsonResponse = jsonResponse.substring(7); if (jsonResponse.endsWith("```")) jsonResponse = jsonResponse.substring(0, jsonResponse.length() - 3); jsonResponse = jsonResponse.trim();

                             ChatbotActionDto action;
                             try {
                                 // Parse into a temporary map first to handle potential nested objects
                                 Map<String, Object> tempMap = objectMapper.readValue(jsonResponse, MAP_TYPE_REFERENCE);
                                 action = new ChatbotActionDto();
                                 action.setIntent((String) tempMap.getOrDefault("intent", "unknown"));
                                 action.setReply((String) tempMap.getOrDefault("reply", ""));
                                 // Extract entities, including the nested _secondaryAction if present
                                 action.setEntities((Map<String, Object>) tempMap.getOrDefault("entities", Collections.emptyMap()));

                             } catch (JsonProcessingException jsonEx) {
                                 System.err.println("!!! Failed JSON parse: " + jsonEx.getMessage() + ". Raw: " + jsonResponse.substring(0, Math.min(jsonResponse.length(), 200)));
                                 return new ChatbotActionDto("unknown", Collections.emptyMap(), extractFallbackReply(responseNode));
                             }

                            if (action.getEntities() == null) action.setEntities(Collections.emptyMap());
                            if (action.getIntent() == null || action.getIntent().isBlank()) action.setIntent("unknown");
                            if (action.getReply() == null || action.getReply().isBlank()) { action.setReply(extractFallbackReply(responseNode)); }
                             System.out.println("Parsed Action DTO: " + action);
                             return action;
                        } else if (responseNode.has("promptFeedback")) {
                            return new ChatbotActionDto("error", Map.of(), "Blocked: "+responseNode.path("promptFeedback").path("blockReason").asText("Unknown"));
                        } else {
                            return new ChatbotActionDto("unknown", Map.of(), "Sorry, empty AI response.");
                        }
                     } catch(Exception e){
                         System.err.println("!!! Unexpected error processing Gemini response: " + e.getMessage());
                         e.printStackTrace();
                         return new ChatbotActionDto("unknown", Map.of(), "Sorry, error processing AI response.");
                     }
                })
                .onErrorResume(e -> {
                      String errorMsg = e.getMessage(); if (e instanceof org.springframework.web.reactive.function.client.WebClientResponseException wcre) { errorMsg = wcre.getStatusCode() + " " + wcre.getStatusText(); }
                    return Mono.just(new ChatbotActionDto("error", Collections.emptyMap(), "Sorry, AI service error ("+ errorMsg +"). Try again."));
                });
    }

     /**
      * Calls Gemini specifically to regenerate email content based on revision instructions.
      * Expects Map<String, String> for original entities.
      */
     private Mono<Map<String, String>> regenerateEmailContentWithGemini(Map<String, String> originalEntities, String revisionInstructions) {
         String url = "/v1/models/gemini-2.5-flash:generateContent?key=" + geminiApiKey;

         String recipient = originalEntities.getOrDefault("recipient", "unknown recipient");
         String originalSubject = originalEntities.getOrDefault("subject", "original subject");
         String originalBody = originalEntities.getOrDefault("body", "original body content");

         String prompt = """
             You are an email assistant. You previously generated or were given the following email details:
             Recipient: %s
             Original Subject: %s
             Original Body:
             \"%s\"

             Now, the user wants to revise it with the following instructions: "%s"

             Please regenerate the email Subject and Body based *only* on the original context and the user's revision instructions. Ensure the body is professional and well-structured.
             Return ONLY a valid JSON object with two keys: "subject" (string) and "body" (string). Example: {"subject": "Updated Subject", "body": "Revised email body content..."}
             """.formatted(recipient, originalSubject, originalBody, revisionInstructions);


         PartDto part = new PartDto(); part.setText(prompt);
         ContentDto content = new ContentDto(); content.setParts(List.of(part));
         GeminiRequestDto requestDto = new GeminiRequestDto(); requestDto.setContents(List.of(content));

         System.out.println("\n--- Calling Gemini for Regeneration ---");
         System.out.println("Prompt Snippet:\n" + prompt.substring(0, Math.min(prompt.length(), 500)) + "...\n------------------------------------");

         return webClient.post()
                 .uri(url).contentType(MediaType.APPLICATION_JSON).body(BodyInserters.fromValue(requestDto))
                 .retrieve()
                 .bodyToMono(JsonNode.class)
                 .doOnError(error -> System.err.println("!!! Gemini Regeneration Call Failed: " + error.getMessage()))
                 .map(responseNode -> {
                      System.out.println("--- Received Raw Gemini Regeneration Response ---\n" + responseNode.toPrettyString() + "\n-----------------------------------------");
                      try {
                          if (responseNode.has("candidates") && !responseNode.get("candidates").isEmpty()) {
                              JsonNode textNode = responseNode.path("candidates").get(0).path("content").path("parts").get(0).path("text");
                              if (!textNode.isMissingNode()) {
                                  String jsonResponse = textNode.asText().trim();
                                  if (jsonResponse.startsWith("```json")) jsonResponse = jsonResponse.substring(7);
                                  if (jsonResponse.endsWith("```")) jsonResponse = jsonResponse.substring(0, jsonResponse.length() - 3);
                                  jsonResponse = jsonResponse.trim();

                                  // Parse into a Map<String, String>
                                  Map<String, String> regeneratedContent = objectMapper.readValue(jsonResponse, new TypeReference<Map<String, String>>() {});

                                  if (regeneratedContent.containsKey("subject") && regeneratedContent.containsKey("body")) {
                                       System.out.println("Successfully regenerated content: Subject='" + regeneratedContent.get("subject") + "', Body snippet='" + regeneratedContent.get("body").substring(0, Math.min(regeneratedContent.get("body").length(), 50)) + "...'");
                                      return regeneratedContent;
                                  } else {
                                       System.err.println("Regeneration JSON response missing 'subject' or 'body'. Raw JSON: " + jsonResponse);
                                  }
                              } else { System.err.println("Regeneration response missing text node."); }
                          } else { System.err.println("Regeneration response missing candidates."); }
                      } catch (Exception e) {
                          System.err.println("!!! Error processing/parsing regeneration response: " + e.getMessage());
                      }
                      return Collections.<String, String>emptyMap(); // Return empty map on failure
                 })
                 .onErrorResume(e -> {
                     System.err.println("!!! Gemini Regeneration Call Chain Failed: " + e.getMessage());
                     return Mono.just(Collections.<String, String>emptyMap()); // Return empty map on error
                 });
     }

    // --- NEW HELPER METHOD ---

    /**
     * Calls Gemini to summarize a list of emails.
     */
    private Mono<String> summarizeEmailsWithGemini(List<Email> emails, User user) {
        String url = "/v1/models/gemini-2.5-flash:generateContent?key=" + geminiApiKey;

        String emailContent = emails.stream()
            .map(email -> "Subject: " + email.getSubject() + "\nBody: " + email.getSnippet()) // Use snippet for brevity
            .collect(Collectors.joining("\n---\n"));

        String prompt = "You are a productivity assistant for " + user.getFullName() + ". Read the following emails and provide a concise, high-level summary in 3-4 bullet points.\n\n" +
                "--- EMAILS TO ANALYZE ---\n" +
                emailContent +
                "\n--- END EMAILS ---\n\n" +
                "Summary:";

        PartDto part = new PartDto(); part.setText(prompt);
        ContentDto content = new ContentDto(); content.setParts(List.of(part));
        GeminiRequestDto requestDto = new GeminiRequestDto(); requestDto.setContents(List.of(content));

        return webClient.post()
                .uri(url).contentType(MediaType.APPLICATION_JSON).body(BodyInserters.fromValue(requestDto))
                .retrieve()
                .bodyToMono(JsonNode.class)
                .map(responseNode -> {
                    try {
                        if (responseNode.has("candidates") && !responseNode.get("candidates").isEmpty()) {
                            String summary = responseNode.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText("No summary available.");
                            return summary;
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                    return "Sorry, I was unable to generate a summary for those emails.";
                })
                .doOnError(error -> System.err.println("!!! Gemini Summarization Call Failed: " + error.getMessage()))
                .onErrorResume(e -> Mono.just("Sorry, an error occurred while trying to summarize the emails."));
    }


    // extractFallbackReply (unchanged)
    private String extractFallbackReply(JsonNode responseNode) {
        try {
            if (responseNode.has("candidates") && responseNode.get("candidates").isArray() && !responseNode.get("candidates").isEmpty()) {
                String text = responseNode.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText();
                // Avoid returning raw JSON as fallback
                if (!text.isEmpty() && !(text.trim().startsWith("{") && text.trim().endsWith("}")) && !(text.trim().startsWith("[") && text.trim().endsWith("]"))) {
                    // Clean up potential markdown code block
                    if (text.startsWith("```json")) text = text.substring(7); // Remove ```json prefix
                    if (text.startsWith("```")) text = text.substring(3); // Remove ``` prefix
                    if (text.endsWith("```")) text = text.substring(0, text.length() - 3); // Remove ``` suffix
                    if (!text.trim().isEmpty()) return text.trim();
                }
            }
        } catch (Exception ignored) {}
        return "Sorry, I couldn't quite understand that or generate a specific reply.";
    }
}