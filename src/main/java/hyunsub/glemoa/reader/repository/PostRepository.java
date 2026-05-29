package hyunsub.glemoa.reader.repository;

import hyunsub.glemoa.reader.domain.Post;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {
    @Query("SELECT p FROM Post p WHERE p.source = :source ORDER BY p.createdAt DESC")
    List<Post> findBySourceWithLimit(@Param("source") String source, Pageable pageable);

    @Query(
            value = "SELECT p.* " +
                    "FROM (" +
                    "SELECT id FROM post " +
                    "WHERE source = :source " +
                    "ORDER BY created_at DESC, source_id DESC " +
                    "LIMIT :limit OFFSET :offset" +
                    ") t LEFT JOIN post p ON t.id = p.id",
            nativeQuery = true
    )
    List<Post> findRecentPagePostsPaginated(
            @Param("source") String source,
            @Param("offset") Long offset,
            @Param("limit") Long limit);

    @Query("SELECT p FROM Post p WHERE p.source = :source AND p.createdAt >= :startOfDay ORDER BY p.recommendationCount DESC")
    List<Post> findTodayRecommendedPosts(@Param("source") String source, @Param("startOfDay") LocalDateTime startOfDay, Pageable pageable);

    @Query(
            value = "SELECT p.* " +
                    "FROM (" +
                    "SELECT id FROM post " +
                    "WHERE source = :source AND created_at >= :startOfDay " + // 필터링 조건 추가
                    "ORDER BY recommendation_count DESC, id DESC " + // 정렬 기준 변경 및 2차 정렬 추가
                    "LIMIT :limit OFFSET :offset" +
                    ") t LEFT JOIN post p ON t.id = p.id",
            nativeQuery = true
    )
    List<Post> findTodayRecommendedPostsPaginated(
            @Param("source") String source,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("offset") Long offset,
            @Param("limit") Long limit);

    @Query("SELECT p FROM Post p WHERE p.source = :source AND p.createdAt >= :startOfDay ORDER BY p.viewCount DESC")
    List<Post> findTodayViewCountPosts(@Param("source") String source, @Param("startOfDay") LocalDateTime startOfDay, Pageable pageable);

    @Query(
            value = "SELECT p.* " +
                    "FROM (" +
                    "SELECT id FROM post " +
                    "WHERE source = :source AND created_at >= :startOfDay " + // 필터링 조건 추가
                    "ORDER BY view_count DESC, id DESC " + // 정렬 기준 변경 및 2차 정렬 추가
                    "LIMIT :limit OFFSET :offset" +
                    ") t LEFT JOIN post p ON t.id = p.id",
            nativeQuery = true
    )
    List<Post> findTodayViewCountPostsPaginated(
            @Param("source") String source,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("offset") Long offset,
            @Param("limit") Long limit);

    @Query(
            value = "SELECT p.* FROM (" +
                    "SELECT id FROM post " +
                    "WHERE (:source IS NULL OR source = :source) " +
                    "AND MATCH(title) AGAINST(:keyword IN BOOLEAN MODE) " +
                    "ORDER BY created_at DESC, id DESC " +
                    "LIMIT :limit OFFSET :offset" +
                    ") t LEFT JOIN post p ON t.id = p.id",
            nativeQuery = true
    )
    List<Post> searchPostsPaginated(
            @Param("keyword") String keyword,
            @Param("source") String source,
            @Param("offset") Long offset,
            @Param("limit") Long limit);

    @Query(
            value = "SELECT p.* FROM (" +
                    "SELECT id FROM post " +
                    "WHERE (:source IS NULL OR source = :source) " +
                    "AND created_at >= :startOfDay " +
                    "AND MATCH(title) AGAINST(:keyword IN BOOLEAN MODE) " +
                    "ORDER BY recommendation_count DESC " +
                    "LIMIT :limit OFFSET :offset" +
                    ") t LEFT JOIN post p ON t.id = p.id",
            nativeQuery = true
    )
    List<Post> searchTodayRecommendedPostsPaginated(
            @Param("keyword") String keyword,
            @Param("source") String source,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("offset") Long offset,
            @Param("limit") Long limit);

    @Query(
            value = "SELECT p.* FROM (" +
                    "SELECT id FROM post " +
                    "WHERE (:source IS NULL OR source = :source) " +
                    "AND created_at >= :startOfDay " +
                    "AND MATCH(title) AGAINST(:keyword IN BOOLEAN MODE) " +
                    "ORDER BY view_count DESC " +
                    "LIMIT :limit OFFSET :offset" +
                    ") t LEFT JOIN post p ON t.id = p.id",
            nativeQuery = true
    )
    List<Post> searchTodayViewCountPostsPaginated(
            @Param("keyword") String keyword,
            @Param("source") String source,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("offset") Long offset,
            @Param("limit") Long limit);

    @Query(
            value = "SELECT COUNT(*) FROM (" +
                    "SELECT id FROM post WHERE (:source IS NULL OR source = :source) LIMIT :limit" +
                    ") t",
            nativeQuery = true
    )
    Long count(
            @Param("source") String source,
            @Param("limit") Long limit);

    @Query(
            value = "SELECT COUNT(*) FROM (" +
                    "SELECT id FROM post WHERE (:source IS NULL OR source = :source) AND created_at >= :startOfDay LIMIT :limit" +
                    ") t",
            nativeQuery = true
    )
    Long count(
            @Param("source") String source,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("limit") Long limit);

    @Query(
            value = "SELECT COUNT(*) FROM (" +
                    "SELECT id FROM post WHERE (:source IS NULL OR source = :source) AND MATCH(title) AGAINST(:keyword IN BOOLEAN MODE) LIMIT :limit" +
                    ") t",
            nativeQuery = true
    )
    Long searchPostCount(
            @Param("source") String source,
            @Param("keyword") String keyword,
            @Param("limit") Long limit);

    @Query(
            value = "SELECT COUNT(*) FROM (" +
                    "SELECT id FROM post WHERE (:source IS NULL OR source = :source) AND created_at >= :startOfDay AND MATCH(title) AGAINST(:keyword IN BOOLEAN MODE) LIMIT :limit" +
                    ") t",
            nativeQuery = true
    )
    Long searchPostCount(
            @Param("source") String source,
            @Param("keyword") String keyword,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("limit") Long limit);

    // collector 크롤러에서 사용하는 메서드
    Optional<Post> findTopBySourceOrderByCreatedAtDesc(String source);
    List<Post> findBySourceAndLinkIn(String source, List<String> links);
    List<Post> findBySourceAndSourceIdIn(String source, List<Long> sourceId);
    boolean existsBySource(String source);
}
