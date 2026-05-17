package com.example.aikb.infrastructure.config;

import cn.dev33.satoken.stp.StpInterface;
import com.example.aikb.user.domain.SysUser;
import com.example.aikb.user.mapper.SysUserMapper;
import java.util.Collections;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SaTokenRoleProvider implements StpInterface {

    private final SysUserMapper userMapper;

    public SaTokenRoleProvider(SysUserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        return Collections.emptyList();
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        if (loginId == null) {
            return Collections.emptyList();
        }
        SysUser user = userMapper.selectById(Long.valueOf(String.valueOf(loginId)));
        if (user == null || user.getRole() == null) {
            return Collections.emptyList();
        }
        return Collections.singletonList(user.getRole());
    }
}
