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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
public class BobaedreamCrawler extends AbstractCrawler {

    private final String baseUrl = "https://www.bobaedream.co.kr/board/bulletin/list.php?code=best&s_cate=&maker_no=&model_no=&or_gu=10&or_se=desc&s_selday=&pagescale=70&info3=&noticeShow=&s_select=Subject&s_key=&level_no=&bestCode=&bestDays=&bestbbs=&vdate=&type=list&page=%d";
    private final Pattern sourceIdPattern = Pattern.compile("No=(\\d+)");

    @Override
    protected String sourceName() { return "bobaedream"; }

    @Override
    protected List<Post> fetchPage(int page) {
        String url = String.format(baseUrl, page);
        try {
            Document doc = Jsoup.connect(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .get();

            Elements postElements = doc.select("table#boardlist tbody tr[itemscope]");
            List<Post> posts = new ArrayList<>();

            for (Element postElement : postElements) {
                try {
                    Element titleElement = postElement.selectFirst("a.bsubject");
                    if (titleElement == null) continue;

                    String link = "https://www.bobaedream.co.kr" + titleElement.attr("href");
                    String title = titleElement.text();
                    Matcher matcher = sourceIdPattern.matcher(link);
                    Long sourceId = null;
                    if (matcher.find()) {
                        sourceId = Long.parseLong(matcher.group(1));
                    } else {
                        log.warn("[{}] 게시글 번호(No) 미발견, 건너뜀. link={}", sourceName(), link);
                        continue;
                    }

                    String author = Optional.ofNullable(postElement.selectFirst("span.author"))
                            .map(Element::text).orElse(null);
                    int commentCount = Optional.ofNullable(postElement.selectFirst("strong.totreply"))
                            .map(Element::text).map(Integer::parseInt).orElse(0);
                    int viewCount = 0;
                    try {
                        viewCount = Integer.parseInt(postElement.selectFirst("td.count").text().replaceAll(",", ""));
                    } catch (NumberFormatException ignored) {}
                    int recommendationCount = Integer.parseInt(
                            postElement.selectFirst("td.recomm font").text().replaceAll(",", ""));

                    String timeStr = postElement.selectFirst("td.date").text().trim();
                    LocalDateTime createdAt;
                    try {
                        createdAt = LocalDateTime.of(LocalDate.now(), LocalTime.parse(timeStr, DateTimeFormatter.ofPattern("HH:mm")));
                    } catch (DateTimeParseException e1) {
                        try {
                            createdAt = LocalDate.parse(timeStr, DateTimeFormatter.ofPattern("yy.MM.dd")).atStartOfDay();
                        } catch (DateTimeParseException e2) {
                            MonthDay md = MonthDay.parse(timeStr, DateTimeFormatter.ofPattern("MM/dd"));
                            createdAt = md.atYear(LocalDate.now().getYear()).atStartOfDay();
                        }
                    }

                    posts.add(Post.builder()
                            .sourceId(sourceId).title(title).link(link).author(author)
                            .commentCount(commentCount).viewCount(viewCount)
                            .recommendationCount(recommendationCount).createdAt(createdAt)
                            .source("bobaedream").build());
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
