package com.intern.team_activity_portal.Repositories;

import com.intern.team_activity_portal.Entity.User;
import com.intern.team_activity_portal.Enum.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Long countBySquadsIdInAndRoleAndStateTrue(List<Long> squadIds, Role role);

    Long countByRoleAndStateTrue(Role role);

    @Query("SELECT DISTINCT u FROM User u LEFT JOIN FETCH u.squads")
    List<User> findAllWithSquads();

    List<User> findByRoleInAndStateTrue(List<Role> roles);

    List<User> findByRole(Role role);
}