package com.tomatolive.db;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private String name;

    @Column(unique = true)
    private String email;

    @Column(nullable = false)
    private int riderCapacity = 2;

    @Column(nullable = false)
    private int activeRiderOrders = 0;

    @Column(nullable = false)
    private Instant createdAt;

    public UserEntity() {}

    public UserEntity(UUID id, Role role, String name, String email, int riderCapacity) {
        this.id = id;
        this.role = role;
        this.name = name;
        this.email = email;
        this.riderCapacity = riderCapacity;
        this.activeRiderOrders = 0;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Role getRole() { return role; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public int getRiderCapacity() { return riderCapacity; }
    public int getActiveRiderOrders() { return activeRiderOrders; }
    public Instant getCreatedAt() { return createdAt; }

    public void setActiveRiderOrders(int activeRiderOrders) {
        this.activeRiderOrders = activeRiderOrders;
    }
}