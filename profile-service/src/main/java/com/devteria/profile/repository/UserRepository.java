package com.devteria.profile.repository;

import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.devteria.profile.entity.User;

@Repository
public interface UserRepository extends JpaRepository<User, String> {

    @EntityGraph(attributePaths = "roles")
    Optional<User> findByUsername(String username);

    @EntityGraph(attributePaths = "roles")
    Optional<User> findByEmail(String email);

    @EntityGraph(attributePaths = "roles")
    Optional<User> findById(String id);

    @Query("select distinct u.username from User u join u.roles r where r = :role")
    List<String> findUsernamesByRole(@Param("role") String role);

    @Query("""
    select u from User u
    where lower(u.username) like lower(concat('%', :keyword, '%'))
       or lower(u.email) like lower(concat('%', :keyword, '%'))
""")
    Page<User> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);
}