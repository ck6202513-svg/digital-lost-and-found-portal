package com.campus.lostfound.repository;

import com.campus.lostfound.entity.AdminProfile;
import com.campus.lostfound.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AdminProfileRepository extends JpaRepository<AdminProfile, Long> {
    Optional<AdminProfile> findByUser(User user);
    boolean existsByEmployeeCode(String employeeCode);
}
