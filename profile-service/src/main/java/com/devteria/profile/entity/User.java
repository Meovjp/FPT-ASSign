package com.devteria.profile.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", length = 100)
    String id;

    @Column(unique = true, nullable = false)
    String username;

    @Column(nullable = false)
    String password; // Sẽ lưu Hash BCrypt

    @Column(unique = true, nullable = false)
    String email;

    // Hibernate sẽ tự động tạo bảng 'user_roles' với 2 cột: user_id và role
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id")
    )
    @Column(name = "role")
    @Builder.Default
    Set<String> roles = new HashSet<>();

    // Helper methods giúp check quyền nhanh trong code logic
    public boolean hasRole(String roleName) {
        return roles != null && roles.contains(roleName);
    }
    @Column(nullable = false)
    @Builder.Default
    boolean enabled = true;

    @Builder.Default
    boolean accountNonLocked = true;

    @Builder.Default
    boolean credentialsNonExpired = true;

    @Builder.Default
    private boolean emailVerified = true;
}
