package com.bigid.web;

import com.bigid.dto.ApiDtos.ConnectionRequestResponse;
import com.bigid.dto.ApiDtos.ConversationResponse;
import com.bigid.dto.ApiDtos.DirectMessageResponse;
import com.bigid.dto.ApiDtos.OpenConversationRequest;
import com.bigid.dto.ApiDtos.SendMessageRequest;
import com.bigid.dto.ApiDtos.TypingRequest;
import com.bigid.dto.ApiDtos.TypingResponse;
import com.bigid.dto.ApiDtos.UnreadCountResponse;
import com.bigid.dto.ApiDtos.UserResponse;
import com.bigid.security.CurrentUser;
import com.bigid.service.ConnectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Connections", description = "Connection requests and direct messages")
public class ConnectionController {

    private final ConnectionService connectionService;
    private final CurrentUser currentUser;

    public ConnectionController(ConnectionService connectionService, CurrentUser currentUser) {
        this.connectionService = connectionService;
        this.currentUser = currentUser;
    }

    @PostMapping("/users/{username}/connect")
    @Operation(summary = "Send a connection request")
    public UserResponse connect(@PathVariable String username) {
        return connectionService.request(currentUser.require(), username);
    }

    @PostMapping("/users/{username}/connect/accept")
    @Operation(summary = "Accept a connection request")
    public UserResponse accept(@PathVariable String username) {
        return connectionService.accept(currentUser.require(), username);
    }

    @PostMapping("/users/{username}/connect/decline")
    @Operation(summary = "Decline a connection request")
    public UserResponse decline(@PathVariable String username) {
        return connectionService.decline(currentUser.require(), username);
    }

    @DeleteMapping("/users/{username}/connect")
    @Operation(summary = "Remove a connection or cancel a request")
    public UserResponse disconnect(@PathVariable String username) {
        return connectionService.disconnect(currentUser.require(), username);
    }

    @GetMapping("/users/me/connections")
    @Operation(summary = "List accepted connections")
    public List<UserResponse> connections() {
        return connectionService.listConnections(currentUser.require());
    }

    @GetMapping("/users/me/connection-requests")
    @Operation(summary = "List incoming connection requests")
    public List<ConnectionRequestResponse> requests() {
        return connectionService.incoming(currentUser.require());
    }

    @GetMapping("/conversations")
    @Operation(summary = "List conversations")
    public List<ConversationResponse> conversations() {
        return connectionService.listConversations(currentUser.require());
    }

    @PostMapping("/conversations")
    @Operation(summary = "Open a conversation with a connected member")
    public ConversationResponse open(@Valid @RequestBody OpenConversationRequest request) {
        return connectionService.open(currentUser.require(), request.username());
    }

    @GetMapping("/conversations/{id}/messages")
    @Operation(summary = "List messages in a conversation")
    public List<DirectMessageResponse> messages(@PathVariable Long id) {
        return connectionService.messages(currentUser.require(), id);
    }

    @PostMapping("/conversations/{id}/messages")
    @Operation(summary = "Send a message")
    public DirectMessageResponse send(@PathVariable Long id, @Valid @RequestBody SendMessageRequest request) {
        return connectionService.send(currentUser.require(), id, request);
    }

    @PostMapping("/conversations/{id}/typing")
    @Operation(summary = "Broadcast typing state")
    public TypingResponse typing(@PathVariable Long id, @RequestBody TypingRequest request) {
        return connectionService.typing(currentUser.require(), id, request != null && request.typing());
    }

    @GetMapping("/conversations/{id}/typing")
    @Operation(summary = "Read who is typing in a conversation")
    public List<TypingResponse> typingState(@PathVariable Long id) {
        return connectionService.typingState(currentUser.require(), id);
    }

    @GetMapping("/conversations/unread-count")
    @Operation(summary = "Count unread direct messages")
    public UnreadCountResponse unread() {
        return new UnreadCountResponse(connectionService.unreadCount(currentUser.require()));
    }
}
