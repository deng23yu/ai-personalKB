package com.example.aikb.admin.api;

import cn.dev33.satoken.stp.StpUtil;
import com.example.aikb.admin.api.dto.AdminAiLogQueryRequest;
import com.example.aikb.admin.api.dto.AdminAiLogResponse;
import com.example.aikb.admin.api.dto.AdminDocTaskQueryRequest;
import com.example.aikb.admin.api.dto.AdminDocTaskResponse;
import com.example.aikb.admin.api.dto.AdminDocumentQueryRequest;
import com.example.aikb.admin.api.dto.AdminDocumentResponse;
import com.example.aikb.admin.api.dto.AdminSearchIndexRebuildResponse;
import com.example.aikb.admin.api.dto.AdminSearchIndexResponse;
import com.example.aikb.admin.api.dto.AdminUsageQueryRequest;
import com.example.aikb.admin.api.dto.AdminUsageResponse;
import com.example.aikb.admin.api.dto.AdminUserQueryRequest;
import com.example.aikb.admin.api.dto.AdminUserResponse;
import com.example.aikb.admin.api.dto.AdminUserStatusRequest;
import com.example.aikb.admin.service.AdminService;
import com.example.aikb.common.api.ApiResponse;
import com.example.aikb.common.api.PageResponse;
import com.example.aikb.user.domain.UserRole;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public ApiResponse<PageResponse<AdminUserResponse>> listUsers(
            @Valid @ModelAttribute AdminUserQueryRequest request) {
        checkAdmin();
        return ApiResponse.success(adminService.listUsers(request));
    }

    @PutMapping("/users/{userId}/status")
    public ApiResponse<Boolean> updateUserStatus(
            @PathVariable Long userId,
            @Valid @RequestBody AdminUserStatusRequest request) {
        checkAdmin();
        return ApiResponse.success(adminService.updateUserStatus(userId, request.getStatus()));
    }

    @GetMapping("/documents")
    public ApiResponse<PageResponse<AdminDocumentResponse>> listDocuments(
            @Valid @ModelAttribute AdminDocumentQueryRequest request) {
        checkAdmin();
        return ApiResponse.success(adminService.listDocuments(request));
    }

    @GetMapping("/doc-tasks")
    public ApiResponse<PageResponse<AdminDocTaskResponse>> listDocTasks(
            @Valid @ModelAttribute AdminDocTaskQueryRequest request) {
        checkAdmin();
        return ApiResponse.success(adminService.listDocTasks(request));
    }

    @GetMapping("/ai-logs")
    public ApiResponse<PageResponse<AdminAiLogResponse>> listAiLogs(
            @Valid @ModelAttribute AdminAiLogQueryRequest request) {
        checkAdmin();
        return ApiResponse.success(adminService.listAiLogs(request));
    }

    @GetMapping("/usages")
    public ApiResponse<PageResponse<AdminUsageResponse>> listDailyUsages(
            @Valid @ModelAttribute AdminUsageQueryRequest request) {
        checkAdmin();
        return ApiResponse.success(adminService.listDailyUsages(request));
    }

    @PostMapping("/documents/{documentId}/retry")
    public ApiResponse<Boolean> retryDocument(@PathVariable Long documentId) {
        checkAdmin();
        return ApiResponse.success(adminService.retryDocument(documentId));
    }

    @GetMapping("/search-index")
    public ApiResponse<AdminSearchIndexResponse> searchIndexStatus() {
        checkAdmin();
        return ApiResponse.success(adminService.searchIndexStatus());
    }

    @PostMapping("/search-index/rebuild")
    public ApiResponse<AdminSearchIndexRebuildResponse> rebuildSearchIndex() {
        checkAdmin();
        return ApiResponse.success(adminService.rebuildSearchIndex());
    }

    private void checkAdmin() {
        StpUtil.checkRole(UserRole.ADMIN);
    }
}
