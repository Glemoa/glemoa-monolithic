package hyunsub.glemoa.viewcount.controller;

import hyunsub.glemoa.reader.dto.PostDto;
import hyunsub.glemoa.viewcount.service.ViewCountService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PostViewCountController {
    private final ViewCountService viewCountService;

    public PostViewCountController(ViewCountService viewCountService) {
        this.viewCountService = viewCountService;
    }

    @PostMapping("/views/{postId}")
    public void increaseViewCount(@PathVariable Long postId) {
        viewCountService.increase(postId);
    }

    @GetMapping("/views/{postId}")
    public Long getViewCount(@PathVariable Long postId) {
        return viewCountService.count(postId);
    }

    @GetMapping("/ranks/daily")
    public List<PostDto> getDailyRank() {
        return viewCountService.getDailyRank(0, 9);
    }
}
