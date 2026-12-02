package com.recipehub.bowl;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AiReviewRepository extends JpaRepository<AiReview, Long> {

    long countByUser_IdAndCreatedAtGreaterThanEqual(Long userId, Instant since);

    List<AiReview> findTop20ByBowl_IdOrderByCreatedAtDescIdDesc(Long bowlId);

    /** Điểm thành công gần nhất của mỗi bát, cho danh sách bát. Trả [bowlId, score]. */
    @Query("""
            select r.bowl.id, r.score from AiReview r
            where r.bowl.id in :bowlIds and r.status = com.recipehub.bowl.AiReviewStatus.SUCCESS
              and r.createdAt = (select max(x.createdAt) from AiReview x
                                 where x.bowl = r.bowl and x.status = com.recipehub.bowl.AiReviewStatus.SUCCESS)
            """)
    List<Object[]> lastScores(Collection<Long> bowlIds);
}
