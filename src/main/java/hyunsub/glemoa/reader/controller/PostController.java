package hyunsub.glemoa.reader.controller;

import hyunsub.glemoa.reader.dto.PostDto;
import hyunsub.glemoa.reader.dto.PostPageResDto;
import hyunsub.glemoa.reader.service.PostService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/glemoa-reader")
public class PostController {
    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @GetMapping("/post/{postId}")
    public PostDto findByPostId(@PathVariable("postId") Long postId) {
        return postService.findById(postId);
    }

    @PostMapping("/post/viewBookMarkedPost")
    public List<PostDto> viewBookMarkedPostByPostIdList(@RequestBody List<Long> postIdList) {
        return postService.viewBookMarkedPostByPostIdList(postIdList);
    }

    @GetMapping("/recent-posts")
    public PostPageResDto readRecentPostPaginated(
            @RequestParam("source") String source,
            @RequestParam("page") Long page,
            @RequestParam("pageSize") Long pageSize,
            @RequestParam("movablePageCount") Long movablePageCount
    ) {
        return postService.readRecentPostPaginated(source, page, pageSize, movablePageCount);
    }

    @GetMapping("/today-recommended-posts")
    public PostPageResDto readTodayRecommendedPosts(
            @RequestParam("source") String source,
            @RequestParam("page") Long page,
            @RequestParam("pageSize") Long pageSize,
            @RequestParam("movablePageCount") Long movablePageCount
    ) {
        return postService.readTodayRecommendedPostsPaginated(source, page, pageSize, movablePageCount);
    }

    @GetMapping("/today-view-count-posts")
    public PostPageResDto readTodayViewCountPosts(
            @RequestParam("source") String source,
            @RequestParam("page") Long page,
            @RequestParam("pageSize") Long pageSize,
            @RequestParam("movablePageCount") Long movablePageCount
    ) {
        return postService.readTodayViewCountPostsPaginated(source, page, pageSize, movablePageCount);
    }

    @GetMapping("/search-posts")
    public PostPageResDto searchPosts(
            @RequestParam("keyword") String keyword,
            @RequestParam("source") String source,
            @RequestParam("page") Long page,
            @RequestParam("pageSize") Long pageSize,
            @RequestParam("movablePageCount") Long movablePageCount
    ) {
        return postService.searchPosts(keyword, source, page, pageSize, movablePageCount);
    }

    @GetMapping("/search-today-recommended-posts")
    public PostPageResDto searchTodayRecommendedPosts(
            @RequestParam("keyword") String keyword,
            @RequestParam("source") String source,
            @RequestParam("page") Long page,
            @RequestParam("pageSize") Long pageSize,
            @RequestParam("movablePageCount") Long movablePageCount
    ) {
        return postService.searchTodayRecommendedPostsPaginated(keyword, source, page, pageSize, movablePageCount);
    }

    @GetMapping("/search-today-view-count-posts")
    public PostPageResDto searchTodayViewCountPosts(
            @RequestParam("keyword") String keyword,
            @RequestParam("source") String source,
            @RequestParam("page") Long page,
            @RequestParam("pageSize") Long pageSize,
            @RequestParam("movablePageCount") Long movablePageCount
    ) {
        return postService.searchTodayViewCountPostsPaginated(keyword, source, page, pageSize, movablePageCount);
    }
}
