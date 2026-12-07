package com.campus.lostfound.repository;

import com.campus.lostfound.entity.ActivityLog;
import com.campus.lostfound.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {
    @EntityGraph(attributePaths = {"user"})
    List<ActivityLog> findTop12ByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"user"})
    List<ActivityLog> findTop15ByUserOrderByCreatedAtDesc(User user);
}
