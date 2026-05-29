package hyunsub.glemoa.member.service;

import hyunsub.glemoa.member.domain.BookMark;
import hyunsub.glemoa.member.domain.Member;
import hyunsub.glemoa.member.dto.BookmarkPageResDto;
import hyunsub.glemoa.member.dto.PostIdDto;
import hyunsub.glemoa.member.repository.BookMarkRepository;
import hyunsub.glemoa.member.repository.MemberRepository;
import hyunsub.glemoa.reader.dto.PostDto;
import hyunsub.glemoa.reader.service.PostService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class BookMarkService {
    private final BookMarkRepository bookMarkRepository;
    private final MemberRepository memberRepository;
    private final PostService postService;

    public BookMarkService(BookMarkRepository bookMarkRepository,
                           MemberRepository memberRepository, PostService postService) {
        this.bookMarkRepository = bookMarkRepository;
        this.memberRepository = memberRepository;
        this.postService = postService;
    }

    public void doBookMark(PostIdDto dto, String xUserId) {
        Optional<Member> optionalMember = memberRepository.findById(Long.parseLong(xUserId));

        if (optionalMember.isEmpty()) {
            throw new RuntimeException("Member not found");
        }

        Member member = optionalMember.get();

        Optional<BookMark> optionalBookMark = bookMarkRepository.findByPostIdAndMemberId(dto.getPostId(), member.getId());

        if (optionalBookMark.isPresent()) {
            bookMarkRepository.delete(optionalBookMark.get());
        } else {
            PostDto postDto = postService.findById(dto.getPostId());
            if (postDto == null) {
                throw new RuntimeException("Post not found");
            }
            BookMark bookMark = BookMark.builder()
                    .postId(dto.getPostId())
                    .member(member)
                    .build();
            bookMarkRepository.save(bookMark);
        }
    }

    public List<Long> viewBookMarkedPostId(String xUserId) {
        List<BookMark> bookMarks = bookMarkRepository.findBookMarkByMemberId(Long.parseLong(xUserId));

        List<Long> postIdList = new ArrayList<>();

        for (BookMark bookMark : bookMarks) {
            postIdList.add(bookMark.getPostId());
        }

        return postIdList;
    }

    public BookmarkPageResDto viewBookMarkedPost(String xUserId, Long page, Long pageSize, Long movablePageCount) {
        Long memberId = Long.parseLong(xUserId);
        List<BookMark> bookMarks = bookMarkRepository.findByMemberIdWithPagination(memberId, (page - 1) * pageSize, pageSize);

        List<Long> postIdList = new ArrayList<>();
        for (BookMark bookMark : bookMarks) {
            postIdList.add(bookMark.getPostId());
        }

        List<PostDto> postDtos = new ArrayList<>();
        if (!postIdList.isEmpty()) {
            postDtos = postService.viewBookMarkedPostByPostIdList(postIdList);
        }

        Long totalBookMarks = bookMarkRepository.countByMemberId(memberId);

        return BookmarkPageResDto.builder()
                .postDtoList(postDtos)
                .postCount(totalBookMarks)
                .build();
    }
}
