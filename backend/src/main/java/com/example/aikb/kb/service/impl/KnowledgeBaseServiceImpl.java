package com.example.aikb.kb.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.aikb.common.api.PageResponse;
import com.example.aikb.common.exception.BusinessException;
import com.example.aikb.common.exception.ErrorCode;
import com.example.aikb.kb.api.dto.KnowledgeBaseCreateRequest;
import com.example.aikb.kb.api.dto.KnowledgeBaseQueryRequest;
import com.example.aikb.kb.api.dto.KnowledgeBaseResponse;
import com.example.aikb.kb.api.dto.KnowledgeBaseUpdateRequest;
import com.example.aikb.kb.domain.KnowledgeBase;
import com.example.aikb.kb.domain.KnowledgeBaseStatus;
import com.example.aikb.kb.domain.KnowledgeBaseVisibility;
import com.example.aikb.kb.mapper.KnowledgeBaseMapper;
import com.example.aikb.kb.service.KnowledgeBaseService;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class KnowledgeBaseServiceImpl implements KnowledgeBaseService {

    private final KnowledgeBaseMapper knowledgeBaseMapper;

    public KnowledgeBaseServiceImpl(KnowledgeBaseMapper knowledgeBaseMapper) {
        this.knowledgeBaseMapper = knowledgeBaseMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeBaseResponse create(KnowledgeBaseCreateRequest request) {
        Long userId = currentUserId();
        LocalDateTime now = LocalDateTime.now();

        KnowledgeBase knowledgeBase = new KnowledgeBase();
        knowledgeBase.setUserId(userId);
        knowledgeBase.setName(normalizeRequired(request.getName()));
        knowledgeBase.setDescription(normalizeOptional(request.getDescription()));
        knowledgeBase.setVisibility(KnowledgeBaseVisibility.PRIVATE);
        knowledgeBase.setStatus(KnowledgeBaseStatus.NORMAL);
        knowledgeBase.setDocumentCount(0);
        knowledgeBase.setQuestionCount(0L);
        knowledgeBase.setCreatedAt(now);
        knowledgeBase.setUpdatedAt(now);
        knowledgeBase.setDeleted(0);
        knowledgeBaseMapper.insert(knowledgeBase);

        return KnowledgeBaseResponse.from(knowledgeBase);
    }

    @Override
    public PageResponse<KnowledgeBaseResponse> listMine(KnowledgeBaseQueryRequest request) {
        Long userId = currentUserId();
        long pageNo = request.getPageNo();
        long pageSize = request.getPageSize();
        String keyword = normalizeOptional(request.getKeyword());

        LambdaQueryWrapper<KnowledgeBase> wrapper = new LambdaQueryWrapper<KnowledgeBase>()
                .eq(KnowledgeBase::getUserId, userId)
                .eq(KnowledgeBase::getStatus, KnowledgeBaseStatus.NORMAL)
                .like(StringUtils.hasText(keyword), KnowledgeBase::getName, keyword)
                .orderByDesc(KnowledgeBase::getUpdatedAt);

        Page<KnowledgeBase> page = knowledgeBaseMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        List<KnowledgeBaseResponse> items = page.getRecords().stream()
                .map(KnowledgeBaseResponse::from)
                .toList();
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), items);
    }

    @Override
    public KnowledgeBaseResponse detail(Long kbId) {
        return KnowledgeBaseResponse.from(requireOwnedKnowledgeBase(kbId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeBaseResponse update(Long kbId, KnowledgeBaseUpdateRequest request) {
        KnowledgeBase knowledgeBase = requireOwnedKnowledgeBase(kbId);
        knowledgeBase.setName(normalizeRequired(request.getName()));
        knowledgeBase.setDescription(normalizeOptional(request.getDescription()));
        knowledgeBase.setUpdatedAt(LocalDateTime.now());
        knowledgeBaseMapper.updateById(knowledgeBase);
        return KnowledgeBaseResponse.from(knowledgeBase);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long kbId) {
        Long userId = currentUserId();
        int updated = knowledgeBaseMapper.update(null, new LambdaUpdateWrapper<KnowledgeBase>()
                .eq(KnowledgeBase::getId, kbId)
                .eq(KnowledgeBase::getUserId, userId)
                .eq(KnowledgeBase::getStatus, KnowledgeBaseStatus.NORMAL)
                .set(KnowledgeBase::getStatus, KnowledgeBaseStatus.DELETED)
                .set(KnowledgeBase::getDeleted, 1)
                .set(KnowledgeBase::getUpdatedAt, LocalDateTime.now()));
        if (updated == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Knowledge base not found");
        }
        return true;
    }

    private KnowledgeBase requireOwnedKnowledgeBase(Long kbId) {
        KnowledgeBase knowledgeBase = knowledgeBaseMapper.selectOne(new LambdaQueryWrapper<KnowledgeBase>()
                .eq(KnowledgeBase::getId, kbId)
                .eq(KnowledgeBase::getUserId, currentUserId())
                .eq(KnowledgeBase::getStatus, KnowledgeBaseStatus.NORMAL)
                .last("LIMIT 1"));
        if (knowledgeBase == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Knowledge base not found");
        }
        return knowledgeBase;
    }

    private Long currentUserId() {
        return StpUtil.getLoginIdAsLong();
    }

    private String normalizeRequired(String value) {
        String normalized = normalizeOptional(value);
        if (!StringUtils.hasText(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST);
        }
        return normalized;
    }

    private String normalizeOptional(String value) {
        String normalized = value == null ? null : value.trim();
        return StringUtils.hasText(normalized) ? normalized : null;
    }
}
