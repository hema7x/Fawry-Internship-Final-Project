package com.intern.team_activity_portal.Entity;

import com.intern.team_activity_portal.Enum.Role;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users"

)
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(name = "joined_date", nullable = false)
    private LocalDate joinedDate;


    @Column(nullable = false)
    private Boolean state = true;

    @Enumerated(EnumType.STRING)
    @Column(length = 50, nullable = false)
    private Role role;


    @ManyToMany
    @JoinTable(name = "user_squad", joinColumns = @JoinColumn(name = "user_id")
            , inverseJoinColumns = @JoinColumn(name = "squad_id"))
    private List<Squad> squads = new ArrayList<>();


}
