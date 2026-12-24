package com.bigid.repo;

import com.bigid.domain.FollowedCity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FollowedCityRepository extends JpaRepository<FollowedCity, FollowedCity.Key> {
    List<FollowedCity> findByUserIdOrderByLocationAsc(Long userId);
    boolean existsByUserIdAndLocationIgnoreCaseAndCountryIgnoreCase(Long userId, String location, String country);
    void deleteByUserIdAndLocationIgnoreCaseAndCountryIgnoreCase(Long userId, String location, String country);
}
