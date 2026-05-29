package hyunsub.glemoa.member.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MemberLoginResDto {
    private String accessToken;
    private String refreshToken;
}
