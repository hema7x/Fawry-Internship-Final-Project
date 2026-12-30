package com.intern.team_activity_portal.Repositories;

import com.intern.team_activity_portal.Entity.ActivityLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {
    List<ActivityLog> findByActivityIdOrderByTimestampDesc(Long activityId);

    @Modifying
    @Query("DELETE FROM ActivityLog l WHERE l.activity.id = :activityId")
    void deleteByActivityId(@Param("activityId") Long activityId);
}
