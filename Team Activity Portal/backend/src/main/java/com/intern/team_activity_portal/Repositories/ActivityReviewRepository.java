package com.intern.team_activity_portal.Repositories;

import com.intern.team_activity_portal.Entity.ActivityReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ActivityReviewRepository extends JpaRepository<ActivityReview, Long> {

    @Query("SELECT r from ActivityReview r join fetch r.activity join fetch r.reviewer where r.activity.id= :activityId")
    List<ActivityReview> findByActivityIdWithRelations(@Param("activityId") Long activityId);

}
