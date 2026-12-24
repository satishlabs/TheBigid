package com.bigid.security;

import com.bigid.domain.UserAccount;
import com.bigid.exception.ApiException;
import com.bigid.repo.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {

    private final UserAccountRepository users;

    public CurrentUser(UserAccountRepository users) {
        this.users = users;
    }

    public UserAccount require() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        Number uid = jwt.getClaim("uid");
        if (uid != null) {
            return users.findById(uid.longValue())
                    .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Unknown user"));
        }
        return users.findByUsername(jwt.getSubject())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Unknown user"));
    }

    public UserAccount optional() {
        try {
            return require();
        } catch (ApiException ex) {
            return null;
        }
    }
}
