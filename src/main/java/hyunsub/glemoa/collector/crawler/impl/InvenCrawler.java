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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
public class InvenCrawler extends AbstractCrawler {

    private final String baseUrl = "https://www.inven.co.kr/board/webzine/2097?my=chu&p=%d";
    private final Pattern articleNoPattern = Pattern.compile("/board/webzine/2097/(\\d+)");

    @Override
    protected String sourceName() { return "inven"; }

    @Override
    protected List<Post> fetchPage(int page) {
        String url = String.format(baseUrl, page);
        try {
            Document doc = Jsoup.connect(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .get();

            Elements postElements = doc.select("table.thumbnail tbody tr:not(.notice)");
            List<Post> posts = new ArrayList<>();

            for (Element postElement : postElements) {
                try {
                    Element subjectLinkElement = postElement.selectFirst("a.subject-link");
                    if (subjectLinkElement == null) continue;

                    String title = subjectLinkElement.text().trim();
                    String link = subjectLinkElement.attr("href");
                    Matcher matcher = articleNoPattern.matcher(link);
                    Long sourceId = null;
                    if (matcher.find()) {
                        sourceId = Long.parseLong(matcher.group(1));
                    } else {
                        log.warn("[{}] 게시글 번호 미발견, 건너뜀. link={}", sourceName(), link);
                        continue;
                    }

                    String author = Optional.ofNullable(postElement.selectFirst("td.user span.layerNickName"))
                            .map(Element::text).orElse("익명");
                    int commentCount = Optional.ofNullable(postElement.selectFirst("span.con-comment"))
                            .map(Element::text).map(s -> s.replaceAll("[^0-9]", ""))
                            .filter(s -> !s.isEmpty()).map(Integer::parseInt).orElse(0);
                    int viewCount = Integer.parseInt(postElement.selectFirst("td.view").text().replaceAll(",", "").trim());
                    int recommendationCount = Integer.parseInt(postElement.selectFirst("td.reco").text().replaceAll(",", "").trim());

                    String timeStr = postElement.selectFirst("td.date").text().trim();
                    LocalDateTime createdAt;
                    if (timeStr.contains(":")) {
                        LocalTime postTime = LocalTime.parse(timeStr, DateTimeFormatter.ofPattern("HH:mm"));
                        LocalDate postDate = postTime.isAfter(LocalTime.now()) ? LocalDate.now().minusDays(1) : LocalDate.now();
                        createdAt = LocalDateTime.of(postDate, postTime);
                    } else {
                        MonthDay md = MonthDay.parse(timeStr, DateTimeFormatter.ofPattern("MM-dd"));
                        LocalDate postDate = md.atYear(LocalDate.now().getYear());
                        if (postDate.isAfter(LocalDate.now())) postDate = postDate.minusYears(1);
                        createdAt = postDate.atStartOfDay();
                    }

                    posts.add(Post.builder()
                            .sourceId(sourceId).title(title).link(link).author(author)
                            .commentCount(commentCount).viewCount(viewCount)
                            .recommendationCount(recommendationCount).createdAt(createdAt)
                            .source("inven").build());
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
