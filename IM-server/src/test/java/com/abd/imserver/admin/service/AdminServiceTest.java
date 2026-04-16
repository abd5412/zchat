package com.abd.imserver.admin.service;

import com.abd.imserver.admin.repository.AdminDashboardRepository;
import com.abd.imserver.admin.repository.AdminRepository;
import com.abd.imserver.common.BusinessException;
import com.abd.imserver.im.OnlineUserManager;
import com.abd.imserver.user.model.UserProfile;
import com.abd.imserver.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private AdminDashboardRepository dashboardRepository;
    @Mock
    private AdminRepository adminRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private OnlineUserManager onlineUserManager;

    @Test
    void getDashboardAggregatesMetrics() {
        AdminService service = new AdminService(dashboardRepository, adminRepository, userRepository, onlineUserManager);
        Map<String, Integer> sourceCounts = new HashMap<String, Integer>();
        sourceCounts.put("Web", 2);
        sourceCounts.put("Android", 1);
        when(onlineUserManager.getCurrentOnlineCount()).thenReturn(4);
        when(onlineUserManager.getPeakOnlineUsersToday()).thenReturn(6);
        when(onlineUserManager.getNewUsersTodayCount()).thenReturn(3L);
        when(onlineUserManager.getOnlineSourceCounts()).thenReturn(sourceCounts);
        when(dashboardRepository.countDailyMessages()).thenReturn(20L);
        when(dashboardRepository.hourlyMessageTrend()).thenReturn(Collections.<Map<String, Object>>emptyList());
        when(adminRepository.countActiveAdmins()).thenReturn(2L);
        when(dashboardRepository.countTotalUsers()).thenReturn(100L);

        Map<String, Object> result = service.getDashboard();

        assertEquals(4, result.get("onlineUsers"));
        assertEquals(6, result.get("peakOnlineUsers"));
        List<Map<String, Object>> stats = (List<Map<String, Object>>) result.get("sourceStats");
        assertEquals(50, stats.get(0).get("percent"));
    }

    @Test
    void listUsersFormatsRoleAndStatus() {
        AdminService service = new AdminService(dashboardRepository, adminRepository, userRepository, onlineUserManager);
        Map<String, Object> row = new HashMap<String, Object>();
        row.put("id", 7L);
        row.put("display_name", "");
        row.put("phone", "138");
        row.put("email", "user@test.com");
        row.put("status", (short) 1);
        row.put("admin_role", (short) 2);
        row.put("last_login_at", Timestamp.from(Instant.parse("2026-04-16T02:30:00Z")));
        when(dashboardRepository.listUsers("user")).thenReturn(Arrays.<Map<String, Object>>asList(row));
        when(onlineUserManager.isUserOnline(7L)).thenReturn(true);

        List<Map<String, Object>> result = service.listUsers("user");

        assertEquals("user@test.com", result.get(0).get("name"));
        assertEquals("在线", result.get(0).get("status"));
        assertEquals("超级管理员", result.get(0).get("role"));
    }

    @Test
    void updateAdminRoleRejectsRemovingOwnAdminPermission() {
        AdminService service = new AdminService(dashboardRepository, adminRepository, userRepository, onlineUserManager);
        when(userRepository.findById(9L)).thenReturn(Optional.of(new UserProfile(9L, "a@test.com", "h", "A", "", "", (short) 1, null, null, null)));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.updateAdminRole(9L, false, null, 9L));

        assertEquals("不能移除自己的管理员权限", ex.getMessage());
    }

    @Test
    void updateAdminRoleUpsertsWhenEnabled() {
        AdminService service = new AdminService(dashboardRepository, adminRepository, userRepository, onlineUserManager);
        when(userRepository.findById(9L)).thenReturn(Optional.of(new UserProfile(9L, "a@test.com", "h", "A", "", "", (short) 1, null, null, null)));

        service.updateAdminRole(9L, true, null, 1L);

        verify(adminRepository).upsertAdmin(9L, (short) 1);
    }
}
