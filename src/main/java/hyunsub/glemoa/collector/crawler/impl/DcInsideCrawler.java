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

@Slf4j
@Component
public class DcInsideCrawler extends AbstractCrawler {

    private final String baseUrl = "https://gall.dcinside.com/board/lists/?id=dcbest&page=%d&_dcbest=9";
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    protected String sourceName() { return "dcinside"; }

    @Override
    protected List<Post> fetchPage(int page) {
        String url = String.format(baseUrl, page);
        try {
            Document doc = Jsoup.connect(url)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36")
                    .get();

            Elements postElements = doc.select("tr.ub-content.us-post");
            List<Post> posts = new ArrayList<>();

            for (Element postElement : postElements) {
                try {
                    Long sourceId = Long.parseLong(postElement.selectFirst("td.gall_num").text());
                    Element titleElement = postElement.selectFirst("td.gall_tit.ub-word a");
                    String title = titleElement.text();
                    String link = titleElement.attr("abs:href");
                    String author = postElement.selectFirst("td.gall_writer.ub-writer").attr("data-nick");
                    int commentCount = Integer.parseInt(postElement.selectFirst("a.reply_numbox").text().replaceAll("[^0-9]", ""));
                    int viewCount = Integer.parseInt(postElement.selectFirst("td.gall_count").text().replaceAll("[^0-9]", ""));
                    int recommendationCount = Integer.parseInt(postElement.selectFirst("td.gall_recommend").text().replaceAll("[^0-9]", ""));
                    LocalDateTime createdAt = LocalDateTime.parse(postElement.selectFirst("td.gall_date").attr("title"), formatter);

                    posts.add(Post.builder()
                            .sourceId(sourceId).title(title).link(link).author(author)
                            .commentCount(commentCount).viewCount(viewCount)
                            .recommendationCount(recommendationCount).createdAt(createdAt)
                            .source("dcinside").build());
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
