package com.intern.team_activity_portal.Repositories;

import com.intern.team_activity_portal.Entity.Activity;
import com.intern.team_activity_portal.Enum.ActivityStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ActivityRepository extends JpaRepository<Activity, Long> {

    List<Activity> findBySquadId(Long squadId);

    @Query("""
            SELECT a
            FROM Activity a
            WHERE a.developer.id = :developerId
              AND a.date BETWEEN :startDate AND :endDate
            """)
    List<Activity> findByDeveloperIdAndDateRange(
            @Param("developerId") Long developerId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT a
            FROM Activity a
            WHERE a.squad.id = :squadId
              AND a.date BETWEEN :startDate AND :endDate
            """)
    List<Activity> findBySquadIdAndDateRange(
            @Param("squadId") Long squadId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query(value = """
            SELECT DISTINCT a
            FROM Activity a
            JOIN FETCH a.developer
            LEFT JOIN FETCH a.squad
            JOIN FETCH a.activityType
            """,
            countQuery = "SELECT COUNT(a) FROM Activity a")
    Page<Activity> findAllWithRelations(Pageable pageable);

    @Query("""
            SELECT DISTINCT a
            FROM Activity a
            JOIN FETCH a.developer
            LEFT JOIN FETCH a.squad
            JOIN FETCH a.activityType
            LEFT JOIN FETCH a.reviews
            WHERE a.developer.id = :developerId
            ORDER BY a.date DESC, a.id DESC
            """)
    List<Activity> findByDeveloperIdWithRelations(
            @Param("developerId") Long developerId
    );

    @Query("""
            SELECT DISTINCT a
            FROM Activity a
            JOIN FETCH a.developer
            LEFT JOIN FETCH a.squad
            JOIN FETCH a.activityType
            LEFT JOIN FETCH a.reviews
            WHERE a.squad.id = :squadId
            ORDER BY a.date DESC, a.id DESC
            """)
    List<Activity> findBySquadIdWithRelations(
            @Param("squadId") Long squadId
    );

    @Query("""
            SELECT DISTINCT a
            FROM Activity a
            JOIN FETCH a.developer
            LEFT JOIN FETCH a.squad
            JOIN FETCH a.activityType
            WHERE a.status = :status
            ORDER BY a.date DESC, a.id DESC
            """)
    List<Activity> findByStatus(
            @Param("status") ActivityStatus status
    );

    List<Activity> findTop5ByDeveloperIdOrderByCreatedDateDesc(
            Long developerId
    );

    @Query("""
            SELECT DISTINCT a
            FROM Activity a
            JOIN FETCH a.developer
            LEFT JOIN FETCH a.squad
            JOIN FETCH a.activityType
            WHERE a.squad.id IN :squadIds
              AND a.status = :status
            ORDER BY a.date DESC, a.id DESC
            """)
    List<Activity> findBySquadIdInAndStatus(
            @Param("squadIds") List<Long> squadIds,
            @Param("status") ActivityStatus status
    );

    long countBySquadId(Long squadId);

    long countByActivityTypeId(Long activityTypeId);

    long countByStatus(ActivityStatus status);

    long countByDateBetween(
            LocalDate startDate,
            LocalDate endDate
    );

    @Query("""
            SELECT COALESCE(SUM(a.duration), 0)
            FROM Activity a
            WHERE a.developer.id = :developerId
              AND a.date BETWEEN :startDate AND :endDate
            """)
    Double sumDurationByDeveloperIdAndDateRange(
            @Param("developerId") Long developerId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT COALESCE(SUM(a.points), 0)
            FROM Activity a
            WHERE a.developer.id = :developerId
              AND a.status IN :statuses
              AND a.date BETWEEN :startDate AND :endDate
            """)
    Double sumPointsByDeveloperIdAndStatusInAndDateRange(
            @Param("developerId") Long developerId,
            @Param("statuses") List<ActivityStatus> statuses,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT COUNT(a)
            FROM Activity a
            WHERE a.developer.id = :developerId
              AND a.status IN :statuses
            """)
    long countByDeveloperIdAndStatusIn(
            @Param("developerId") Long developerId,
            @Param("statuses") List<ActivityStatus> statuses
    );

    @Query("""
            SELECT COUNT(a)
            FROM Activity a
            WHERE a.developer.id = :developerId
              AND a.status IN :statuses
              AND a.date BETWEEN :startDate AND :endDate
            """)
    long countByDeveloperIdAndStatusInAndDateRange(
            @Param("developerId") Long developerId,
            @Param("statuses") List<ActivityStatus> statuses,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT COALESCE(SUM(a.points), 0)
            FROM Activity a
            WHERE a.status IN :statuses
              AND a.date BETWEEN :startDate AND :endDate
            """)
    Double sumPointsByStatusInAndDateRange(
            @Param("statuses") List<ActivityStatus> statuses,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT a.squadName, COALESCE(SUM(a.points), 0)
            FROM Activity a
            WHERE a.status IN :statuses
              AND a.date BETWEEN :startDate AND :endDate
            GROUP BY a.squadName
            ORDER BY SUM(a.points) DESC
            """)
    List<Object[]> findPointsBySquadAndStatusInAndDateRange(
            @Param("statuses") List<ActivityStatus> statuses,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    long countBySquadIdInAndStatusIn(
            List<Long> squadIds,
            List<ActivityStatus> statuses
    );

    @Query("""
            SELECT COALESCE(SUM(a.points), 0)
            FROM Activity a
            WHERE a.squad.id IN :squadIds
              AND a.status IN :statuses
              AND a.date BETWEEN :startDate AND :endDate
            """)
    Double sumPointsBySquadIdInAndStatusInAndDateRange(
            @Param("squadIds") List<Long> squadIds,
            @Param("statuses") List<ActivityStatus> statuses,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT a.squadName, COALESCE(SUM(a.points), 0)
            FROM Activity a
            WHERE a.squad.id IN :squadIds
              AND a.status IN :statuses
              AND a.date BETWEEN :startDate AND :endDate
            GROUP BY a.squadName
            ORDER BY SUM(a.points) DESC
            """)
    List<Object[]> findPointsBySquadIdInAndStatusInAndDateRange(
            @Param("squadIds") List<Long> squadIds,
            @Param("statuses") List<ActivityStatus> statuses,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT COUNT(a)
            FROM Activity a
            WHERE a.squad.id IN :squadIds
              AND a.status IN :statuses
              AND a.date BETWEEN :startDate AND :endDate
            """)
    long countReviewedBySquadIdInAndDateRange(
            @Param("squadIds") List<Long> squadIds,
            @Param("statuses") List<ActivityStatus> statuses,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT a
            FROM Activity a
            WHERE a.date BETWEEN :startDate AND :endDate
            """)
    List<Activity> findByDateRange(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT a
            FROM Activity a
            WHERE a.squad.id IN :squadIds
              AND a.date BETWEEN :startDate AND :endDate
            """)
    List<Activity> findBySquadIdInAndDateRange(
            @Param("squadIds") List<Long> squadIds,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT a.squad.id, COUNT(a.id) FROM Activity a WHERE a.squad.id IS NOT NULL GROUP BY a.squad.id")
    List<Object[]> countActivitiesGroupBySquad();

    Optional<Activity> findByIdempotencyKey(String idempotencyKey);
}