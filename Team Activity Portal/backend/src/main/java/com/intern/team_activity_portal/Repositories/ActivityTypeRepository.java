package com.intern.team_activity_portal.Repositories;

import com.intern.team_activity_portal.Entity.ActivityType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ActivityTypeRepository extends JpaRepository<ActivityType, Long> {
    List<ActivityType> findByDeletedFalse();
}
