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
import java.time.MonthDay;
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
public class EtolandCrawler extends AbstractCrawler {

    private final String baseUrl = "https://etoland.co.kr/bbs/hit.php?limit=50&page=%d";
    private final Pattern sourceIdPattern = Pattern.compile("bn_id=(\\d+)");

    @Override
    protected String sourceName() { return "Etoland"; }

    @Override
    protected List<Post> fetchPage(int page) {
        String url = String.format(baseUrl, page);
        try {
            Document doc = Jsoup.connect(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .get();

            Elements postElements = doc.select("ul#hit_list li.hit_item:not(.ad_list):not(.power_link-list)");
            List<Post> posts = new ArrayList<>();

            for (Element postElement : postElements) {
                try {
                    if (postElement.hasClass("ad_list")) continue;

                    Element contentLink = postElement.selectFirst("a.content_link");
                    if (contentLink == null) continue;

                    String link = "https://etoland.co.kr" + contentLink.attr("href");
                    Matcher matcher = sourceIdPattern.matcher(link);
                    Long sourceId = null;
                    if (matcher.find()) {
                        sourceId = Long.parseLong(matcher.group(1));
                    } else {
                        log.warn("[{}] 게시글 번호(bn_id) 미발견, 건너뜀. link={}", sourceName(), link);
                        continue;
                    }

                    String title = Optional.ofNullable(contentLink.selectFirst("p.subject"))
                            .map(Element::text).map(String::trim).orElse(null);
                    String author = Optional.ofNullable(postElement.selectFirst("span.nick"))
                            .map(Element::text).map(String::trim).orElse(null);
                    int commentCount = Optional.ofNullable(postElement.selectFirst("span.comment_cnt"))
                            .map(Element::text).map(s -> s.replaceAll("[^0-9]", ""))
                            .filter(s -> !s.isEmpty()).map(Integer::parseInt).orElse(0);
                    int viewCount = Integer.parseInt(postElement.selectFirst("span.hit").text().replaceAll("[^0-9]", ""));
                    int recommendationCount = Integer.parseInt(postElement.selectFirst("span.good").text().replaceAll("[^0-9]", ""));

                    String timeStr = postElement.selectFirst("span.datetime").text().trim();
                    LocalDateTime createdAt = LocalDateTime.now();
                    if (timeStr.equals("방금")) {
                        createdAt = LocalDateTime.now();
                    } else if (timeStr.endsWith("분전")) {
                        createdAt = createdAt.minusMinutes(Integer.parseInt(timeStr.replaceAll("[^0-9]", "")));
                    } else if (timeStr.endsWith("시간전")) {
                        createdAt = createdAt.minusHours(Integer.parseInt(timeStr.replaceAll("[^0-9]", "")));
                    } else if (timeStr.endsWith("일전")) {
                        createdAt = createdAt.minusDays(Integer.parseInt(timeStr.replaceAll("[^0-9]", "")));
                    } else {
                        try {
                            createdAt = LocalDateTime.parse(timeStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
                        } catch (DateTimeParseException e1) {
                            try {
                                MonthDay md = MonthDay.parse(timeStr, DateTimeFormatter.ofPattern("MM-dd"));
                                createdAt = md.atYear(LocalDate.now().getYear()).atStartOfDay();
                            } catch (DateTimeParseException e2) {
                                log.warn("[{}] 알 수 없는 날짜 형식: {}", sourceName(), timeStr);
                            }
                        }
                    }

                    posts.add(Post.builder()
                            .sourceId(sourceId).title(title).link(link).author(author)
                            .commentCount(commentCount).viewCount(viewCount)
                            .recommendationCount(recommendationCount).createdAt(createdAt)
                            .source("Etoland").build());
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
