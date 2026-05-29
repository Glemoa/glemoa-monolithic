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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
public class RuliwebCrawler extends AbstractCrawler {

    private final String baseUrl = "https://bbs.ruliweb.com/best/humor_only/now?orderby=regdate&custom_list=best_100&page=%d&m=humor_only&t=now";
    private final Pattern boardAndNoPattern = Pattern.compile("/(best|market)/board/(\\d+)/read/(\\d+)");

    @Override
    protected String sourceName() { return "ruliweb"; }

    @Override
    protected List<Post> fetchPage(int page) {
        String url = String.format(baseUrl, page);
        try {
            Document doc = Jsoup.connect(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .get();

            // "결과값이 없습니다." 메시지 감지 → 빈 리스트 반환 (AbstractCrawler가 종료 처리)
            if (doc.selectFirst("p.empty_result") != null) {
                log.info("[{}] '결과값이 없습니다.' 감지 - 크롤링 종료", sourceName());
                return Collections.emptyList();
            }

            Elements postElements = doc.select("table.board_list_table tbody tr.table_body");
            List<Post> posts = new ArrayList<>();

            for (Element postElement : postElements) {
                if (postElement.hasClass("best_top_row")) continue;
                try {
                    Element subjectLinkElement = postElement.selectFirst("a.subject_link");
                    if (subjectLinkElement == null) continue;

                    String title = subjectLinkElement.select(".text_over").text();
                    String link = "https://bbs.ruliweb.com" + subjectLinkElement.attr("href");
                    Matcher matcher = boardAndNoPattern.matcher(link);
                    Long sourceId = null;
                    if (matcher.find()) {
                        sourceId = Long.parseLong(matcher.group(3));
                    } else {
                        log.warn("[{}] 게시글 번호 미발견, 건너뜀. link={}", sourceName(), link);
                        continue;
                    }

                    String author = postElement.selectFirst("td.writer").text().trim();
                    int recommendationCount = Integer.parseInt(postElement.selectFirst("td.recomd").text().trim());
                    int viewCount = Integer.parseInt(postElement.selectFirst("td.hit").text().trim());
                    int commentCount = Optional.ofNullable(postElement.selectFirst("span.num_reply"))
                            .map(Element::text).map(s -> s.replaceAll("[^0-9]", ""))
                            .filter(s -> !s.isEmpty()).map(Integer::parseInt).orElse(0);

                    String timeStr = postElement.selectFirst("td.time").text().trim();
                    LocalDateTime createdAt;
                    if (timeStr.contains(":")) {
                        LocalTime postTime = LocalTime.parse(timeStr, DateTimeFormatter.ofPattern("HH:mm"));
                        LocalDateTime postDateTime = LocalDateTime.of(LocalDate.now(), postTime);
                        createdAt = postDateTime.isAfter(LocalDateTime.now()) ? postDateTime.minusDays(1) : postDateTime;
                    } else {
                        createdAt = LocalDate.parse(timeStr, DateTimeFormatter.ofPattern("yy.MM.dd")).atStartOfDay();
                    }

                    posts.add(Post.builder()
                            .sourceId(sourceId).title(title).link(link).author(author)
                            .commentCount(commentCount).viewCount(viewCount)
                            .recommendationCount(recommendationCount).createdAt(createdAt)
                            .source("ruliweb").build());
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
