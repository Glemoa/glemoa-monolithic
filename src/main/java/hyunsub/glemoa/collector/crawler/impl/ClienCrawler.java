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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

@Slf4j
@Component
public class ClienCrawler extends AbstractCrawler {

    // URL 파라미터는 0-indexed (page 1 → param 0)
    private final String baseUrl = "https://clien.net/service/board/park?&od=T31&category=0&po=%d";
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final List<String> USER_AGENTS = List.of(
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:126.0) Gecko/20100101 Firefox/126.0",
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36"
    );
    private static final Random RANDOM = new Random();
    private WebDriver driver;

    @Override
    protected String sourceName() { return "clien"; }

    @Override
    protected void beforeCrawl() {
        System.setProperty("webdriver.chrome.driver", "/usr/local/bin/chromedriver");
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless", "--disable-gpu", "--no-sandbox",
                "--disable-dev-shm-usage", "--remote-allow-origins=*");
        options.addArguments("user-agent=" + USER_AGENTS.get(RANDOM.nextInt(USER_AGENTS.size())));
        driver = new ChromeDriver(options);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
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
            String url = String.format(baseUrl, page - 1);
            log.info("[{}] 페이지 방문: {}", sourceName(), url);
            driver.get(url);

            Document doc = Jsoup.parse(driver.getPageSource());
            Elements postElements = doc.select("div.list_item.symph_row[data-role=list-row]");
            List<Post> posts = new ArrayList<>();

            for (Element postElement : postElements) {
                try {
                    Long sourceId = Long.parseLong(postElement.attr("data-board-sn"));
                    Element titleElement = postElement.selectFirst("a.list_subject");
                    String title = titleElement.selectFirst("span.subject_fixed").text();
                    String link = "https://clien.net" + titleElement.attr("href");
                    String author = Optional.ofNullable(postElement.selectFirst("span.nickname > span"))
                            .map(Element::text).orElse(null);

                    int commentCount = Optional.ofNullable(postElement.selectFirst("a.list_reply > span.rSymph05"))
                            .map(Element::text).map(Integer::parseInt).orElse(0);

                    String viewCountStr = postElement.selectFirst("span.hit").text().replaceAll(",", "");
                    int viewCount;
                    if (viewCountStr.endsWith("k")) {
                        viewCount = (int)(Double.parseDouble(viewCountStr.replace("k", "").trim()) * 1000);
                    } else {
                        viewCount = Integer.parseInt(viewCountStr);
                    }

                    int recommendationCount = Optional.ofNullable(postElement.selectFirst("div.list_symph > span"))
                            .map(Element::text).map(s -> s.replaceAll("[^0-9]", ""))
                            .filter(s -> !s.isEmpty()).map(Integer::parseInt).orElse(0);

                    String dateString = postElement.selectFirst("span.time.popover > span.timestamp").text();
                    LocalDateTime createdAt = LocalDateTime.parse(dateString, formatter);

                    posts.add(Post.builder()
                            .sourceId(sourceId).title(title).link(link).author(author)
                            .commentCount(commentCount).viewCount(viewCount)
                            .recommendationCount(recommendationCount).createdAt(createdAt)
                            .source("clien").build());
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
