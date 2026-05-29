package hyunsub.glemoa.collector.service;

import hyunsub.glemoa.collector.config.CrawlerProperties;
import hyunsub.glemoa.collector.crawler.ICrawler;
import hyunsub.glemoa.member.service.KeywordService;
import hyunsub.glemoa.member.service.NotificationService;
import hyunsub.glemoa.reader.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Slf4j
@Component
@RequiredArgsConstructor
public class DynamicCrawlerScheduler implements InitializingBean {

    private final TaskScheduler taskScheduler;
    private final CrawlerProperties crawlerProperties;
    private final PostRepository postRepository;
    private final KeywordService keywordService;
    private final NotificationService notificationService;
    private final Map<String, ICrawler> crawlers;

    private final Map<String, ReentrantLock> crawlerLocks = new ConcurrentHashMap<>();

    @Value("${glemoa.batch-size:100}")
    private int batchSize;

    @Override
    public void afterPropertiesSet() {
        log.info("동적 크롤러 스케줄러를 초기화합니다...");
        crawlerProperties.getCrawlers().forEach(config -> {
            if (config.isEnabled()) {
                ICrawler crawler = crawlers.get(config.getName());
                if (crawler != null) {
                    log.info("스케줄링 등록: {} (cron: {})", config.getName(), config.getCron());

                    ReentrantLock individualLock = crawlerLocks.computeIfAbsent(config.getName(), k -> new ReentrantLock());

                    taskScheduler.schedule(
                        new CrawlerJob(crawler, postRepository, keywordService, notificationService,
                                config.getInitialCrawlDays(), batchSize,
                                config.getLookbackMinutes(), config.getRestartCrawlMinutes(), individualLock),
                        new CronTrigger(config.getCron())
                    );
                } else {
                    log.warn("설정된 크롤러 Bean을 찾을 수 없습니다: {}", config.getName());
                }
            } else {
                log.info("비활성화된 크롤러: {}", config.getName());
            }
        });
    }
}
