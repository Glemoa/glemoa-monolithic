package hyunsub.glemoa.collector.service;

import hyunsub.glemoa.collector.crawler.ICrawler;
import hyunsub.glemoa.member.dto.KeywordResDto;
import hyunsub.glemoa.member.dto.NotificationReqDto;
import hyunsub.glemoa.member.service.KeywordService;
import hyunsub.glemoa.member.service.NotificationService;
import hyunsub.glemoa.reader.domain.Post;
import hyunsub.glemoa.reader.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
public class CrawlerJob implements Runnable {

    private final ICrawler crawler;
    private final PostRepository postRepository;
    private final KeywordService keywordService;
    private final NotificationService notificationService;
    private final int initialCrawlDays;
    private final int batchSize;
    private final int lookBackMinutes;
    private final int restartCrawlMinutes;
    private final ReentrantLock crawlerLock;

    @Override
    @Transactional
    public void run() {
        String source = crawler.getClass().getSimpleName().replace("Crawler", "").toLowerCase();

        if (crawlerLock.tryLock()) {
            log.info("[{}] 락 획득, 크롤링 작업을 시작합니다.", source);
            try {
                LocalDateTime targetDate;

                boolean isInitialCrawl = !postRepository.existsBySource(source);

                if (isInitialCrawl) {
                    targetDate = LocalDateTime.now().minusDays(initialCrawlDays);
                    log.info("[{}] 최초 크롤링을 시작합니다. (지난 {}일)", source, initialCrawlDays);
                } else {
                    LocalDateTime lastPostDate = postRepository.findTopBySourceOrderByCreatedAtDesc(source)
                            .map(Post::getCreatedAt)
                            .orElse(LocalDateTime.now());

                    if (lastPostDate.isBefore(LocalDateTime.now().minusMinutes(lookBackMinutes))) {
                        targetDate = LocalDateTime.now().minusMinutes(restartCrawlMinutes);
                        log.info("[{}] 크롤링 공백 감지. 재시작 크롤링을 시작합니다. (지난 {}분)", source, restartCrawlMinutes);
                    } else {
                        targetDate = LocalDateTime.now().minusMinutes(lookBackMinutes);
                        log.info("[{}] 주기적 크롤링을 시작합니다. (지난 {}분)", source, lookBackMinutes);
                    }
                }

                log.info("[{}] 스케줄링된 작업 실행. (스레드: {})", source, Thread.currentThread().getName());
                List<Post> crawledPosts = crawler.crawl(targetDate);

                if (crawledPosts == null || crawledPosts.isEmpty()) {
                    log.info("[{}] 크롤링 완료. 수집된 게시글이 없습니다.", source);
                    return;
                }

                List<Long> sourceIds = crawledPosts.stream().map(Post::getSourceId).collect(Collectors.toList());
                List<Post> existingPosts = postRepository.findBySourceAndSourceIdIn(source, sourceIds);
                Map<Long, Post> existingPostsMap = existingPosts.stream()
                        .collect(Collectors.toMap(Post::getSourceId, p -> p, (existing, newer) -> existing));

                List<Post> postsToSave = new ArrayList<>();
                List<Post> newPosts = new ArrayList<>();
                int updateCount = 0;

                for (Post crawledPost : crawledPosts) {
                    Post existingPost = existingPostsMap.get(crawledPost.getSourceId());
                    if (existingPost != null) {
                        boolean isUpdated = false;

                        if (!Objects.equals(existingPost.getTitle(), crawledPost.getTitle())) {
                            existingPost.setTitle(crawledPost.getTitle()); isUpdated = true;
                        }
                        if (!Objects.equals(existingPost.getCommentCount(), crawledPost.getCommentCount())) {
                            existingPost.setCommentCount(crawledPost.getCommentCount()); isUpdated = true;
                        }
                        if (!Objects.equals(existingPost.getViewCount(), crawledPost.getViewCount())) {
                            existingPost.setViewCount(crawledPost.getViewCount()); isUpdated = true;
                        }
                        if (!Objects.equals(existingPost.getRecommendationCount(), crawledPost.getRecommendationCount())) {
                            existingPost.setRecommendationCount(crawledPost.getRecommendationCount()); isUpdated = true;
                        }

                        if (isUpdated) {
                            postsToSave.add(existingPost);
                            updateCount++;
                        }
                    } else {
                        postsToSave.add(crawledPost);
                        newPosts.add(crawledPost);
                    }
                }

                if (postsToSave.isEmpty()) {
                    log.info("[{}] 모든 게시글이 최신 상태입니다. 업데이트할 내용이 없습니다.", source);
                    return;
                }

                log.info("[{}] 크롤링 완료. 총 {}개 중 신규 {}개, 업데이트 {}개.",
                        source, crawledPosts.size(), postsToSave.size() - updateCount, updateCount);

                for (int i = 0; i < postsToSave.size(); i += batchSize) {
                    List<Post> batch = postsToSave.subList(i, Math.min(i + batchSize, postsToSave.size()));
                    postRepository.saveAll(batch);
                    log.info("[{}] {}/{} 게시글 MySQL 저장 중...", source,
                            Math.min(i + batchSize, postsToSave.size()), postsToSave.size());
                }

                log.info("[{}] 저장 완료. 신규 {}개 / 업데이트 {}개.",
                        source, postsToSave.size() - updateCount, updateCount);

                // 키워드 알림
                List<KeywordResDto> allKeywords = keywordService.getAllKeywords();
                List<NotificationReqDto> notifications = new ArrayList<>();

                for (Post post : newPosts) {
                    for (KeywordResDto keyword : allKeywords) {
                        if (post.getTitle().contains(keyword.getKeywordName())) {
                            notifications.add(NotificationReqDto.builder()
                                    .keywordId(keyword.getKeywordId())
                                    .memberId(keyword.getMemberId())
                                    .postId(post.getId())
                                    .build());
                        }
                    }
                }

                if (!notifications.isEmpty()) {
                    notificationService.createNotifiaction(notifications);
                    log.info("키워드 알림 {} 건 전송 완료", notifications.size());
                }

            } catch (Exception e) {
                log.error("[{}] 크롤링 작업 중 오류 발생: {}", source, e.getMessage(), e);
            } finally {
                crawlerLock.unlock();
                log.info("[{}] 작업 완료, 락을 해제합니다.", source);
            }
        } else {
            log.info("[{}] 다른 크롤러가 실행 중이므로 작업을 건너뜁니다.", source);
        }
    }
}
