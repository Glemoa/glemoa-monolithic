package hyunsub.glemoa.collector.crawler;

import hyunsub.glemoa.reader.domain.Post;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 모든 크롤러의 공통 골격 (Template Method 패턴)
 *
 * 서브클래스는 fetchPage(int page) 하나만 구현하면 됨.
 * 루프 제어, 지연 시간, 빈 결과 중단, 날짜 비교 중단은 여기서 처리.
 */
@Slf4j
public abstract class AbstractCrawler implements ICrawler {

    @Override
    public final List<Post> crawl(LocalDateTime until) {
        List<Post> allPosts = new ArrayList<>();
        int page = 1;

        beforeCrawl();
        try {
            while (true) {
                randomDelay();

                List<Post> pagePosts = fetchPage(page);
                log.info("[{}] {}페이지 크롤링 결과: {}건", sourceName(), page, pagePosts.size());

                if (pagePosts.isEmpty()) {
                    log.info("[{}] 결과 없음 - 크롤링 종료", sourceName());
                    break;
                }

                boolean reachedDateLimit = false;
                for (Post post : pagePosts) {
                    if (post.getCreatedAt().isBefore(until)) {
                        reachedDateLimit = true;
                        break;
                    }
                    allPosts.add(post);
                }

                if (reachedDateLimit) break;
                page++;
            }
        } finally {
            afterCrawl();
        }

        return allPosts;
    }

    /** 페이지 하나를 크롤링해서 Post 목록 반환. 에러 시 빈 리스트 반환. */
    protected abstract List<Post> fetchPage(int page);

    /** 로그에 출력할 크롤러 이름 */
    protected abstract String sourceName();

    /** 크롤 시작 전 훅 (Selenium WebDriver 초기화 등에 사용) */
    protected void beforeCrawl() {}

    /** 크롤 종료 후 훅 (Selenium WebDriver 종료 등에 사용) */
    protected void afterCrawl() {}

    /** 최소 지연 시간 (ms), 서브클래스에서 오버라이드 가능 */
    protected int minDelayMs() { return 1000; }

    /** 최대 지연 시간 (ms), 서브클래스에서 오버라이드 가능 */
    protected int maxDelayMs() { return 3000; }

    private void randomDelay() {
        try {
            int delay = ThreadLocalRandom.current().nextInt(minDelayMs(), maxDelayMs());
            log.info("[{}] 요청 지연: {}s", sourceName(), String.format("%.1f", delay / 1000.0));
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
