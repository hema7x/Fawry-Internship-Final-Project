package com.intern.team_activity_portal.Entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "squads")
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class Squad {

    @Column(name = "deleted", nullable = false)
    Boolean deleted = false;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;
    @Column(nullable = false)
    private String name;
    @ManyToMany(mappedBy = "squads")
    private List<User> users = new ArrayList<>();
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chapter_lead_id", nullable = false)
    private User chapterLead;

    public void clearUsers() {
        for (User user : new ArrayList<>(users)) {
            user.getSquads().remove(this);
        }
        users.clear();
    }

}
