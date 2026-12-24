package com.bigid.service;

import com.bigid.domain.Conversation;
import com.bigid.domain.DirectMessage;
import com.bigid.domain.UserAccount;
import com.bigid.domain.UserConnection;
import com.bigid.dto.ApiDtos.ConnectionRequestResponse;
import com.bigid.dto.ApiDtos.ConversationResponse;
import com.bigid.dto.ApiDtos.DirectMessageResponse;
import com.bigid.dto.ApiDtos.SendMessageRequest;
import com.bigid.dto.ApiDtos.TypingResponse;
import com.bigid.dto.ApiDtos.UserResponse;
import com.bigid.event.DomainEvent;
import com.bigid.event.EventPublisher;
import com.bigid.exception.ApiException;
import com.bigid.repo.ConversationRepository;
import com.bigid.repo.DirectMessageRepository;
import com.bigid.repo.UserAccountRepository;
import com.bigid.repo.UserConnectionRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConnectionService {

    private final UserAccountRepository users;
    private final UserConnectionRepository connections;
    private final ConversationRepository conversations;
    private final DirectMessageRepository messages;
    private final NotificationService notifications;
    private final SocialService socialService;
    private final EventPublisher events;
    private final Map<String, TypingResponse> typing = new ConcurrentHashMap<>();

    public ConnectionService(
            UserAccountRepository users,
            UserConnectionRepository connections,
            ConversationRepository conversations,
            DirectMessageRepository messages,
            NotificationService notifications,
            SocialService socialService,
            EventPublisher events) {
        this.users = users;
        this.connections = connections;
        this.conversations = conversations;
        this.messages = messages;
        this.notifications = notifications;
        this.socialService = socialService;
        this.events = events;
    }

    @Transactional
    public UserResponse request(UserAccount actor, String username) {
        UserAccount target = requireUser(username);
        guardPair(actor, target);
        UserConnection existing = connections.findBetween(actor.getId(), target.getId()).orElse(null);
        if (existing != null && "ACCEPTED".equals(existing.getStatus())) {
            return socialService.profile(username, actor);
        }
        if (existing != null && "PENDING".equals(existing.getStatus())) {
            if (actor.getId().equals(existing.getAddresseeId())) {
                return accept(actor, username);
            }
            return socialService.profile(username, actor);
        }
        if (existing != null) {
            connections.delete(existing);
        }
        UserConnection connection = new UserConnection();
        connection.setRequesterId(actor.getId());
        connection.setAddresseeId(target.getId());
        connection.setStatus("PENDING");
        connections.save(connection);
        notifications.notify(target.getId(), actor.getId(), null, "CONNECT", actor.getUsername() + " sent you a connection request");
        events.publish(EventPublisher.SOCIAL, DomainEvent.of("CONNECT", actor.getId(), target.getId(), null, actor.getUsername() + " sent a connection request"));
        return socialService.profile(username, actor);
    }

    @Transactional
    public UserResponse accept(UserAccount actor, String username) {
        UserAccount target = requireUser(username);
        UserConnection connection = connections.findByRequesterIdAndAddresseeId(target.getId(), actor.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No connection request from this member"));
        if (!"PENDING".equals(connection.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This request is no longer pending");
        }
        connection.setStatus("ACCEPTED");
        connection.setUpdatedAt(Instant.now());
        connections.save(connection);
        openConversation(actor, target);
        notifications.notify(target.getId(), actor.getId(), null, "CONNECTED", actor.getUsername() + " accepted your connection request");
        return socialService.profile(username, actor);
    }

    @Transactional
    public UserResponse decline(UserAccount actor, String username) {
        UserAccount target = requireUser(username);
        UserConnection connection = connections.findByRequesterIdAndAddresseeId(target.getId(), actor.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No connection request from this member"));
        connection.setStatus("DECLINED");
        connection.setUpdatedAt(Instant.now());
        connections.save(connection);
        return socialService.profile(username, actor);
    }

    @Transactional
    public UserResponse disconnect(UserAccount actor, String username) {
        UserAccount target = requireUser(username);
        connections.findBetween(actor.getId(), target.getId()).ifPresent(connections::delete);
        return socialService.profile(username, actor);
    }

    public List<ConnectionRequestResponse> incoming(UserAccount actor) {
        return connections.findByAddresseeIdAndStatusOrderByCreatedAtDesc(actor.getId(), "PENDING").stream()
                .map(connection -> {
                    UserAccount user = users.findById(connection.getRequesterId()).orElse(null);
                    if (user == null) {
                        return null;
                    }
                    return new ConnectionRequestResponse(
                            connection.getId(),
                            user.getUsername(),
                            user.getAvatarPath(),
                            user.getLocation(),
                            user.getCountry(),
                            connection.getCreatedAt());
                })
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    public List<UserResponse> listConnections(UserAccount actor) {
        return connections.findAcceptedFor(actor.getId()).stream()
                .map(connection -> {
                    Long otherId = actor.getId().equals(connection.getRequesterId())
                            ? connection.getAddresseeId()
                            : connection.getRequesterId();
                    return users.findById(otherId).orElse(null);
                })
                .filter(java.util.Objects::nonNull)
                .map(user -> socialService.profile(user.getUsername(), actor))
                .toList();
    }

    public List<ConversationResponse> listConversations(UserAccount actor) {
        return conversations.findForUser(actor.getId()).stream()
                .map(conversation -> toConversation(conversation, actor))
                .toList();
    }

    @Transactional
    public ConversationResponse open(UserAccount actor, String username) {
        UserAccount target = requireUser(username);
        requireConnected(actor, target);
        return toConversation(openConversation(actor, target), actor);
    }

    @Transactional
    public List<DirectMessageResponse> messages(UserAccount actor, Long conversationId) {
        Conversation conversation = requireConversation(actor, conversationId);
        messages.markRead(conversation.getId(), actor.getId());
        return messages.findByConversationIdOrderByCreatedAtAsc(conversation.getId()).stream()
                .map(this::toMessage)
                .toList();
    }

    @Transactional
    public DirectMessageResponse send(UserAccount actor, Long conversationId, SendMessageRequest request) {
        Conversation conversation = requireConversation(actor, conversationId);
        UserAccount other = otherUser(conversation, actor);
        requireConnected(actor, other);
        String text = request == null || request.body() == null ? "" : request.body().trim();
        String attachment = request == null ? null : request.attachmentPath();
        if (text.isEmpty() && (attachment == null || attachment.isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Message cannot be empty");
        }
        if (text.isEmpty()) {
            text = "Photo";
        }
        DirectMessage message = new DirectMessage();
        message.setConversationId(conversation.getId());
        message.setSenderId(actor.getId());
        message.setBody(text);
        message.setAttachmentPath(attachment);
        message.setReplyToId(request == null ? null : request.replyToId());
        messages.save(message);
        conversation.setUpdatedAt(Instant.now());
        conversations.save(conversation);
        typing.remove(conversation.getId() + ":" + actor.getId());
        notifications.notify(other.getId(), actor.getId(), null, "MESSAGE", actor.getUsername() + " sent you a message");
        events.publish(EventPublisher.MESSAGES, DomainEvent.of("MESSAGE", actor.getId(), other.getId(), conversation.getId(), text));
        return toMessage(message);
    }

    public TypingResponse typing(UserAccount actor, Long conversationId, boolean isTyping) {
        requireConversation(actor, conversationId);
        TypingResponse response = new TypingResponse(actor.getUsername(), isTyping, Instant.now());
        String key = conversationId + ":" + actor.getId();
        if (isTyping) {
            typing.put(key, response);
        } else {
            typing.remove(key);
        }
        events.publish(EventPublisher.MESSAGES, DomainEvent.of("TYPING", actor.getId(), conversationId, conversationId, actor.getUsername()));
        return response;
    }

    public List<TypingResponse> typingState(UserAccount actor, Long conversationId) {
        Conversation conversation = requireConversation(actor, conversationId);
        UserAccount other = otherUser(conversation, actor);
        TypingResponse current = typing.get(conversationId + ":" + other.getId());
        if (current == null || current.at().isBefore(Instant.now().minusSeconds(8))) {
            return List.of();
        }
        return List.of(current);
    }

    public long unreadCount(UserAccount actor) {
        return messages.countUnreadFor(actor.getId());
    }

    private Conversation openConversation(UserAccount actor, UserAccount target) {
        long low = Math.min(actor.getId(), target.getId());
        long high = Math.max(actor.getId(), target.getId());
        return conversations.findByUserLowIdAndUserHighId(low, high).orElseGet(() -> {
            Conversation conversation = new Conversation();
            conversation.setUserLowId(low);
            conversation.setUserHighId(high);
            return conversations.save(conversation);
        });
    }

    private Conversation requireConversation(UserAccount actor, Long conversationId) {
        Conversation conversation = conversations.findById(conversationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversation not found"));
        if (!actor.getId().equals(conversation.getUserLowId()) && !actor.getId().equals(conversation.getUserHighId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot open this conversation");
        }
        return conversation;
    }

    private void requireConnected(UserAccount actor, UserAccount target) {
        guardPair(actor, target);
        UserConnection connection = connections.findBetween(actor.getId(), target.getId()).orElse(null);
        if (connection == null || !"ACCEPTED".equals(connection.getStatus())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Connect with this member before sending a message");
        }
    }

    private void guardPair(UserAccount actor, UserAccount target) {
        if (actor.getId().equals(target.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot connect with yourself");
        }
        UserResponse profile = socialService.profile(target.getUsername(), actor);
        if (profile.blocked()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot connect with this member");
        }
        UserResponse reverse = socialService.profile(actor.getUsername(), target);
        if (reverse.blocked()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot connect with this member");
        }
    }

    private ConversationResponse toConversation(Conversation conversation, UserAccount actor) {
        UserAccount other = otherUser(conversation, actor);
        DirectMessage last = messages.findFirstByConversationIdOrderByCreatedAtDesc(conversation.getId()).orElse(null);
        return new ConversationResponse(
                conversation.getId(),
                other.getUsername(),
                other.getAvatarPath(),
                last == null ? null : last.getBody(),
                conversation.getUpdatedAt(),
                messages.countByConversationIdAndSenderIdNotAndReadAtIsNull(conversation.getId(), actor.getId()));
    }

    private DirectMessageResponse toMessage(DirectMessage message) {
        String sender = users.findById(message.getSenderId()).map(UserAccount::getUsername).orElse("member");
        return new DirectMessageResponse(
                message.getId(),
                message.getConversationId(),
                sender,
                message.getBody(),
                message.getCreatedAt(),
                message.getReadAt(),
                message.getAttachmentPath(),
                message.getReplyToId());
    }

    private UserAccount otherUser(Conversation conversation, UserAccount actor) {
        Long otherId = actor.getId().equals(conversation.getUserLowId())
                ? conversation.getUserHighId()
                : conversation.getUserLowId();
        return users.findById(otherId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private UserAccount requireUser(String username) {
        return users.findByUsername(username).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
