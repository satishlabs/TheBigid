package com.bigid.web;

import com.bigid.dto.ApiDtos.HeatPoint;
import com.bigid.dto.ApiDtos.MapPoint;
import com.bigid.dto.ApiDtos.PeoplePoint;
import com.bigid.service.PostService;
import com.bigid.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/maps")
@Tag(name = "Maps", description = "Post coordinates, people clusters, and country heatmap")
public class MapController {

    private final PostService postService;
    private final UserService userService;

    public MapController(PostService postService, UserService userService) {
        this.postService = postService;
        this.userService = userService;
    }

    @GetMapping("/current")
    @SecurityRequirements
    @Operation(summary = "List mapped posts")
    public List<MapPoint> current() {
        return postService.currentMap();
    }

    @GetMapping("/heatmap")
    @SecurityRequirements
    @Operation(summary = "Get post counts by country")
    public List<HeatPoint> heatmap() {
        return postService.heatmap();
    }

    @GetMapping("/people")
    @SecurityRequirements
    @Operation(summary = "Get member counts by city")
    public List<PeoplePoint> people() {
        return userService.peopleMap();
    }
}
