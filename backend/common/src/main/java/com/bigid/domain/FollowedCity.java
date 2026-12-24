package com.bigid.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "followed_cities")
@IdClass(FollowedCity.Key.class)
public class FollowedCity {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Id
    private String location;

    @Id
    private String country;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public static class Key implements Serializable {
        private Long userId;
        private String location;
        private String country;

        public Key() {}

        public Key(Long userId, String location, String country) {
            this.userId = userId;
            this.location = location;
            this.country = country;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Key key)) return false;
            return Objects.equals(userId, key.userId)
                    && Objects.equals(location, key.location)
                    && Objects.equals(country, key.country);
        }

        @Override
        public int hashCode() {
            return Objects.hash(userId, location, country);
        }
    }
}
