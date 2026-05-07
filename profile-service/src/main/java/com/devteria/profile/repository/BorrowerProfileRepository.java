package com.devteria.profile.repository;

import com.devteria.profile.entity.ApprovalStatus;
import com.devteria.profile.entity.BorrowerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BorrowerProfileRepository extends JpaRepository<BorrowerProfile, String> {

    Optional<BorrowerProfile> findByUserId(String userId);

    Optional<BorrowerProfile> findByProcessInstanceId(String processInstanceId);

    List<BorrowerProfile> findByStatus(ApprovalStatus status);

    boolean existsByUserId(String userId);
}