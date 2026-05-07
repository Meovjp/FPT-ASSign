package com.devteria.profile.entity;

import java.time.LocalDate;

import jakarta.persistence.*;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Entity
@Table(name = "profiles")
public class Profile {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String profileId;

    // Lưu User ID làm khóa tham chiếu đồng bộ
    @Column(nullable = false, unique = true)
    String userId;

    String firstName;
    String lastName;
    LocalDate dob;
}
