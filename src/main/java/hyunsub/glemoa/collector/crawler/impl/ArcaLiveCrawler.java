package hyunsub.glemoa.collector.crawler.impl;

import hyunsub.glemoa.collector.crawler.AbstractCrawler;
import hyunsub.glemoa.reader.domain.Post;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
public class ArcaLiveCrawler extends AbstractCrawler {

    private final String baseUrl = "https://arca.live/b/live?p=%d";
    private final Pattern articleNoPattern = Pattern.compile("/b/live/(\\d+)");
    private WebDriver driver;

    @Override
    protected String sourceName() { return "arcalive"; }

    @Override
    protected void beforeCrawl() {
        System.setProperty("webdriver.chrome.driver", "/usr/local/bin/chromedriver");
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless", "--disable-gpu", "--no-sandbox",
                "--disable-dev-shm-usage", "--remote-allow-origins=*");
        options.addArguments("user-agent=live.arca.android/1.0.0");
        driver = new ChromeDriver(options);
    }

    @Override
    protected void afterCrawl() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }

    @Override
    protected List<Post> fetchPage(int page) {
        try {
            driver.get(String.format(baseUrl, page));
            List<WebElement> postElements = driver.findElements(By.cssSelector("div.vrow.hybrid:not(.notice)"));
            List<Post> posts = new ArrayList<>();

            for (WebElement postElement : postElements) {
                try {
                    WebElement titleElement = postElement.findElement(By.cssSelector("a.title.hybrid-title"));
                    String title = titleElement.getText().trim();
                    String link = titleElement.getAttribute("href");
                    Matcher matcher = articleNoPattern.matcher(link);
                    Long sourceId = null;
                    if (matcher.find()) {
                        sourceId = Long.parseLong(matcher.group(1));
                    } else {
                        log.warn("[{}] 게시글 번호 미발견, 건너뜀. link={}", sourceName(), link);
                        continue;
                    }

                    String author;
                    try {
                        author = postElement.findElement(By.cssSelector("span.vcol.col-author span.user-info span[data-filter]")).getText();
                    } catch (Exception e) {
                        author = "익명";
                    }

                    int commentCount = 0;
                    try {
                        String s = postElement.findElement(By.cssSelector("span.comment-count")).getText().replaceAll("[^0-9]", "");
                        if (!s.isEmpty()) commentCount = Integer.parseInt(s);
                    } catch (Exception ignored) {}

                    int viewCount = 0;
                    try {
                        viewCount = Integer.parseInt(postElement.findElement(By.cssSelector("span.vcol.col-view")).getText().trim().replaceAll(",", ""));
                    } catch (NumberFormatException e) {
                        log.warn("[{}] 조회수 파싱 오류", sourceName());
                    }

                    int recommendationCount = 0;
                    try {
                        recommendationCount = Integer.parseInt(postElement.findElement(By.cssSelector("span.vcol.col-rate")).getText().trim().replaceAll(",", ""));
                    } catch (NumberFormatException e) {
                        log.warn("[{}] 추천수 파싱 오류", sourceName());
                    }

                    LocalDateTime createdAt;
                    String timeStr = postElement.findElement(By.cssSelector("span.vcol.col-time")).getText().trim();
                    if (timeStr.contains("시간전")) {
                        createdAt = LocalDateTime.now().minusHours(Integer.parseInt(timeStr.replaceAll("[^0-9]", "")));
                    } else if (timeStr.contains("분전")) {
                        createdAt = LocalDateTime.now().minusMinutes(Integer.parseInt(timeStr.replaceAll("[^0-9]", "")));
                    } else {
                        String dateTimeAttr = postElement.findElement(By.cssSelector("time[datetime]")).getAttribute("datetime");
                        createdAt = ZonedDateTime.parse(dateTimeAttr).toLocalDateTime();
                    }

                    posts.add(Post.builder()
                            .sourceId(sourceId).title(title).link(link).author(author)
                            .commentCount(commentCount).viewCount(viewCount)
                            .recommendationCount(recommendationCount).createdAt(createdAt)
                            .source("arcalive").build());
                } catch (Exception e) {
                    log.warn("[{}] 개별 게시글 파싱 오류: {}", sourceName(), e.getMessage());
                }
            }
            return posts;
        } catch (Exception e) {
            log.warn("[{}] 페이지 요청 오류: {}", sourceName(), e.getMessage());
            return Collections.emptyList();
        }
    }
}
