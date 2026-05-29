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
public class MlbparkCrawler extends AbstractCrawler {

    // URL 파라미터: 1, 31, 61 ... (30개씩)
    private final String baseUrl = "https://mlbpark.donga.com/mp/honor.php?p=%d&b=bullpen&h=burning&ranking=real&m=list&query=&select=&subquery=&subselect=&user=";
    private final Pattern articleIdPattern = Pattern.compile("id=(\\d+)");

    @Override
    protected String sourceName() { return "mlbpark"; }

    @Override
    protected List<Post> fetchPage(int page) {
        String url = String.format(baseUrl, (page - 1) * 30 + 1);
        try {
            Document doc = Jsoup.connect(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .get();

            Elements postElements = doc.select("div.gather_wrap ul.gather_list li.items");
            List<Post> posts = new ArrayList<>();

            for (Element postElement : postElements) {
                try {
                    Element titleElement = postElement.selectFirst("div.title a");
                    if (titleElement == null) continue;

                    String title = titleElement.text().trim();
                    String link = titleElement.attr("href");
                    Matcher matcher = articleIdPattern.matcher(link);
                    Long sourceId = null;
                    if (matcher.find()) {
                        sourceId = Long.parseLong(matcher.group(1));
                    } else {
                        log.warn("[{}] 게시글 ID 미발견, 건너뜀. link={}", sourceName(), link);
                        continue;
                    }

                    String author = Optional.ofNullable(postElement.selectFirst("div.info span.user_name"))
                            .map(Element::text).orElse("익명");
                    String commentCountStr = Optional.ofNullable(postElement.selectFirst("span.replycont"))
                            .map(Element::text).orElse("[0]").replaceAll("[^0-9]", "");
                    int commentCount = commentCountStr.isEmpty() ? 0 : Integer.parseInt(commentCountStr);

                    String timeStr = Optional.ofNullable(postElement.selectFirst("div.info span.date"))
                            .map(Element::text).orElse("");
                    LocalDateTime createdAt;
                    if (timeStr.matches("\\d{2}:\\d{2}:\\d{2}")) {
                        createdAt = LocalDateTime.of(LocalDate.now(), LocalTime.parse(timeStr));
                    } else if (timeStr.matches("\\d{4}-\\d{2}-\\d{2}")) {
                        createdAt = LocalDate.parse(timeStr, DateTimeFormatter.ofPattern("yyyy-MM-dd")).atStartOfDay();
                    } else {
                        log.warn("[{}] 날짜 형식 파싱 불가, 현재 시간 사용: {}", sourceName(), timeStr);
                        createdAt = LocalDateTime.now();
                    }

                    posts.add(Post.builder()
                            .sourceId(sourceId).title(title).link(link).author(author)
                            .commentCount(commentCount).viewCount(null).recommendationCount(null)
                            .createdAt(createdAt).source("mlbpark").build());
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
