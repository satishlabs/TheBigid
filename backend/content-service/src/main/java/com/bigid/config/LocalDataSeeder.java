package com.bigid.config;

import com.bigid.domain.Post;
import com.bigid.domain.PostCategory;
import com.bigid.domain.PostType;
import com.bigid.domain.UserAccount;
import com.bigid.repo.PostRepository;
import com.bigid.repo.UserAccountRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile("local")
public class LocalDataSeeder {

    @Bean
    CommandLineRunner seed(UserAccountRepository users, PostRepository posts, PasswordEncoder encoder) {
        return args -> {
            for (int attempt = 0; attempt < 30 && users.findByUsername("demo").isEmpty(); attempt++) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            UserAccount demo = users.findByUsername("demo").orElseGet(() -> {
                UserAccount created = new UserAccount();
                created.setUsername("demo");
                created.setPasswordHash(encoder.encode("password1"));
                created.setEmail("demo@bigid.local");
                return created;
            });
            demo.setLocation("Bengaluru");
            demo.setCountry("India");
            demo.setLatitude(12.9716);
            demo.setLongitude(77.5946);
            users.save(demo);

            UserAccount admin = users.findByUsername("admin").orElseGet(() -> {
                UserAccount created = new UserAccount();
                created.setUsername("admin");
                created.setPasswordHash(encoder.encode("password1"));
                created.setEmail("admin@bigid.local");
                created.setUserType("ADMIN");
                return created;
            });
            admin.setLocation("Bengaluru");
            admin.setCountry("India");
            admin.setLatitude(12.9716);
            admin.setLongitude(77.5946);
            users.save(admin);

            seedMember(users, encoder, "aisha", "Bengaluru", "India", 12.9716, 77.5946);
            seedMember(users, encoder, "rahul", "Bengaluru", "India", 12.9352, 77.6245);
            seedMember(users, encoder, "meera", "Mumbai", "India", 19.0760, 72.8777);
            seedMember(users, encoder, "luc", "Paris", "France", 48.8566, 2.3522);

            saveIfMissing(posts, demo, "Welcome to BIGID", PostType.GENERAL, PostCategory.CASUAL,
                    "Share an idea, question, event, visual, or link. The next reader benefits from how you categorized it.",
                    "Bengaluru", 12.9716, 77.5946, Set.of("welcome", "bigid"), null);
            saveIfMissing(posts, demo, "Night market this Friday", PostType.EVENT, PostCategory.FUNNY,
                    "Street food, live music, and a late walk through the old lanes.",
                    "Bengaluru", 12.9784, 77.6408, Set.of("market", "friday"), Instant.now().plus(3, ChronoUnit.DAYS));
            saveIfMissing(posts, demo, "Monsoon light over Cubbon Park", PostType.VISUAL, PostCategory.SMALL,
                    "Caught the park just after the rain. The paths were still shining.",
                    "Bengaluru", 12.9763, 77.5929, Set.of("photo", "park"), null);
            saveIfMissing(posts, demo, "Best late-night filter coffee?", PostType.QUESTION, PostCategory.CASUAL,
                    "Looking for a place that still feels local after 10pm.",
                    "Bengaluru", 12.9352, 77.6245, Set.of("coffee", "night"), null);
            saveIfMissing(posts, demo, "A map of independent bookshops", PostType.LINK, PostCategory.SERIOUS,
                    "Useful directory for weekend browsing: https://www.openstreetmap.org",
                    "Bengaluru", 12.9719, 77.5937, Set.of("books", "map"), null);

            users.findByUsername("meera").ifPresent(meera -> saveIfMissing(posts, meera, "Harbour lights after rain", PostType.VISUAL, PostCategory.SMALL,
                    "The seafront looked quieter once the clouds opened.",
                    "Mumbai", 19.0760, 72.8777, Set.of("mumbai", "harbour"), null));
            users.findByUsername("luc").ifPresent(luc -> saveIfMissing(posts, luc, "Sunday market near Canal Saint-Martin", PostType.EVENT, PostCategory.CASUAL,
                    "Bring a tote and arrive early for the pastry stall.",
                    "Paris", 48.8566, 2.3522, Set.of("paris", "market"), Instant.now().plus(4, ChronoUnit.DAYS)));
            posts.findAll().stream()
                    .filter(post -> "Sunday market near Canal Saint-Martin".equals(post.getTitle()) && post.getEventDate() == null)
                    .forEach(post -> {
                        post.setEventDate(Instant.now().plus(4, ChronoUnit.DAYS));
                        posts.save(post);
                    });
        };
    }

    private void seedMember(
            UserAccountRepository users,
            PasswordEncoder encoder,
            String username,
            String location,
            String country,
            double latitude,
            double longitude
    ) {
        UserAccount user = users.findByUsername(username).orElseGet(() -> {
            UserAccount created = new UserAccount();
            created.setUsername(username);
            created.setPasswordHash(encoder.encode("password1"));
            created.setEmail(username + "@bigid.local");
            return created;
        });
        user.setLocation(location);
        user.setCountry(country);
        user.setLatitude(latitude);
        user.setLongitude(longitude);
        users.save(user);
    }

    private void saveIfMissing(
            PostRepository posts,
            UserAccount author,
            String title,
            PostType type,
            PostCategory category,
            String body,
            String location,
            double latitude,
            double longitude,
            Set<String> tags,
            Instant eventDate
    ) {
        boolean exists = posts.findAll().stream().anyMatch(post -> title.equals(post.getTitle()));
        if (exists) {
            return;
        }
        Post post = new Post();
        post.setTitle(title);
        post.setBody(body);
        post.setType(type);
        post.setCategory(category);
        post.setCreatedBy(author);
        post.setLocation(location);
        post.setCountry(location.equals("Paris") ? "France" : "India");
        post.setLatitude(latitude);
        post.setLongitude(longitude);
        post.setTags(tags);
        post.setEventDate(eventDate);
        posts.save(post);
    }
}
