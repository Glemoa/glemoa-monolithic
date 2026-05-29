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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
public class HumorunivCrawler extends AbstractCrawler {

    // URL 파라미터는 0-indexed (page 1 → param 0)
    private final String baseUrl = "https://web.humoruniv.com/board/humor/list.html?table=pds&pg=%d";

    @Override
    protected String sourceName() { return "humoruniv"; }

    @Override
    protected List<Post> fetchPage(int page) {
        String url = String.format(baseUrl, page - 1);
        try {
            Document doc = Jsoup.connect(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .get();

            Elements postElements = doc.select("table#post_list tbody tr[id^=li_chk_pds-]");
            List<Post> posts = new ArrayList<>();

            for (Element postElement : postElements) {
                try {
                    Long sourceId = Long.parseLong(postElement.attr("id").replace("li_chk_pds-", ""));

                    Element titleElement = postElement.selectFirst("a.li, a.brn1");
                    if (titleElement == null) continue;

                    String title = Optional.ofNullable(titleElement.selectFirst("span"))
                            .map(Element::text).map(String::trim).orElse(null);
                    String link = "https://web.humoruniv.com/board/humor/" + titleElement.attr("href");
                    String author = Optional.ofNullable(postElement.selectFirst("span.hu_nick_txt"))
                            .map(Element::text).orElse(null);
                    int commentCount = Optional.ofNullable(postElement.selectFirst("span.list_comment_num"))
                            .map(Element::text).map(s -> s.replaceAll("[^0-9]", ""))
                            .filter(s -> !s.isEmpty()).map(Integer::parseInt).orElse(0);
                    int viewCount = Integer.parseInt(postElement.select("td.li_und").get(0).text().replaceAll(",", ""));
                    int recommendationCount = Integer.parseInt(postElement.selectFirst("span.o").text().replaceAll(",", ""));

                    String dateStr = postElement.selectFirst("span.w_date").text();
                    String timeStr = postElement.selectFirst("span.w_time").text();
                    LocalDateTime createdAt = LocalDateTime.parse(dateStr + " " + timeStr,
                            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

                    posts.add(Post.builder()
                            .sourceId(sourceId).title(title).link(link).author(author)
                            .commentCount(commentCount).viewCount(viewCount)
                            .recommendationCount(recommendationCount).createdAt(createdAt)
                            .source("humoruniv").build());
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
