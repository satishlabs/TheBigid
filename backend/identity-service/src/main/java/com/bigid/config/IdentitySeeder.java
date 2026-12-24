package com.bigid.config;

import com.bigid.domain.UserAccount;
import com.bigid.repo.UserAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@Profile("local")
public class IdentitySeeder {

    @Bean
    CommandLineRunner seedUsers(UserAccountRepository users, PasswordEncoder encoder) {
        return args -> {
            seed(users, encoder, "demo", "demo@bigid.local", "USER", "Bengaluru", "India", 12.9716, 77.5946);
            seed(users, encoder, "admin", "admin@bigid.local", "ADMIN", "Bengaluru", "India", 12.9716, 77.5946);
            seed(users, encoder, "aisha", "aisha@bigid.local", "USER", "Bengaluru", "India", 12.9716, 77.5946);
            seed(users, encoder, "rahul", "rahul@bigid.local", "USER", "Bengaluru", "India", 12.9352, 77.6245);
            seed(users, encoder, "meera", "meera@bigid.local", "USER", "Mumbai", "India", 19.0760, 72.8777);
            seed(users, encoder, "luc", "luc@bigid.local", "USER", "Paris", "France", 48.8566, 2.3522);
        };
    }

    private void seed(
            UserAccountRepository users,
            PasswordEncoder encoder,
            String username,
            String email,
            String type,
            String location,
            String country,
            double latitude,
            double longitude
    ) {
        UserAccount user = users.findByUsername(username).orElseGet(() -> {
            UserAccount created = new UserAccount();
            created.setUsername(username);
            created.setPasswordHash(encoder.encode("password1"));
            created.setEmail(email);
            created.setUserType(type);
            return created;
        });
        user.setEmail(email);
        user.setUserType(type);
        user.setLocation(location);
        user.setCountry(country);
        user.setLatitude(latitude);
        user.setLongitude(longitude);
        user.setEmailVerified(true);
        user.setOnboardingComplete(true);
        users.save(user);
    }
}
