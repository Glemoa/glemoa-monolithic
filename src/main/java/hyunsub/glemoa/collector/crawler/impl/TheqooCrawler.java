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
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
public class TheqooCrawler extends AbstractCrawler {

    private final String baseUrl = "https://theqoo.net/hot?page=%d";

    @Override
    protected String sourceName() { return "theqoo"; }

    @Override
    protected List<Post> fetchPage(int page) {
        String url = String.format(baseUrl, page);
        try {
            Document doc = Jsoup.connect(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .get();

            Elements postElements = doc.select("table.theqoo_board_table tbody tr:not(.notice):not(.notice_expand)");
            List<Post> posts = new ArrayList<>();

            for (Element postElement : postElements) {
                try {
                    Elements tdElements = postElement.select("td");
                    String sourceIdStr = tdElements.get(0).text().trim();
                    if (sourceIdStr.isEmpty()) continue;
                    Long sourceId;
                    try {
                        sourceId = Long.parseLong(sourceIdStr);
                    } catch (NumberFormatException e) {
                        log.warn("[{}] 게시글 번호 파싱 오류: {}", sourceName(), sourceIdStr);
                        continue;
                    }

                    Element titleElement = tdElements.get(2).selectFirst("a");
                    if (titleElement == null) continue;
                    String title = titleElement.text();
                    String link = "https://theqoo.net" + titleElement.attr("href");

                    int commentCount = Optional.ofNullable(tdElements.get(2).selectFirst("a.replyNum"))
                            .map(Element::text).map(Integer::parseInt).orElse(0);

                    String timeStr = tdElements.get(3).text().trim();
                    LocalDateTime createdAt;
                    try {
                        createdAt = LocalDateTime.of(LocalDate.now(), LocalTime.parse(timeStr, DateTimeFormatter.ofPattern("HH:mm")));
                    } catch (DateTimeParseException e) {
                        MonthDay md = MonthDay.parse(timeStr, DateTimeFormatter.ofPattern("MM.dd"));
                        createdAt = md.atYear(LocalDate.now().getYear()).atStartOfDay();
                    }

                    int viewCount = 0;
                    try {
                        viewCount = Integer.parseInt(tdElements.get(4).text().replaceAll(",", ""));
                    } catch (NumberFormatException e) {
                        log.warn("[{}] 조회수 파싱 오류: {}", sourceName(), tdElements.get(4).text());
                    }

                    posts.add(Post.builder()
                            .sourceId(sourceId).title(title).link(link).author(null)
                            .commentCount(commentCount).viewCount(viewCount).recommendationCount(null)
                            .createdAt(createdAt).source("theqoo").build());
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
