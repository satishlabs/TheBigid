package com.bigid;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bigid.domain.UserAccount;
import com.bigid.repo.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class BigIdApiTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18-alpine");

    @Autowired
    MockMvc mvc;

    @Autowired
    JsonMapper jsonMapper;

    @Autowired
    UserAccountRepository users;

    @Autowired
    TestAccounts accounts;

    @Test
    void createPostVoteAndComment() throws Exception {

        String token = accounts.token("alice");

        MvcResult created = mvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Paris thoughts",
                                  "body": "What makes Paris special?",
                                  "type": "QUESTION",
                                  "category": "CASUAL",
                                  "latitude": 48.8566,
                                  "longitude": 2.3522,
                                  "location": "Paris",
                                  "country": "France",
                                  "anonymous": false,
                                  "nsfw": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andReturn();

        long postId = jsonMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/v1/posts/" + postId + "/votes")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"UP"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.voteCount").value(1));

        mvc.perform(post("/api/v1/posts/" + postId + "/comments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"The food."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("The food."));

        mvc.perform(get("/api/v1/posts").param("sort", "recent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(1)));

        mvc.perform(get("/api/v1/posts").param("q", "France"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.content[0].country").value("France"));

        mvc.perform(get("/api/v1/maps/current"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].country").value("France"));

        mvc.perform(get("/api/v1/maps/people"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].location").value("Paris"))
                .andExpect(jsonPath("$[0].count", greaterThanOrEqualTo(1)));
    }

    @Test
    void signedInRecentFeedShowsOwnPostsFirst() throws Exception {


        String ownerToken = accounts.token("ownerone", "USER", "Paris", "France", 48.8566, 2.3522);
        String otherToken = accounts.token("ownertwo", "USER", "Lyon", "France", 45.7640, 4.8357);

        mvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Owner first post",
                                  "body": "This should stay near the top for the author.",
                                  "type": "GENERAL",
                                  "category": "CASUAL",
                                  "latitude": 48.8566,
                                  "longitude": 2.3522,
                                  "location": "Paris",
                                  "country": "France",
                                  "anonymous": false,
                                  "nsfw": false
                                }
                                """))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Newer post from someone else",
                                  "body": "This is more recent, but not the signed-in author.",
                                  "type": "GENERAL",
                                  "category": "CASUAL",
                                  "latitude": 45.7640,
                                  "longitude": 4.8357,
                                  "location": "Lyon",
                                  "country": "France",
                                  "anonymous": false,
                                  "nsfw": false
                                }
                                """))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/posts").param("sort", "recent").param("size", "20")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("ownerone"))
                .andExpect(jsonPath("$.content[0].title").value("Owner first post"));
    }

    @Test
    void createRejectsMissingRequiredFields() throws Exception {


        String token = accounts.token("carol", "USER", "Lyon", "France", 45.7640, 4.8357);

        mvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Hi",
                                  "body": "short",
                                  "type": "GENERAL",
                                  "category": "CASUAL",
                                  "anonymous": false,
                                  "nsfw": false
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void swaggerAndOpenApiArePublic() throws Exception {
        mvc.perform(get("/api/v1/openapi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("BIGID API"))
                .andExpect(jsonPath("$.components.securitySchemes['bearer-jwt']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/posts']").exists());

        mvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void communityFeaturesCoverEditFollowRsvpAndMentions() throws Exception {


        String hostToken = accounts.token("hostuser");
        String guestToken = accounts.token("guestuser");

        MvcResult question = mvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Best bakery?",
                                  "body": "Where should I go for bread?",
                                  "type": "QUESTION",
                                  "category": "CASUAL",
                                  "latitude": 48.8566,
                                  "longitude": 2.3522,
                                  "location": "Paris",
                                  "country": "France",
                                  "anonymous": false,
                                  "nsfw": false
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long questionId = jsonMapper.readTree(question.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(put("/api/v1/posts/" + questionId)
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Best bakery in Paris?",
                                  "body": "Where should I go for bread this week?",
                                  "type": "QUESTION",
                                  "category": "CASUAL",
                                  "latitude": 48.8566,
                                  "longitude": 2.3522,
                                  "location": "Paris",
                                  "country": "France",
                                  "anonymous": false,
                                  "nsfw": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Best bakery in Paris?"));

        MvcResult answer = mvc.perform(post("/api/v1/posts/" + questionId + "/comments")
                        .header("Authorization", "Bearer " + guestToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content":"Try @hostuser favorite spot."}
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long commentId = jsonMapper.readTree(answer.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/v1/comments/" + commentId + "/accept")
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").value(true));

        mvc.perform(post("/api/v1/users/hostuser/follow")
                        .header("Authorization", "Bearer " + guestToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.following").value(true));

        MvcResult event = mvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + hostToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Seine picnic",
                                  "body": "Bring a blanket and snacks.",
                                  "type": "EVENT",
                                  "category": "FUNNY",
                                  "latitude": 48.8566,
                                  "longitude": 2.3522,
                                  "location": "Paris",
                                  "country": "France",
                                  "anonymous": false,
                                  "nsfw": false,
                                  "eventDate": "2026-12-31T18:00:00Z"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long eventId = jsonMapper.readTree(event.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/v1/posts/" + eventId + "/rsvp")
                        .header("Authorization", "Bearer " + guestToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reminder":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rsvped").value(true));

        mvc.perform(get("/api/v1/posts/" + eventId + "/calendar.ics"))
                .andExpect(status().isOk());

        mvc.perform(put("/api/v1/users/me/draft")
                        .header("Authorization", "Bearer " + guestToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"payload":"{\\"title\\":\\"Draft title\\"}"}
                                """))
                .andExpect(status().isOk());

        mvc.perform(delete("/api/v1/posts/" + questionId)
                        .header("Authorization", "Bearer " + hostToken))
                .andExpect(status().isOk());
    }

    @Test
    void adminCanListReportedPosts() throws Exception {


        String adminToken = accounts.token("modadmin", "ADMIN", "Paris", "France", 48.8566, 2.3522);
        String reporterToken = accounts.token("reporter", "USER", "Lyon", "France", 45.7640, 4.8357);

        MvcResult created = mvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Needs review",
                                  "body": "Please check this post.",
                                  "type": "GENERAL",
                                  "category": "CASUAL",
                                  "latitude": 48.8566,
                                  "longitude": 2.3522,
                                  "location": "Paris",
                                  "country": "France",
                                  "anonymous": false,
                                  "nsfw": false
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long postId = jsonMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/v1/posts/" + postId + "/votes")
                        .header("Authorization", "Bearer " + reporterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"NSFW","reason":"Queue check"}
                                """))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/admin/reports")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Needs review"))
                .andExpect(jsonPath("$[0].reason").value("Queue check"));

        mvc.perform(post("/api/v1/admin/posts/" + postId + "/hide")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/admin/actions")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").value("HIDE"))
                .andExpect(jsonPath("$[0].postId").value(postId));

        mvc.perform(get("/api/v1/admin/db/tables")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name=='posts')].rowCount").value(hasItem(greaterThanOrEqualTo(1))));

        mvc.perform(get("/api/v1/admin/db/tables/posts")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("posts"))
                .andExpect(jsonPath("$.rows[0].title").value(notNullValue()));

        mvc.perform(get("/api/v1/admin/db/tables")
                        .header("Authorization", "Bearer " + reporterToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void discoverySearchPollsAndHappeningAreAvailable() throws Exception {
        String token = accounts.token("discoverer");
        MvcResult created = mvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Weekend poll picnic",
                                  "body": "Vote for the picnic snack.",
                                  "type": "GENERAL",
                                  "category": "CASUAL",
                                  "latitude": 48.8566,
                                  "longitude": 2.3522,
                                  "location": "Paris",
                                  "country": "France",
                                  "anonymous": false,
                                  "nsfw": false
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long postId = jsonMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/v1/posts/" + postId + "/poll")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"options":["Cheese","Fruit"]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.options.length()").value(2));

        mvc.perform(get("/api/v1/search").param("q", "picnic"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.posts[*].title", hasItem("Weekend poll picnic")));

        mvc.perform(get("/api/v1/events/happening"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.today").isArray());

        mvc.perform(post("/api/v1/translate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text":"hello market","target":"hi"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.translated", notNullValue()));
    }

    @Test
    void aiAssistCanPolishADraftAndSummarizeAThread() throws Exception {

        String token = accounts.token("aiauthor");

        mvc.perform(get("/api/v1/ai/status").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));

        mvc.perform(post("/api/v1/ai/assist")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "action": "COMPOSE",
                                  "title": "weekend market",
                                  "body": "looking for a quiet sunday market near the lake",
                                  "type": "GENERAL"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Weekend market"))
                .andExpect(jsonPath("$.source").value("assist"));

        MvcResult created = mvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Weekend market",
                                  "body": "Looking for a quiet Sunday market near the lake.",
                                  "type": "GENERAL",
                                  "category": "CASUAL",
                                  "longitude": 77.5946,
                                  "latitude": 12.9716,
                                  "location": "Bengaluru",
                                  "country": "India",
                                  "anonymous": false,
                                  "nsfw": false
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        long postId = jsonMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/v1/ai/assist")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"SUMMARY","postId":%d}
                                """.formatted(postId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary", notNullValue()));
    }

    @Test
    void privatePostsStayVisibleToTheAuthor() throws Exception {
        String authorToken = accounts.token("privateauthor");
        String otherToken = accounts.token("privateviewer");

        MvcResult created = mvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + authorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Private notebook",
                                  "body": "Only the author should open this ID.",
                                  "type": "GENERAL",
                                  "category": "CASUAL",
                                  "latitude": 48.8566,
                                  "longitude": 2.3522,
                                  "location": "Paris",
                                  "country": "France",
                                  "anonymous": false,
                                  "nsfw": false,
                                  "privatePost": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.privatePost").value(true))
                .andReturn();
        long postId = jsonMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(get("/api/v1/posts/" + postId)
                        .header("Authorization", "Bearer " + authorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Private notebook"));

        mvc.perform(get("/api/v1/posts/" + postId)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/posts").param("q", "Private notebook"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == " + postId + ")]").isEmpty());

        mvc.perform(get("/api/v1/posts").param("sort", "myposts")
                        .header("Authorization", "Bearer " + authorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(postId));
    }
}
