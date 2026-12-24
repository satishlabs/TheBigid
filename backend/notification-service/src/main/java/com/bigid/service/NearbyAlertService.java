package com.bigid.service;

import com.bigid.domain.Post;
import com.bigid.domain.UserAccount;
import com.bigid.repo.PostRepository;
import com.bigid.repo.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NearbyAlertService {

    private final UserAccountRepository users;
    private final PostRepository posts;
    private final NotificationService notifications;
    private final LiveUpdateService live;

    public NearbyAlertService(
            UserAccountRepository users,
            PostRepository posts,
            NotificationService notifications,
            LiveUpdateService live) {
        this.users = users;
        this.posts = posts;
        this.notifications = notifications;
        this.live = live;
    }

    @Transactional
    public void onPostCreated(Long postId, Long actorId) {
        Post post = posts.findById(postId).orElse(null);
        if (post == null || post.getLatitude() == null || post.getLongitude() == null) {
            return;
        }
        live.broadcast("POST", post.getTitle() == null ? "New ID nearby" : post.getTitle(), postId);
        for (UserAccount user : users.findLocatedUsers()) {
            if (!user.isNearbyAlerts() || user.getId().equals(actorId) || user.getLatitude() == null || user.getLongitude() == null) {
                continue;
            }
            if (distanceKm(user.getLatitude(), user.getLongitude(), post.getLatitude(), post.getLongitude()) <= user.getNearbyRadiusKm()) {
                notifications.notify(user.getId(), actorId, postId, "NEARBY", "New ID near you: " + post.getTitle());
            }
        }
    }

    private double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double earth = 6371;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return earth * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
