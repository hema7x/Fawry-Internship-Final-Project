package com.intern.team_activity_portal.Config;

import com.intern.team_activity_portal.Entity.*;
import com.intern.team_activity_portal.Enum.Action;
import com.intern.team_activity_portal.Enum.ActivityStatus;
import com.intern.team_activity_portal.Enum.Category;
import com.intern.team_activity_portal.Enum.Role;
import com.intern.team_activity_portal.Repositories.*;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Component
@Order(1)
@ConditionalOnProperty(name = "app.seed.database", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final SquadRepository squadRepository;
    private final ActivityTypeRepository activityTypeRepository;
    private final ActivityRepository activityRepository;
    private final ActivityReviewRepository activityReviewRepository;
    private final ActivityLogRepository activityLogRepository;
    private final NotificationRepository notificationRepository;
    private final EntityManager entityManager;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("==================================================================");
        log.info(">>> [DATA SEEDER] Database wipe & seed triggered (app.seed.database=true)...");
        log.info("==================================================================");

        wipeDatabase();
        List<ActivityType> activityTypes = seedActivityTypes();
        SeedUsersResult usersResult = seedUsers();
        List<Squad> squads = seedSquads(usersResult);
        seedHistoricalActivities(usersResult, squads, activityTypes);

        log.info("==================================================================");
        log.info(">>> [DATA SEEDER] Seeding completed successfully!");
        log.info("==================================================================");
    }

    /**
     * Safely wipe all records in proper foreign key dependency order.
     */
    private void wipeDatabase() {
        log.info("Step 1: Wiping existing database records...");

        // 1. Notifications, activity logs and activity reviews
        notificationRepository.deleteAllInBatch();
        activityLogRepository.deleteAllInBatch();
        activityReviewRepository.deleteAllInBatch();

        // 2. Activities
        activityRepository.deleteAllInBatch();

        // 3. Squad-User association table
        entityManager.createNativeQuery("DELETE FROM user_squad").executeUpdate();
        entityManager.flush();

        // 4. Squads
        squadRepository.deleteAllInBatch();

        // 5. Activity types
        activityTypeRepository.deleteAllInBatch();

        // 6. Users
        userRepository.deleteAllInBatch();

        entityManager.flush();
        entityManager.clear();

        log.info("Step 1: Database wipe completed.");
    }

    /**
     * Seed predefined Activity Types.
     */
    private List<ActivityType> seedActivityTypes() {
        log.info("Step 2: Seeding Activity Types...");

        List<ActivityType> types = List.of(
                createActivityType("Bug Fix", BigDecimal.valueOf(1.0), Category.QUALITY),
                createActivityType("Feature Development", BigDecimal.valueOf(2.0), Category.ENGINEERING),
                createActivityType("Code Review & Tech Debt", BigDecimal.valueOf(1.5), Category.QUALITY),
                createActivityType("Production Support & Incidents", BigDecimal.valueOf(2.5), Category.DEVOPS),
                createActivityType("Architecture & Design", BigDecimal.valueOf(3.0), Category.ARCHITECTURE)
        );

        List<ActivityType> saved = activityTypeRepository.saveAll(types);
        activityTypeRepository.flush();
        log.info("Step 2: Seeded {} Activity Types.", saved.size());
        return saved;
    }

    private ActivityType createActivityType(String name, BigDecimal weight, Category category) {
        ActivityType type = new ActivityType();
        type.setName(name);
        type.setWeight(weight);
        type.setCategory(category);
        return type;
    }

    /**
     * Seed Users across all roles with default password "123456".
     */
    private SeedUsersResult seedUsers() {
        log.info("Step 3: Seeding Users...");
        String encodedPassword = passwordEncoder.encode("123456");
        LocalDate joinDate = LocalDate.of(2025, 1, 15);

        // 1 Super Admin
        User superAdmin = createUser("Super Admin", "superadmin@portal.com", encodedPassword, Role.SUPER_ADMIN, joinDate);

        // 2 Team Leaders
        User tl1 = createUser("Tarek TeamLead", "tl1@portal.com", encodedPassword, Role.TEAM_LEADER, joinDate);
        User tl2 = createUser("Mona TeamLead", "tl2@portal.com", encodedPassword, Role.TEAM_LEADER, joinDate);

        // 4 Chapter Leaders
        User clGrowth = createUser("Karim Growth", "cl.growth@portal.com", encodedPassword, Role.CHAPTER_LEADER, joinDate);
        User clLoyalty = createUser("Nour Loyalty", "cl.loyalty@portal.com", encodedPassword, Role.CHAPTER_LEADER, joinDate);
        User clInvest = createUser("Hassan Invest", "cl.invest@portal.com", encodedPassword, Role.CHAPTER_LEADER, joinDate);
        User clPrepaid = createUser("Salma Prepaid", "cl.prepaid@portal.com", encodedPassword, Role.CHAPTER_LEADER, joinDate);

        // 10 Developers
        User dev1 = createUser("Ahmed Ali", "dev1@portal.com", encodedPassword, Role.DEVELOPER, joinDate);
        User dev2 = createUser("Sara Mahmoud", "dev2@portal.com", encodedPassword, Role.DEVELOPER, joinDate);
        User dev3 = createUser("Omar Khaled", "dev3@portal.com", encodedPassword, Role.DEVELOPER, joinDate);
        User dev4 = createUser("Yasmine Adel", "dev4@portal.com", encodedPassword, Role.DEVELOPER, joinDate);
        User dev5 = createUser("Mostafa Taha", "dev5@portal.com", encodedPassword, Role.DEVELOPER, joinDate);
        User dev6 = createUser("Dina Ibrahim", "dev6@portal.com", encodedPassword, Role.DEVELOPER, joinDate);
        User dev7 = createUser("Ziad Samir", "dev7@portal.com", encodedPassword, Role.DEVELOPER, joinDate);
        User dev8 = createUser("Mariam Fathy", "dev8@portal.com", encodedPassword, Role.DEVELOPER, joinDate);
        User dev9 = createUser("Hany Gamal", "dev9@portal.com", encodedPassword, Role.DEVELOPER, joinDate);
        User dev10 = createUser("Rania Sherif", "dev10@portal.com", encodedPassword, Role.DEVELOPER, joinDate);

        List<User> allUsers = List.of(
                superAdmin, tl1, tl2,
                clGrowth, clLoyalty, clInvest, clPrepaid,
                dev1, dev2, dev3, dev4, dev5, dev6, dev7, dev8, dev9, dev10
        );

        userRepository.saveAll(allUsers);
        userRepository.flush();
        log.info("Step 3: Seeded {} Users.", allUsers.size());

        return new SeedUsersResult(
                superAdmin,
                List.of(tl1, tl2),
                List.of(clGrowth, clLoyalty, clInvest, clPrepaid),
                List.of(dev1, dev2, dev3, dev4, dev5, dev6, dev7, dev8, dev9, dev10)
        );
    }

    private User createUser(String name, String email, String password, Role role, LocalDate joinedDate) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPassword(password);
        user.setRole(role);
        user.setState(true);
        user.setJoinedDate(joinedDate);
        return user;
    }

    /**
     * Seed 4 Squads, assign chapter leads and squad members (including cross-membership).
     */
    private List<Squad> seedSquads(SeedUsersResult users) {
        log.info("Step 4: Seeding Squads and Memberships...");

        User clGrowth = users.chapterLeaders().get(0);
        User clLoyalty = users.chapterLeaders().get(1);
        User clInvest = users.chapterLeaders().get(2);
        User clPrepaid = users.chapterLeaders().get(3);

        List<User> devs = users.developers();

        Squad growth = createSquadEntity("Growth", clGrowth);
        Squad loyalty = createSquadEntity("Loyalty", clLoyalty);
        Squad investment = createSquadEntity("Investment", clInvest);
        Squad prepaid = createSquadEntity("Prepaid", clPrepaid);

        List<Squad> squads = squadRepository.saveAll(List.of(growth, loyalty, investment, prepaid));
        squadRepository.flush();

        // Assign memberships (User is the owning side of ManyToMany user_squad)
        // Growth: Lead: clGrowth | Members: dev1, dev2, dev3, clLoyalty (cross-member)
        addMember(clGrowth, growth);
        addMember(devs.get(0), growth);
        addMember(devs.get(1), growth);
        addMember(devs.get(2), growth);
        addMember(clLoyalty, growth);

        // Loyalty: Lead: clLoyalty | Members: dev3, dev4, dev5, clGrowth (cross-member)
        addMember(clLoyalty, loyalty);
        addMember(devs.get(2), loyalty);
        addMember(devs.get(3), loyalty);
        addMember(devs.get(4), loyalty);
        addMember(clGrowth, loyalty);

        // Investment: Lead: clInvest | Members: dev6, dev7, dev8, clPrepaid (cross-member)
        addMember(clInvest, investment);
        addMember(devs.get(5), investment);
        addMember(devs.get(6), investment);
        addMember(devs.get(7), investment);
        addMember(clPrepaid, investment);

        // Prepaid: Lead: clPrepaid | Members: dev8, dev9, dev10, clInvest (cross-member)
        addMember(clPrepaid, prepaid);
        addMember(devs.get(7), prepaid);
        addMember(devs.get(8), prepaid);
        addMember(devs.get(9), prepaid);
        addMember(clInvest, prepaid);

        // Persist join table updates
        List<User> usersToUpdate = new ArrayList<>();
        usersToUpdate.addAll(users.chapterLeaders());
        usersToUpdate.addAll(devs);
        userRepository.saveAll(usersToUpdate);
        userRepository.flush();

        log.info("Step 4: Seeded 4 Squads with member assignments.");
        return squads;
    }

    private Squad createSquadEntity(String name, User chapterLead) {
        Squad squad = new Squad();
        squad.setName(name);
        squad.setChapterLead(chapterLead);
        return squad;
    }

    private void addMember(User user, Squad squad) {
        if (!user.getSquads().contains(squad)) {
            user.getSquads().add(squad);
        }
        if (!squad.getUsers().contains(user)) {
            squad.getUsers().add(user);
        }
    }

    /**
     * Seed historical activities spanning 13 months: September 2025 to September 2026.
     */
    private void seedHistoricalActivities(SeedUsersResult users, List<Squad> squads, List<ActivityType> types) {
        log.info("Step 5: Seeding Historical Activities (September 2025 to September 2026)...");

        // Pools for realistic activity descriptions
        String[] titles = {
                "Payment Gateway Integration & Webhook Handler",
                "Fix Token Expiry Refresh Loop on Mobile Client",
                "Kafka Consumer Latency Optimization in Audit Pipeline",
                "Automated Merchant KYC Verification Workflow",
                "Resolve Database Deadlock in Ledger Batch Settlement",
                "Microservices API Gateway Rate Limiting & Circuit Breakers",
                "Refactor Legacy Reporting Module to JPA Projections",
                "Implement Redis Distributed Caching for Customer Balance",
                "Upgrade Spring Security Authorization and Deprecations",
                "Checkout UI Performance Optimization and Asset Bundling",
                "Resolve Memory Leak in Event Notification Listener",
                "Design Distributed Idempotency Key for Financial Endpoints"
        };

        Squad growth = squads.get(0);
        Squad loyalty = squads.get(1);
        Squad invest = squads.get(2);
        Squad prepaid = squads.get(3);

        User superAdmin = users.superAdmin();
        User tl1 = users.teamLeaders().get(0);
        User tl2 = users.teamLeaders().get(1);
        List<User> cls = users.chapterLeaders();
        List<User> devs = users.developers();

        List<Activity> activitiesToSave = new ArrayList<>();
        List<ActivityReview> reviewsToSave = new ArrayList<>();

        // Generate 13 months: 2025-09 to 2026-09
        List<YearMonth> months = new ArrayList<>();
        YearMonth startMonth = YearMonth.of(2025, 9);
        for (int i = 0; i < 13; i++) {
            months.add(startMonth.plusMonths(i));
        }

        int activityCounter = 0;

        for (int mIndex = 0; mIndex < months.size(); mIndex++) {
            YearMonth ym = months.get(mIndex);
            boolean isRecent = (mIndex >= 11); // August & September 2026

            // Generate 6 activities per month = 78 activities total
            for (int i = 0; i < 6; i++) {
                activityCounter++;
                int day = 3 + (i * 4); // days: 3, 7, 11, 15, 19, 23
                LocalDate activityDate = ym.atDay(Math.min(day, ym.lengthOfMonth()));
                if (activityDate.isAfter(LocalDate.now())) {
                    activityDate = LocalDate.now().minusDays(Math.max(0, 5 - i));
                }
                LocalDateTime createdDate = activityDate.atTime(9, 30 + (i * 5));

                ActivityType activityType = types.get((activityCounter + i) % types.size());
                String title = titles[(activityCounter + i) % titles.length];
                BigDecimal duration = BigDecimal.valueOf(3.0 + ((activityCounter % 5) * 1.5)); // 3.0, 4.5, 6.0, 7.5, 9.0

                // Determine participant: rotate developers, chapter leads, and team leads
                User author;
                Squad assignedSquad;
                User reviewer;

                int participantSlot = (activityCounter + i) % 12;
                if (participantSlot < 8) {
                    // Developer in squad
                    author = devs.get(participantSlot);
                    assignedSquad = (participantSlot < 2) ? growth :
                            (participantSlot < 4) ? loyalty :
                                    (participantSlot < 6) ? invest : prepaid;
                    reviewer = assignedSquad.getChapterLead();
                } else if (participantSlot < 10) {
                    // Chapter Leader logging activity
                    author = cls.get(participantSlot - 8);
                    assignedSquad = (participantSlot == 8) ? growth : loyalty;
                    reviewer = tl1; // Reviewed by Team Lead
                } else {
                    // Team Leader logging activity
                    author = (participantSlot == 10) ? tl1 : tl2;
                    assignedSquad = (participantSlot == 10) ? invest : prepaid;
                    reviewer = superAdmin; // Reviewed by Super Admin
                }

                // Determine Status distribution:
                // Historical months (0-10): Mostly APPROVED, some MODIFIED_APPROVED, few REJECTED
                // Recent months (11-12): PENDING_REVIEW, DRAFT, APPROVED, REJECTED
                ActivityStatus status;
                if (isRecent) {
                    if (mIndex == 12 && i == 5) {
                        status = ActivityStatus.DRAFT;
                    } else if (i % 2 == 0) {
                        status = ActivityStatus.PENDING_REVIEW;
                    } else if (i == 1) {
                        status = ActivityStatus.REJECTED;
                    } else if (i == 3) {
                        status = ActivityStatus.MODIFIED_APPROVED;
                    } else {
                        status = ActivityStatus.APPROVED;
                    }
                } else {
                    if (activityCounter % 10 == 0) {
                        status = ActivityStatus.REJECTED;
                    } else if (activityCounter % 7 == 0) {
                        status = ActivityStatus.MODIFIED_APPROVED;
                    } else {
                        status = ActivityStatus.APPROVED;
                    }
                }

                Activity activity = new Activity();
                activity.setDeveloper(author);
                activity.setSquad(assignedSquad);
                activity.setSquadName(assignedSquad.getName());
                activity.setActivityType(activityType);
                activity.setDate(activityDate);
                activity.setScope(title);
                activity.setDescription(title + " implemented and verified in " + ym.toString() + ".");
                activity.setCreatedDate(createdDate);
                activity.setWeight(activityType.getWeight());

                if (status == ActivityStatus.DRAFT) {
                    activity.setStatus(ActivityStatus.DRAFT);
                    activity.setSubmittedDate(null);
                    activity.setDuration(duration);
                    activity.setPoints(duration.multiply(activityType.getWeight()));
                } else if (status == ActivityStatus.PENDING_REVIEW) {
                    activity.setStatus(ActivityStatus.PENDING_REVIEW);
                    activity.setSubmittedDate(createdDate.plusHours(2));
                    activity.setDuration(duration);
                    activity.setPoints(duration.multiply(activityType.getWeight()));
                } else if (status == ActivityStatus.APPROVED) {
                    activity.setStatus(ActivityStatus.APPROVED);
                    LocalDateTime submitted = createdDate.plusHours(3);
                    activity.setSubmittedDate(submitted);
                    activity.setDuration(duration);
                    activity.setPoints(duration.multiply(activityType.getWeight()));

                    ActivityReview review = new ActivityReview();
                    review.setActivity(activity);
                    review.setReviewer(reviewer);
                    review.setAction(Action.APPROVED);
                    review.setComment("Approved. Task scope delivered with required test cases.");
                    review.setReviewedAt(submitted.plusDays(1).with(LocalTime.of(14, 0)));
                    activity.getReviews().add(review);
                    reviewsToSave.add(review);
                } else if (status == ActivityStatus.MODIFIED_APPROVED) {
                    activity.setStatus(ActivityStatus.MODIFIED_APPROVED);
                    LocalDateTime submitted = createdDate.plusHours(2);
                    activity.setSubmittedDate(submitted);

                    // Duration adjusted down slightly
                    BigDecimal modifiedDuration = duration.multiply(BigDecimal.valueOf(0.8)).setScale(1, RoundingMode.HALF_UP);
                    activity.setDuration(modifiedDuration);
                    activity.setPoints(modifiedDuration.multiply(activityType.getWeight()));

                    ActivityReview review = new ActivityReview();
                    review.setActivity(activity);
                    review.setReviewer(reviewer);
                    review.setAction(Action.MODIFIED);
                    review.setComment("Duration modified from " + duration + " to " + modifiedDuration + " hours to match standard story sizing.");
                    review.setReviewedAt(submitted.plusDays(1).with(LocalTime.of(16, 30)));
                    activity.getReviews().add(review);
                    reviewsToSave.add(review);
                } else { // REJECTED
                    activity.setStatus(ActivityStatus.REJECTED);
                    LocalDateTime submitted = createdDate.plusHours(1);
                    activity.setSubmittedDate(submitted);
                    activity.setDuration(duration);
                    activity.setPoints(duration.multiply(activityType.getWeight()));

                    ActivityReview review = new ActivityReview();
                    review.setActivity(activity);
                    review.setReviewer(reviewer);
                    review.setAction(Action.REJECTED);
                    review.setComment("Rejected: Insufficient unit test coverage or missing deployment documentation.");
                    review.setReviewedAt(submitted.plusDays(2).with(LocalTime.of(11, 15)));
                    activity.getReviews().add(review);
                    reviewsToSave.add(review);
                }

                activitiesToSave.add(activity);
            }
        }

        activityRepository.saveAll(activitiesToSave);
        activityRepository.flush();

        activityReviewRepository.saveAll(reviewsToSave);
        activityReviewRepository.flush();

        log.info("Step 5: Seeded {} Activities and {} Activity Reviews.", activitiesToSave.size(), reviewsToSave.size());
    }

    private record SeedUsersResult(
            User superAdmin,
            List<User> teamLeaders,
            List<User> chapterLeaders,
            List<User> developers
    ) {
    }
}
