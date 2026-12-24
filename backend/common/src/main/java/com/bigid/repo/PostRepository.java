package com.bigid.repo;

import com.bigid.domain.Post;
import com.bigid.domain.PostCategory;
import com.bigid.domain.PostType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, Long> {

    @Query("""
            select p from Post p
            where (:typesEmpty = true or p.type in :types)
              and (:categoriesEmpty = true or p.category in :categories)
              and (:includeNsfw = true or p.nsfw = false)
              and p.hidden = false
              and (p.privatePost = false or (:viewerId is not null and p.createdBy.id = :viewerId))
              and (:toFromOnly = false or p.toField is not null or p.fromField is not null)
              and (
                    :q is null or :q = '' or
                    lower(coalesce(p.title, '')) like lower(concat('%', :q, '%')) or
                    lower(coalesce(p.body, '')) like lower(concat('%', :q, '%')) or
                    lower(coalesce(p.location, '')) like lower(concat('%', :q, '%')) or
                    lower(coalesce(p.country, '')) like lower(concat('%', :q, '%')) or
                    lower(coalesce(p.toField, '')) like lower(concat('%', :q, '%')) or
                    lower(coalesce(p.fromField, '')) like lower(concat('%', :q, '%')) or
                    lower(p.createdBy.username) like lower(concat('%', :q, '%'))
                  )
            """)
    Page<Post> search(
            @Param("types") Collection<PostType> types,
            @Param("typesEmpty") boolean typesEmpty,
            @Param("categories") Collection<PostCategory> categories,
            @Param("categoriesEmpty") boolean categoriesEmpty,
            @Param("includeNsfw") boolean includeNsfw,
            @Param("toFromOnly") boolean toFromOnly,
            @Param("q") String q,
            @Param("viewerId") Long viewerId,
            Pageable pageable);

    Page<Post> findByCreatedById(Long userId, Pageable pageable);

    long countByCreatedById(Long userId);

    List<Post> findByEventDateBetween(java.time.Instant from, java.time.Instant to);

    @Query("select p from Post p where p.longitude is not null and p.latitude is not null and p.hidden = false and p.privatePost = false")
    List<Post> findMappedPosts();
}
