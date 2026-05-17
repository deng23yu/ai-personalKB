package com.example.aikb.user.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.aikb.common.exception.BusinessException;
import com.example.aikb.common.exception.ErrorCode;
import com.example.aikb.user.api.dto.LoginRequest;
import com.example.aikb.user.api.dto.LoginResponse;
import com.example.aikb.user.api.dto.RegisterRequest;
import com.example.aikb.user.api.dto.UserResponse;
import com.example.aikb.user.domain.SysUser;
import com.example.aikb.user.domain.UserRole;
import com.example.aikb.user.domain.UserStatus;
import com.example.aikb.user.mapper.SysUserMapper;
import com.example.aikb.user.service.AuthService;
import java.time.LocalDateTime;
import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper userMapper;

    public AuthServiceImpl(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserResponse register(RegisterRequest request) {
        String username = normalizeRequired(request.getUsername());
        String email = normalizeEmail(request.getEmail());
        String nickname = normalizeOptional(request.getNickname());

        if (existsByUsername(username)) {
            throw new BusinessException(ErrorCode.CONFLICT, "Username already exists");
        }
        if (StringUtils.hasText(email) && existsByEmail(email)) {
            throw new BusinessException(ErrorCode.CONFLICT, "Email already exists");
        }

        LocalDateTime now = LocalDateTime.now();
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(BCrypt.hashpw(request.getPassword(), BCrypt.gensalt()));
        user.setNickname(StringUtils.hasText(nickname) ? nickname : username);
        user.setRole(UserRole.USER);
        user.setStatus(UserStatus.NORMAL);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        user.setDeleted(0);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ErrorCode.CONFLICT, "Username or email already exists");
        }
        return UserResponse.from(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginResponse login(LoginRequest request) {
        SysUser user = findByAccount(normalizeRequired(request.getAccount()));
        if (user == null || !BCrypt.checkpw(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid account or password");
        }
        if (!UserStatus.NORMAL.equals(user.getStatus())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "User is disabled");
        }

        LocalDateTime now = LocalDateTime.now();
        user.setLastLoginAt(now);
        user.setUpdatedAt(now);
        userMapper.updateById(user);

        StpUtil.login(user.getId());
        return new LoginResponse(StpUtil.getTokenName(), StpUtil.getTokenValue(), UserResponse.from(user));
    }

    @Override
    public void logout() {
        if (StpUtil.isLogin()) {
            StpUtil.logout();
        }
    }

    @Override
    public UserResponse currentUser() {
        return UserResponse.from(requireCurrentUser());
    }

    private SysUser requireCurrentUser() {
        long userId = StpUtil.getLoginIdAsLong();
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            StpUtil.logout();
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Login user no longer exists");
        }
        if (!UserStatus.NORMAL.equals(user.getStatus())) {
            StpUtil.logout();
            throw new BusinessException(ErrorCode.FORBIDDEN, "User is disabled");
        }
        return user;
    }

    private boolean existsByUsername(String username) {
        return userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username)) > 0;
    }

    private boolean existsByEmail(String email) {
        return userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getEmail, email)) > 0;
    }

    private SysUser findByAccount(String account) {
        String normalizedAccount = account.contains("@") ? normalizeEmail(account) : account;
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, normalizedAccount);
        if (StringUtils.hasText(normalizedAccount) && normalizedAccount.contains("@")) {
            wrapper.or().eq(SysUser::getEmail, normalizedAccount);
        }
        return userMapper.selectOne(wrapper.last("LIMIT 1"));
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

    private String normalizeEmail(String value) {
        String normalized = normalizeOptional(value);
        return normalized == null ? null : normalized.toLowerCase(Locale.ROOT);
    }
}
