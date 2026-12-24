package com.bigid.service;

import com.bigid.domain.UserAccount;
import com.bigid.dto.ApiDtos.AvatarUpdateRequest;
import com.bigid.dto.ApiDtos.PasswordChangeRequest;
import com.bigid.dto.ApiDtos.PeoplePoint;
import com.bigid.dto.ApiDtos.ProfileUpdateRequest;
import com.bigid.dto.ApiDtos.UserResponse;
import com.bigid.exception.ApiException;
import com.bigid.repo.UserAccountRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final ProfileService profiles;

    public UserService(UserAccountRepository users, PasswordEncoder passwordEncoder, ProfileService profiles) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.profiles = profiles;
    }

    public UserResponse getByUsername(String username) {
        return profiles.profile(require(username), null);
    }

    @Transactional
    public UserResponse updateProfile(UserAccount current, ProfileUpdateRequest request) {
        current.setEmail(request.email());
        current.setLocation(request.location());
        current.setCountry(request.country());
        current.setLongitude(request.longitude());
        current.setLatitude(request.latitude());
        current.setDateOfBirth(request.dateOfBirth());
        current.setUpdatedAt(Instant.now());
        return profiles.profile(current, current);
    }

    @Transactional
    public void changePassword(UserAccount current, PasswordChangeRequest request) {
        if (!passwordEncoder.matches(request.currentPassword(), current.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        current.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        current.setUpdatedAt(Instant.now());
    }

    @Transactional
    public UserResponse changeAvatar(UserAccount current, AvatarUpdateRequest request) {
        current.setAvatarPath(request.avatarPath());
        current.setUpdatedAt(Instant.now());
        return profiles.profile(current, current);
    }

    @Transactional(readOnly = true)
    public List<PeoplePoint> peopleMap() {
        Map<String, List<UserAccount>> grouped = new LinkedHashMap<>();
        for (UserAccount user : users.findLocatedUsers()) {
            String key = canonicalCity(user.getLocation()) + "|" + user.getCountry().trim().toLowerCase(Locale.ROOT);
            grouped.computeIfAbsent(key, ignored -> new ArrayList<>()).add(user);
        }
        return grouped.values().stream()
                .map(members -> {
                    UserAccount sample = members.stream()
                            .filter(user -> user.getLatitude() != null && user.getLongitude() != null)
                            .findFirst()
                            .orElse(members.getFirst());
                    Double latitude = sample.getLatitude();
                    Double longitude = sample.getLongitude();
                    if (latitude == null || longitude == null) {
                        double[] fallback = fallbackCoords(sample.getLocation(), sample.getCountry());
                        if (fallback != null) {
                            latitude = fallback[0];
                            longitude = fallback[1];
                        }
                    }
                    return new PeoplePoint(
                            displayCity(members),
                            sample.getCountry(),
                            latitude,
                            longitude,
                            members.size(),
                            members.stream().map(UserAccount::getUsername).sorted().limit(8).toList());
                })
                .filter(point -> point.latitude() != null && point.longitude() != null)
                .sorted(Comparator.comparingLong(PeoplePoint::count).reversed())
                .toList();
    }

    private UserAccount require(String username) {
        return users.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private String canonicalCity(String location) {
        String city = location.trim().toLowerCase(Locale.ROOT);
        return "bangalore".equals(city) ? "bengaluru" : city;
    }

    private String displayCity(List<UserAccount> members) {
        boolean bengaluru = members.stream().anyMatch(user -> "bengaluru".equals(canonicalCity(user.getLocation())));
        if (bengaluru) {
            return "Bengaluru";
        }
        return members.getFirst().getLocation().trim();
    }

    private double[] fallbackCoords(String location, String country) {
        if (location == null || country == null) {
            return null;
        }
        String city = canonicalCity(location);
        String nation = country.trim().toLowerCase(Locale.ROOT);
        if ("india".equals(nation) && "bengaluru".equals(city)) {
            return new double[] {12.9716, 77.5946};
        }
        if ("india".equals(nation) && "mumbai".equals(city)) {
            return new double[] {19.0760, 72.8777};
        }
        if ("india".equals(nation) && "durgapur".equals(city)) {
            return new double[] {23.5204, 87.3119};
        }
        if ("france".equals(nation) && "paris".equals(city)) {
            return new double[] {48.8566, 2.3522};
        }
        return null;
    }
}
