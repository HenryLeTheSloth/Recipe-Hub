package com.recipehub.bowl;

import com.recipehub.bowl.ai.AiReviewResult;
import com.recipehub.common.BaseEntity;
import com.recipehub.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Một lần bấm "AI nhận xét"; FAILED cũng được lưu vì tính vào hạn mức. */
@Entity
@Table(name = "ai_reviews")
public class AiReview extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Bowl bowl;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    private String model;
    private Integer score;
    private String summary;

    @JdbcTypeCode(SqlTypes.JSON)
    private AiReviewResult result;

    private Integer promptTokens;
    private Integer completionTokens;

    @Enumerated(EnumType.STRING)
    private AiReviewStatus status;

    protected AiReview() {
    }

    public static AiReview failed(Bowl bowl, User user) {
        AiReview r = new AiReview();
        r.bowl = bowl;
        r.user = user;
        r.status = AiReviewStatus.FAILED;
        return r;
    }

    public static AiReview success(Bowl bowl, User user, AiReviewResult result, String model, Integer promptTokens,
                                   Integer completionTokens) {
        AiReview r = failed(bowl, user);
        r.status = AiReviewStatus.SUCCESS;
        r.result = result;
        r.score = result.score();
        r.summary = result.summary();
        r.model = model;
        r.promptTokens = promptTokens;
        r.completionTokens = completionTokens;
        return r;
    }

    public Bowl getBowl() { return bowl; }
    public User getUser() { return user; }
    public String getModel() { return model; }
    public Integer getScore() { return score; }
    public String getSummary() { return summary; }
    public AiReviewResult getResult() { return result; }
    public Integer getPromptTokens() { return promptTokens; }
    public Integer getCompletionTokens() { return completionTokens; }
    public AiReviewStatus getStatus() { return status; }
}
