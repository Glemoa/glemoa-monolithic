package hyunsub.glemoa.member.service;

import hyunsub.glemoa.member.domain.Keyword;
import hyunsub.glemoa.member.domain.Member;
import hyunsub.glemoa.member.domain.Notification;
import hyunsub.glemoa.member.dto.NotificationReqDto;
import hyunsub.glemoa.member.repository.KeywordRepository;
import hyunsub.glemoa.member.repository.MemberRepository;
import hyunsub.glemoa.member.repository.NotificationRepository;
import hyunsub.glemoa.member.repository.SseEmitterRepository;
import hyunsub.glemoa.reader.dto.PostDto;
import hyunsub.glemoa.reader.service.PostService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional
public class NotificationService {
    private final SseEmitterRepository sseEmitterRepository;
    private final MemberRepository memberRepository;
    private final KeywordRepository keywordRepository;
    private final NotificationRepository notificationRepository;
    private final PostService postService;

    public NotificationService(SseEmitterRepository sseEmitterRepository, MemberRepository memberRepository,
                               KeywordRepository keywordRepository, NotificationRepository notificationRepository,
                               PostService postService) {
        this.sseEmitterRepository = sseEmitterRepository;
        this.memberRepository = memberRepository;
        this.keywordRepository = keywordRepository;
        this.notificationRepository = notificationRepository;
        this.postService = postService;
    }

    public SseEmitter subscribe(Long userId) {
        SseEmitter emitter = new SseEmitter(60L * 1000 * 60);

        try {
            emitter.send(SseEmitter.event()
                    .name("connect")
                    .data("connected!"));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        sseEmitterRepository.save(userId, emitter);

        emitter.onCompletion(() -> sseEmitterRepository.deleteById(userId));
        emitter.onTimeout(() -> sseEmitterRepository.deleteById(userId));

        return emitter;
    }

    public void sendRealTimeNotifications(Long userId, List<Long> newPostIds) {
        SseEmitter emitter = sseEmitterRepository.get(userId);
        if (emitter != null) {
            List<PostDto> newPostDtos = new ArrayList<>();
            try {
                if (!newPostIds.isEmpty()) {
                    newPostDtos = postService.viewBookMarkedPostByPostIdList(newPostIds);
                }
            } catch (Exception e) {
                log.error("PostService 조회 오류", e);
                return;
            }

            try {
                emitter.send(SseEmitter.event()
                        .name("notification")
                        .data(newPostDtos));
            } catch (IOException e) {
                sseEmitterRepository.deleteById(userId);
            }
        }
    }

    public void createNotifiaction(List<NotificationReqDto> notificationReqDtos) {
        List<Notification> notifications = new ArrayList<>();

        for (NotificationReqDto notificationReqDto : notificationReqDtos) {
            Member member = memberRepository.getReferenceById(notificationReqDto.getMemberId());
            Keyword keyword = keywordRepository.getReferenceById(notificationReqDto.getKeywordId());

            notifications.add(notificationReqDto.toEntity(keyword, member));
        }

        notificationRepository.saveAll(notifications);

        Map<Long, List<Long>> userNewPostsMap = notificationReqDtos.stream()
                .collect(Collectors.groupingBy(
                        NotificationReqDto::getMemberId,
                        Collectors.mapping(NotificationReqDto::getPostId, Collectors.toList())
                ));

        userNewPostsMap.forEach((userId, postIds) -> {
            this.sendRealTimeNotifications(userId, postIds);
        });
    }

    public Long countUnreadNotifications(Long userId) {
        return notificationRepository.countByMemberIdAndIsReadFalse(userId);
    }

    public List<PostDto> getUnreadNotifications(Long xUserId) {
        List<Long> postIds = notificationRepository.findByMemberIdAndIsReadFalseOrderByCreatedTimeDesc(xUserId)
                .stream()
                .map(Notification::getPostId)
                .collect(Collectors.toList());

        if (postIds.isEmpty()) {
            return new ArrayList<>();
        }

        return postService.viewBookMarkedPostByPostIdList(postIds);
    }

    public void updateReadNotification(Long userId, Long postId) {
        notificationRepository.updateReadNotification(userId, postId);
    }

    public void updateReadAllNotification(Long userId) {
        notificationRepository.updateReadAllNotification(userId);
    }

    public List<PostDto> getReadNotifications(Long xUserId) {
        List<Long> postIds = notificationRepository.findByMemberIdAndIsReadTrueOrderByCreatedTimeDesc(xUserId)
                .stream()
                .map(Notification::getPostId)
                .collect(Collectors.toList());

        if (postIds.isEmpty()) {
            return new ArrayList<>();
        }

        return postService.viewBookMarkedPostByPostIdList(postIds);
    }

    public void deleteNotification(Long userId, Long postId) {
        notificationRepository.deleteNotification(userId, postId);
    }

    public void deleteAllNotification(Long userId) {
        notificationRepository.deleteAllNotification(userId);
    }
}
