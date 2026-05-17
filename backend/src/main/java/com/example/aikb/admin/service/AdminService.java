package com.example.aikb.admin.service;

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
import com.example.aikb.common.api.PageResponse;

public interface AdminService {

    PageResponse<AdminUserResponse> listUsers(AdminUserQueryRequest request);

    boolean updateUserStatus(Long userId, String status);

    PageResponse<AdminDocumentResponse> listDocuments(AdminDocumentQueryRequest request);

    PageResponse<AdminDocTaskResponse> listDocTasks(AdminDocTaskQueryRequest request);

    PageResponse<AdminAiLogResponse> listAiLogs(AdminAiLogQueryRequest request);

    PageResponse<AdminUsageResponse> listDailyUsages(AdminUsageQueryRequest request);

    boolean retryDocument(Long documentId);

    AdminSearchIndexResponse searchIndexStatus();

    AdminSearchIndexRebuildResponse rebuildSearchIndex();
}
