package com.abd.imserver.admin.service;

import com.abd.imserver.admin.repository.AdminDashboardRepository;
import com.abd.imserver.admin.repository.AdminRepository;
import com.abd.imserver.common.BusinessException;
import com.abd.imserver.im.OnlineUserManager;
import com.abd.imserver.user.model.UserProfile;
import com.abd.imserver.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    private final AdminDashboardRepository dashboardRepository;
    private final AdminRepository adminRepository;
    private final UserRepository userRepository;
    private final OnlineUserManager onlineUserManager;

    public AdminService(
            AdminDashboardRepository dashboardRepository,
            AdminRepository adminRepository,
            UserRepository userRepository,
            OnlineUserManager onlineUserManager
    ) {
        this.dashboardRepository = dashboardRepository;
        this.adminRepository = adminRepository;
        this.userRepository = userRepository;
        this.onlineUserManager = onlineUserManager;
    }

    public Map<String, Object> getDashboard() {
        Map<String, Object> result = new HashMap<String, Object>();
        int onlineUsers = onlineUserManager.getCurrentOnlineCount();
        int peakOnlineUsers = onlineUserManager.getPeakOnlineUsersToday();
        long dailyMessages = dashboardRepository.countDailyMessages();
        long newUsersToday = onlineUserManager.getNewUsersTodayCount();

        result.put("onlineUsers", onlineUsers);
        result.put("peakOnlineUsers", peakOnlineUsers);
        result.put("dailyMessages", dailyMessages);
        result.put("newUsersToday", newUsersToday);

        List<Map<String, Object>> trend = dashboardRepository.hourlyMessageTrend();
        result.put("trend", trend);

        result.put("sourceStats", buildSourceStats(onlineUserManager.getOnlineSourceCounts(), onlineUsers));

        result.put("adminCount", adminRepository.countActiveAdmins());
        result.put("totalUsers", dashboardRepository.countTotalUsers());
        return result;
    }

    public List<Map<String, Object>> listUsers(String keyword) {
        List<Map<String, Object>> rows = dashboardRepository.listUsers(keyword);
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();

        for (Map<String, Object> row : rows) {
            Map<String, Object> user = new HashMap<String, Object>();
            Long userId = ((Number) row.get("id")).longValue();
            String displayName = valueOf(row.get("display_name"));
            String phone = valueOf(row.get("phone"));
            String email = valueOf(row.get("email"));
            Short status = ((Number) row.get("status")).shortValue();
            Object adminRoleObj = row.get("admin_role");

            user.put("id", userId);
            user.put("name", displayName == null || displayName.isEmpty() ? email : displayName);
            user.put("mobile", phone);
            user.put("email", email);
            user.put("status", status == 1 ? (onlineUserManager.isUserOnline(userId) ? "在线" : "离线") : "禁用");
            user.put("statusCode", status);
            user.put("lastActiveAt", formatOffsetDateTime(row.get("last_login_at")));
            user.put("isAdmin", adminRoleObj != null);
            user.put("role", adminRoleObj == null ? "普通用户" : roleName(((Number) adminRoleObj).shortValue()));
            result.add(user);
        }

        return result;
    }

    public void updateUserStatus(Long userId, Short status) {
        userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "用户不存在"));
        dashboardRepository.updateUserStatus(userId, status);
    }

    public void updateAdminRole(Long userId, boolean isAdmin, Short role, Long operatorUserId) {
        UserProfile user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "用户不存在"));

        if (operatorUserId.equals(user.getId()) && !isAdmin) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "不能移除自己的管理员权限");
        }

        if (isAdmin) {
            adminRepository.upsertAdmin(userId, role == null ? (short) 1 : role);
            return;
        }

        adminRepository.deactivateAdmin(userId);
    }

    private List<Map<String, Object>> buildSourceStats(Map<String, Integer> sourceCounts, int onlineUsers) {
        List<Map<String, Object>> sourceStats = new ArrayList<Map<String, Object>>();
        sourceStats.add(sourceStat("网页端", "Web", sourceCounts, onlineUsers));
        sourceStats.add(sourceStat("安卓端", "Android", sourceCounts, onlineUsers));
        sourceStats.add(sourceStat("iOS端", "iOS", sourceCounts, onlineUsers));
        sourceStats.add(sourceStat("桌面端", "Desktop", sourceCounts, onlineUsers));
        return sourceStats;
    }

    private Map<String, Object> sourceStat(String displayName, String sourceKey, Map<String, Integer> sourceCounts, int onlineUsers) {
        int count = sourceCounts.getOrDefault(sourceKey, 0);
        int percent = onlineUsers == 0 ? 0 : (int) Math.round((double) count * 100 / onlineUsers);
        return item(displayName, percent);
    }

    private Map<String, Object> item(String name, int percent) {
        Map<String, Object> item = new HashMap<String, Object>();
        item.put("name", name);
        item.put("percent", percent);
        return item;
    }

    private String roleName(Short role) {
        if (role != null && role == 2) {
            return "超级管理员";
        }
        return "管理员";
    }

    private String formatOffsetDateTime(Object timeValue) {
        if (timeValue == null) {
            return "-";
        }
        if (timeValue instanceof OffsetDateTime) {
            return ((OffsetDateTime) timeValue).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        }
        if (timeValue instanceof Timestamp) {
            OffsetDateTime time = ((Timestamp) timeValue).toInstant().atZone(ZoneId.systemDefault()).toOffsetDateTime();
            return time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        }
        return String.valueOf(timeValue);
    }

    private String valueOf(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
