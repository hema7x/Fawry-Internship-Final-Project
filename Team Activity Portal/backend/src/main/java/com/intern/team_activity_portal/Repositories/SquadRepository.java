package com.intern.team_activity_portal.Repositories;

import com.intern.team_activity_portal.Entity.Squad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SquadRepository extends JpaRepository<Squad, Long> {

    @Query("SELECT DISTINCT s FROM Squad s LEFT JOIN FETCH s.chapterLead WHERE s.deleted = false")
    List<Squad> findAllWithChapterLead();

    @Query("SELECT s FROM Squad s WHERE s.chapterLead.id = :chapterLeadId AND s.deleted = false")
    List<Squad> findByChapterLeadId(@Param("chapterLeadId") Long chapterLeadId);

    List<Squad> findAllByDeletedFalse();
}
