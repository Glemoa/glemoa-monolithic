package hyunsub.glemoa.member.dto;

import hyunsub.glemoa.member.domain.Keyword;
import hyunsub.glemoa.member.domain.Member;
import hyunsub.glemoa.member.domain.Notification;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class NotificationReqDto {
    private Long keywordId;
    private Long memberId;
    private Long postId;

    public Notification toEntity(Keyword keyword, Member member) {
        return Notification.builder()
                .keyword(keyword)
                .member(member)
                .postId(this.postId)
                .isRead(false)
                .build();
    }
}
