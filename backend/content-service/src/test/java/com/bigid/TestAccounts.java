package com.bigid;

import com.bigid.domain.UserAccount;
import com.bigid.repo.UserAccountRepository;
import com.bigid.security.JwtService;
import java.time.LocalDate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
class TestAccounts {

    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;

    TestAccounts(UserAccountRepository users, PasswordEncoder encoder, JwtService jwtService) {
        this.users = users;
        this.encoder = encoder;
        this.jwtService = jwtService;
    }

    String token(String username) {
        return token(username, "USER", "Paris", "France", 48.8566, 2.3522);
    }

    String token(String username, String role, String location, String country, double latitude, double longitude) {
        UserAccount user = users.findByUsername(username).orElseGet(UserAccount::new);
        user.setUsername(username);
        user.setPasswordHash(encoder.encode("password1"));
        user.setEmail(username + "@example.com");
        user.setDateOfBirth(LocalDate.of(1994, 4, 12));
        user.setLocation(location);
        user.setCountry(country);
        user.setLatitude(latitude);
        user.setLongitude(longitude);
        user.setUserType(role);
        user.setEmailVerified(true);
        user.setOnboardingComplete(true);
        users.save(user);
        return jwtService.issue(user);
    }
}
