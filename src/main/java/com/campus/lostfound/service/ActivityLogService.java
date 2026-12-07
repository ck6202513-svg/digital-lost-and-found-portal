package com.campus.lostfound.service;

import com.campus.lostfound.entity.ActivityLog;
import com.campus.lostfound.entity.User;
import com.campus.lostfound.repository.ActivityLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    public ActivityLogService(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    @Transactional
    public void log(User user, String actionType, String entityType, Long entityId, String description, String ipAddress) {
        ActivityLog log = new ActivityLog();
        log.setUser(user);
        log.setActionType(actionType);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDescription(description != null && description.length() > 490 ? description.substring(0, 490) : description);
        log.setIpAddress(ipAddress);
        activityLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public List<ActivityLog> getRecentSystemActivities() {
        return activityLogRepository.findTop12ByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<ActivityLog> getUserActivities(User user) {
        return activityLogRepository.findTop15ByUserOrderByCreatedAtDesc(user);
    }
}
