package com.bigid.web;

import com.bigid.dto.ApiDtos.CollectionItemRequest;
import com.bigid.dto.ApiDtos.CollectionRequest;
import com.bigid.dto.ApiDtos.CollectionResponse;
import com.bigid.dto.ApiDtos.MessageResponse;
import com.bigid.security.CurrentUser;
import com.bigid.service.CollectionService;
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
@RequestMapping("/api/v1/collections")
@Tag(name = "Collections", description = "Saved post collections")
public class CollectionController {

    private final CollectionService collections;
    private final CurrentUser currentUser;

    public CollectionController(CollectionService collections, CurrentUser currentUser) {
        this.collections = collections;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "List saved collections")
    public List<CollectionResponse> list() {
        return collections.list(currentUser.require());
    }

    @PostMapping
    @Operation(summary = "Create a collection")
    public CollectionResponse create(@Valid @RequestBody CollectionRequest request) {
        return collections.create(currentUser.require(), request.name());
    }

    @GetMapping("/{id}/posts")
    @Operation(summary = "List post ids in a collection")
    public List<Long> posts(@PathVariable Long id) {
        return collections.posts(currentUser.require(), id);
    }

    @PostMapping("/{id}/posts")
    @Operation(summary = "Add a post to a collection")
    public CollectionResponse add(@PathVariable Long id, @Valid @RequestBody CollectionItemRequest request) {
        return collections.add(currentUser.require(), id, request.postId());
    }

    @DeleteMapping("/{id}/posts/{postId}")
    @Operation(summary = "Remove a post from a collection")
    public MessageResponse remove(@PathVariable Long id, @PathVariable Long postId) {
        collections.removePost(currentUser.require(), id, postId);
        return new MessageResponse("Removed from collection");
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a collection")
    public MessageResponse delete(@PathVariable Long id) {
        collections.delete(currentUser.require(), id);
        return new MessageResponse("Collection deleted");
    }
}
