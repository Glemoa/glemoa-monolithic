package hyunsub.glemoa.viewcount.service;

import hyunsub.glemoa.viewcount.domain.PostViewCount;
import hyunsub.glemoa.viewcount.repository.ViewCountDbRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ViewCountDbBackUpService {
    private final ViewCountDbRepository viewCountDbRepository;

    public ViewCountDbBackUpService(ViewCountDbRepository viewCountDbRepository) {
        this.viewCountDbRepository = viewCountDbRepository;
    }

    public void backUp(Long postId, Long viewCount) {
        viewCountDbRepository.addViewCount(postId, viewCount);
    }
}
