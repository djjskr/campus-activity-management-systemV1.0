package com.example.campusactivity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusactivity.aspect.AuditLog;
import com.example.campusactivity.common.Constants;
import com.example.campusactivity.dto.ChangePasswordRequest;
import com.example.campusactivity.dto.LoginRequest;
import com.example.campusactivity.dto.OrganizerApplicationRequest;
import com.example.campusactivity.dto.RegisterRequest;
import com.example.campusactivity.entity.OrganizerApplication;
import com.example.campusactivity.entity.User;
import com.example.campusactivity.exception.BusinessException;
import com.example.campusactivity.mapper.OrganizerApplicationMapper;
import com.example.campusactivity.mapper.UserMapper;
import com.example.campusactivity.security.JwtService;
import com.example.campusactivity.security.LoginUser;
import com.example.campusactivity.security.SecurityUtils;
import com.example.campusactivity.vo.LoginVO;
import com.example.campusactivity.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final OrganizerApplicationMapper organizerApplicationMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    @AuditLog(module = "认证", action = "用户注册")
    public UserVO register(RegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new BusinessException(400, "两次输入的密码不一致");
        }
        Long sameUsername = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.username()));
        if (sameUsername != null && sameUsername > 0) {
            throw new BusinessException(409, "用户名已存在");
        }
        Long sameStudentId = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getStudentId, request.studentId()));
        if (sameStudentId != null && sameStudentId > 0) {
            throw new BusinessException(409, "学号已被注册");
        }

        User user = new User();
        user.setUsername(request.username().trim());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRealName(request.realName().trim());
        user.setStudentId(request.studentId().trim());
        user.setCollegeClub(trimToNull(request.collegeClub()));
        user.setContact(request.contact().trim());
        user.setRole(Constants.Role.STUDENT);
        user.setAccountStatus(Constants.AccountStatus.NORMAL);
        user.setTokenVersion(0);
        userMapper.insert(user);
        return UserVO.from(user);
    }

    @AuditLog(module = "认证", action = "用户登录")
    public LoginVO login(LoginRequest request) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.username()));
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (!Constants.AccountStatus.NORMAL.equals(user.getAccountStatus())) {
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }
        return new LoginVO(jwtService.generateToken(user), UserVO.from(user));
    }

    public UserVO me() {
        LoginUser current = SecurityUtils.requireUser();
        User user = userMapper.selectById(current.id());
        if (user == null) {
            throw new BusinessException(401, "用户不存在或登录已过期");
        }
        return UserVO.from(user);
    }

    @Transactional
    @AuditLog(module = "认证", action = "修改密码")
    public void changePassword(ChangePasswordRequest request) {
        LoginUser current = SecurityUtils.requireUser();
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new BusinessException(400, "两次输入的新密码不一致");
        }
        User user = userMapper.selectById(current.id());
        if (user == null) {
            throw new BusinessException(401, "用户不存在或登录已过期");
        }
        if (!passwordEncoder.matches(request.oldPassword(), user.getPassword())) {
            throw new BusinessException(400, "原密码不正确");
        }
        if (request.oldPassword().equals(request.newPassword())) {
            throw new BusinessException(400, "新密码不能与原密码相同");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setTokenVersion((user.getTokenVersion() == null ? 0 : user.getTokenVersion()) + 1);
        userMapper.updateById(user);
    }

    @Transactional
    @AuditLog(module = "认证", action = "退出登录")
    public void logout() {
        LoginUser current = SecurityUtils.requireUser();
        User user = userMapper.selectById(current.id());
        if (user != null) {
            user.setTokenVersion((user.getTokenVersion() == null ? 0 : user.getTokenVersion()) + 1);
            userMapper.updateById(user);
        }
    }

    @Transactional
    @AuditLog(module = "组织者申请", action = "提交组织者申请")
    public OrganizerApplication applyOrganizer(OrganizerApplicationRequest request) {
        LoginUser current = SecurityUtils.requireUser();
        User user = userMapper.selectById(current.id());
        if (user == null) {
            throw new BusinessException(401, "用户不存在或登录已过期");
        }
        if (Constants.Role.ADMIN.equals(user.getRole())) {
            throw new BusinessException(400, "管理员账号不参与组织者申请");
        }
        if (Constants.Role.ORGANIZER.equals(user.getRole())) {
            throw new BusinessException(400, "当前账号已经是活动组织者");
        }
        Long pending = organizerApplicationMapper.selectCount(new LambdaQueryWrapper<OrganizerApplication>()
                .eq(OrganizerApplication::getUserId, current.id())
                .eq(OrganizerApplication::getStatus, Constants.ApplicationStatus.PENDING));
        if (pending != null && pending > 0) {
            throw new BusinessException(409, "已有待审批的组织者申请，请等待管理员处理");
        }
        OrganizerApplication application = new OrganizerApplication();
        application.setUserId(current.id());
        application.setCollegeClub(request.collegeClub().trim());
        application.setContact(request.contact().trim());
        application.setReason(request.reason().trim());
        application.setStatus(Constants.ApplicationStatus.PENDING);
        organizerApplicationMapper.insert(application);
        return application;
    }

    public OrganizerApplication myLatestApplication() {
        LoginUser current = SecurityUtils.requireUser();
        OrganizerApplication application = organizerApplicationMapper.selectOne(
                new LambdaQueryWrapper<OrganizerApplication>()
                        .eq(OrganizerApplication::getUserId, current.id())
                        .orderByDesc(OrganizerApplication::getCreatedAt)
                        .last("LIMIT 1"));
        return application;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
