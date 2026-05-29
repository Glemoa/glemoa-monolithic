package hyunsub.glemoa.member.dto;

import hyunsub.glemoa.reader.dto.PostDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookmarkPageResDto {
    private List<PostDto> postDtoList;
    private Long postCount;
}
