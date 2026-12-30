package com.intern.team_activity_portal.Entity;

import com.intern.team_activity_portal.Enum.ActivityStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "activities", indexes = {
        @Index(name = "idx_activity_status", columnList = "status"),
        @Index(name = "idx_activity_developer_date", columnList = "developer_id, activity_date"),
        @Index(name = "idx_activity_squad_status", columnList = "squad_id, status"),
        @Index(name = "idx_activity_date", columnList = "activity_date")
})
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class Activity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "developer_id", nullable = false)
    private User developer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "squad_id")
    private Squad squad;

    @Column(name = "squad_name", nullable = false)
    private String squadName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "activityType_id", nullable = false)
    private ActivityType activityType;

    @OneToMany(mappedBy = "activity", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ActivityReview> reviews = new ArrayList<>();

    @Column(name = "activity_date", nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private String scope;

    @Column(name = "user_story_url", length = 2048)
    private String userStoryUrl;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private BigDecimal duration;

    @Column(nullable = false)
    private BigDecimal weight;

    @Column(nullable = false)
    private BigDecimal points;

    @Column(name = "created_date", nullable = false)
    private LocalDateTime createdDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ActivityStatus status = ActivityStatus.DRAFT;

    @Column(name = "submitted_date")
    private LocalDateTime submittedDate;

    @Column(name = "idempotency_key", length = 36, unique = true)
    private String idempotencyKey;
}
