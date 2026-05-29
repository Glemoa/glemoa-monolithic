package hyunsub.glemoa.collector.crawler.impl;

import hyunsub.glemoa.collector.crawler.AbstractCrawler;
import hyunsub.glemoa.reader.domain.Post;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

@Slf4j
@Component
public class FmkoreaCrawler extends AbstractCrawler {

    private static final List<String> USER_AGENTS = List.of(
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:126.0) Gecko/20100101 Firefox/126.0",
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36"
    );
    private static final Random RANDOM = new Random();
    private final String baseUrl = "https://www.fmkorea.com/index.php?mid=best&listStyle=list&page=%d";
    private WebDriver driver;

    @Override
    protected String sourceName() { return "fmkorea"; }

    @Override
    protected void beforeCrawl() {
        System.setProperty("webdriver.chrome.driver", "/usr/local/bin/chromedriver");
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless", "--disable-gpu", "--no-sandbox",
                "--disable-dev-shm-usage", "--remote-allow-origins=*");
        options.addArguments("user-agent=" + USER_AGENTS.get(RANDOM.nextInt(USER_AGENTS.size())));
        driver = new ChromeDriver(options);
    }

    @Override
    protected void afterCrawl() {
        if (driver != null) {
            driver.quit();
            driver = null;
            log.info("[{}] WebDriver 종료", sourceName());
        }
    }

    @Override
    protected List<Post> fetchPage(int page) {
        try {
            String url = String.format(baseUrl, page);
            log.info("[{}] 페이지 방문: {}", sourceName(), url);
            driver.get(url);
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));

            Document doc = Jsoup.parse(driver.getPageSource());
            Elements postElements = doc.select("table.bd_lst tbody tr:not(.notice)");
            List<Post> posts = new ArrayList<>();

            for (Element postElement : postElements) {
                try {
                    String linkHref = postElement.selectFirst("a.hx").attr("href");
                    Long sourceId = Long.parseLong(linkHref.replaceAll(".*document_srl=(\\d+).*", "$1"));
                    String title = postElement.selectFirst("a.hx").text();
                    String link = "https://www.fmkorea.com" + linkHref;
                    String author = postElement.selectFirst("td.author a").text();
                    int recommendationCount = Integer.parseInt(postElement.selectFirst("td.m_no.m_no_voted").text().replaceAll(",", ""));
                    int viewCount = Integer.parseInt(postElement.select("td.m_no").last().text().replaceAll(",", ""));
                    int commentCount = Integer.parseInt(postElement.selectFirst("a.replyNum").text());

                    String timeStr = postElement.selectFirst("td.time").text().trim();
                    LocalDateTime createdAt;
                    if (timeStr.contains(":")) {
                        LocalTime postTime = LocalTime.parse(timeStr, DateTimeFormatter.ofPattern("HH:mm"));
                        LocalDate postDate = postTime.isAfter(LocalTime.now()) ? LocalDate.now().minusDays(1) : LocalDate.now();
                        createdAt = LocalDateTime.of(postDate, postTime);
                    } else {
                        String[] parts = timeStr.split("\\.");
                        int year = Integer.parseInt(parts[0]);
                        if (year < 100) year += 2000;
                        createdAt = LocalDateTime.of(year, Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), 0, 0);
                    }

                    posts.add(Post.builder()
                            .sourceId(sourceId).title(title).link(link).author(author)
                            .commentCount(commentCount).viewCount(viewCount)
                            .recommendationCount(recommendationCount).createdAt(createdAt)
                            .source("fmkorea").build());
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
