package hyunsub.glemoa.collector.crawler.impl;

import hyunsub.glemoa.collector.crawler.AbstractCrawler;
import hyunsub.glemoa.reader.domain.Post;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
public class PpomppuCrawler extends AbstractCrawler {

    private final String baseUrl = "https://ppomppu.co.kr/hot.php?id=freeboard&page=%d&category=999&page_num=1";
    private final Pattern noPattern = Pattern.compile("no=(\\d+)");

    @Override
    protected String sourceName() { return "ppomppu"; }

    @Override
    protected List<Post> fetchPage(int page) {
        String url = String.format(baseUrl, page);
        try {
            Document doc = Jsoup.connect(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .get();

            Elements postElements = doc.select("tr.baseList:not(.title_bg):not(.title_bg_03)");
            List<Post> posts = new ArrayList<>();

            for (Element postElement : postElements) {
                try {
                    if (postElement.selectFirst("#ad-icon") != null) continue;

                    Elements titleElements = postElement.select("a.baseList-title");
                    if (titleElements.size() < 2) continue;

                    String title = titleElements.get(1).text();
                    String link = titleElements.attr("href");
                    Matcher matcher = noPattern.matcher(link);
                    Long sourceId = null;
                    if (matcher.find()) {
                        sourceId = Long.parseLong(matcher.group(1));
                    } else {
                        log.warn("[{}] 게시글 번호(no) 미발견, 건너뜀. link={}", sourceName(), link);
                        continue;
                    }

                    int commentCount = Optional.ofNullable(postElement.selectFirst("span.list_comment2"))
                            .map(Element::text).map(s -> s.replaceAll("[^0-9]", ""))
                            .filter(s -> !s.isEmpty()).map(Integer::parseInt).orElse(0);
                    String author = postElement.selectFirst("div.list_name").text();
                    int recommendationCount = Integer.parseInt(postElement.select("td.baseList-space.board_date").get(1).text().split(" ")[0]);
                    int viewCount = Integer.parseInt(postElement.select("td.baseList-space.board_date").get(2).text().replaceAll(",", ""));

                    String timeStr = postElement.select("td.baseList-space.board_date").get(0).text().trim();
                    LocalDateTime createdAt;
                    try {
                        createdAt = LocalDate.parse(timeStr, DateTimeFormatter.ofPattern("yy/MM/dd")).atStartOfDay();
                    } catch (DateTimeParseException e) {
                        createdAt = LocalDateTime.of(LocalDate.now(), LocalTime.parse(timeStr, DateTimeFormatter.ofPattern("HH:mm:ss")));
                    }

                    posts.add(Post.builder()
                            .sourceId(sourceId).title(title)
                            .link("https://www.ppomppu.co.kr" + link).author(author)
                            .commentCount(commentCount).viewCount(viewCount)
                            .recommendationCount(recommendationCount).createdAt(createdAt)
                            .source("ppomppu").build());
                } catch (Exception e) {
                    log.warn("[{}] 개별 게시글 파싱 오류: {}", sourceName(), e.getMessage());
                }
            }
            return posts;
        } catch (IOException e) {
            log.warn("[{}] 페이지 요청 오류: {}", sourceName(), e.getMessage());
            return Collections.emptyList();
        }
    }
}
