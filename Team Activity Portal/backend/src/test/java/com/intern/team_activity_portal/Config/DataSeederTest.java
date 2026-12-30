package com.intern.team_activity_portal.Config;

import com.intern.team_activity_portal.Entity.*;
import com.intern.team_activity_portal.Enum.ActivityStatus;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Repositories.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DataSeederTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private SquadRepository squadRepository;

    @Mock
    private ActivityTypeRepository activityTypeRepository;

    @Mock
    private ActivityRepository activityRepository;

    @Mock
    private ActivityReviewRepository activityReviewRepository;

    @Mock
    private ActivityLogRepository activityLogRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private EntityManager entityManager;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private Query nativeQuery;

    @InjectMocks
    private DataSeeder dataSeeder;

    @BeforeEach
    void setUp() {
        when(entityManager.createNativeQuery(anyString())).thenReturn(nativeQuery);
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$dummyHashedPassword");
        when(activityTypeRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(squadRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(activityRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
        when(activityReviewRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("Should wipe in exact dependency order and seed all entities accurately")
    @SuppressWarnings("unchecked")
    void testSeederExecution() {
        dataSeeder.run();

        // 1. Verify wipe order
        var inOrderWipe = inOrder(
                notificationRepository,
                activityLogRepository,
                activityReviewRepository,
                activityRepository,
                entityManager,
                squadRepository,
                activityTypeRepository,
                userRepository
        );

        inOrderWipe.verify(notificationRepository).deleteAllInBatch();
        inOrderWipe.verify(activityLogRepository).deleteAllInBatch();
        inOrderWipe.verify(activityReviewRepository).deleteAllInBatch();
        inOrderWipe.verify(activityRepository).deleteAllInBatch();
        inOrderWipe.verify(entityManager).createNativeQuery("DELETE FROM user_squad");
        inOrderWipe.verify(squadRepository).deleteAllInBatch();
        inOrderWipe.verify(activityTypeRepository).deleteAllInBatch();
        inOrderWipe.verify(userRepository).deleteAllInBatch();

        // 2. Verify Activity Types seeded
        ArgumentCaptor<List<ActivityType>> typeCaptor = ArgumentCaptor.forClass(List.class);
        verify(activityTypeRepository).saveAll(typeCaptor.capture());
        List<ActivityType> savedTypes = typeCaptor.getValue();
        assertThat(savedTypes).hasSize(5);
        assertThat(savedTypes).extracting(ActivityType::getName)
                .containsExactlyInAnyOrder(
                        "Bug Fix",
                        "Feature Development",
                        "Code Review & Tech Debt",
                        "Production Support & Incidents",
                        "Architecture & Design"
                );

        // 3. Verify Users seeded
        ArgumentCaptor<List<User>> userCaptor = ArgumentCaptor.forClass(List.class);
        verify(userRepository, atLeastOnce()).saveAll(userCaptor.capture());
        List<User> initialUsers = userCaptor.getAllValues().get(0);
        assertThat(initialUsers).hasSize(17); // 1 SuperAdmin + 2 TL + 4 CL + 10 Dev
        assertThat(initialUsers.stream().filter(u -> u.getRole() == Role.SUPER_ADMIN).count()).isEqualTo(1);
        assertThat(initialUsers.stream().filter(u -> u.getRole() == Role.TEAM_LEADER).count()).isEqualTo(2);
        assertThat(initialUsers.stream().filter(u -> u.getRole() == Role.CHAPTER_LEADER).count()).isEqualTo(4);
        assertThat(initialUsers.stream().filter(u -> u.getRole() == Role.DEVELOPER).count()).isEqualTo(10);
        assertThat(initialUsers).allMatch(u -> u.getPassword().equals("$2a$10$dummyHashedPassword"));

        // 4. Verify Squads seeded
        ArgumentCaptor<List<Squad>> squadCaptor = ArgumentCaptor.forClass(List.class);
        verify(squadRepository).saveAll(squadCaptor.capture());
        List<Squad> savedSquads = squadCaptor.getValue();
        assertThat(savedSquads).hasSize(4);
        assertThat(savedSquads).extracting(Squad::getName)
                .containsExactlyInAnyOrder("Growth", "Loyalty", "Investment", "Prepaid");

        // 5. Verify Activities & Reviews seeded
        ArgumentCaptor<List<Activity>> activityCaptor = ArgumentCaptor.forClass(List.class);
        verify(activityRepository).saveAll(activityCaptor.capture());
        List<Activity> savedActivities = activityCaptor.getValue();
        assertThat(savedActivities).hasSize(78); // 13 months * 6 activities

        // Verify date boundaries (September 2025 to September 2026, and no future dates)
        LocalDate minDate = LocalDate.of(2025, 9, 1);
        LocalDate maxDate = LocalDate.of(2026, 9, 30);
        assertThat(savedActivities).allMatch(a -> !a.getDate().isBefore(minDate) && !a.getDate().isAfter(maxDate));
        assertThat(savedActivities).allMatch(a -> !a.getDate().isAfter(LocalDate.now()));

        // Verify points formula
        for (Activity a : savedActivities) {
            assertThat(a.getPoints()).isEqualByComparingTo(a.getDuration().multiply(a.getWeight()));
        }

        // Verify status distribution presence
        assertThat(savedActivities).anyMatch(a -> a.getStatus() == ActivityStatus.APPROVED);
        assertThat(savedActivities).anyMatch(a -> a.getStatus() == ActivityStatus.MODIFIED_APPROVED);
        assertThat(savedActivities).anyMatch(a -> a.getStatus() == ActivityStatus.PENDING_REVIEW);
        assertThat(savedActivities).anyMatch(a -> a.getStatus() == ActivityStatus.REJECTED);
        assertThat(savedActivities).anyMatch(a -> a.getStatus() == ActivityStatus.DRAFT);

        // Verify reviews
        ArgumentCaptor<List<ActivityReview>> reviewCaptor = ArgumentCaptor.forClass(List.class);
        verify(activityReviewRepository).saveAll(reviewCaptor.capture());
        List<ActivityReview> savedReviews = reviewCaptor.getValue();
        assertThat(savedReviews).isNotEmpty();
        assertThat(savedReviews).allMatch(r -> r.getComment() != null && !r.getComment().isBlank());
        assertThat(savedReviews).allMatch(r -> r.getReviewer() != null);
    }
}
