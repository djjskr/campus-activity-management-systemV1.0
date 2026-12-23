package com.example.campusactivity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.campusactivity.aspect.AuditLog;
import com.example.campusactivity.common.Constants;
import com.example.campusactivity.common.PageResult;
import com.example.campusactivity.dto.ApplicationReviewRequest;
import com.example.campusactivity.dto.CategoryRequest;
import com.example.campusactivity.entity.Activity;
import com.example.campusactivity.entity.ActivityCategory;
import com.example.campusactivity.entity.OperationLog;
import com.example.campusactivity.entity.OrganizerApplication;
import com.example.campusactivity.entity.User;
import com.example.campusactivity.exception.BusinessException;
import com.example.campusactivity.mapper.ActivityCategoryMapper;
import com.example.campusactivity.mapper.ActivityMapper;
import com.example.campusactivity.mapper.OperationLogMapper;
import com.example.campusactivity.mapper.OrganizerApplicationMapper;
import com.example.campusactivity.mapper.UserMapper;
import com.example.campusactivity.security.LoginUser;
import com.example.campusactivity.security.SecurityUtils;
import com.example.campusactivity.vo.OrganizerApplicationVO;
import com.example.campusactivity.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserMapper userMapper;
    private final OrganizerApplicationMapper organizerApplicationMapper;
    private final ActivityCategoryMapper categoryMapper;
    private final ActivityMapper activityMapper;
    private final OperationLogMapper operationLogMapper;
    private final NotificationService notificationService;

    public PageResult<OrganizerApplicationVO> pageApplications(String status, long page, long size) {
        LambdaQueryWrapper<OrganizerApplication> wrapper = new LambdaQueryWrapper<OrganizerApplication>()
                .eq(StringUtils.hasText(status), OrganizerApplication::getStatus, status)
                .orderByDesc(OrganizerApplication::getCreatedAt);
        Page<OrganizerApplication> result = organizerApplicationMapper.selectPage(new Page<>(page, size), wrapper);
        List<OrganizerApplicationVO> records = new ArrayList<>();
        for (OrganizerApplication application : result.getRecords()) {
            records.add(toApplicationVO(application));
        }
        return PageResult.of(result, records);
    }

    @Transactional
    @AuditLog(module = "后台管理", action = "审批组织者申请")
    public OrganizerApplicationVO reviewApplication(Long id, ApplicationReviewRequest request) {
        LoginUser current = SecurityUtils.requireUser();
        OrganizerApplication application = organizerApplicationMapper.selectById(id);
        if (application == null) {
            throw new BusinessException(404, "组织者申请不存在");
        }
        if (!Constants.ApplicationStatus.PENDING.equals(application.getStatus())) {
            throw new BusinessException(409, "该申请已处理，不能重复审批");
        }
        User applicant = userMapper.selectById(application.getUserId());
        if (applicant == null) {
            throw new BusinessException(400, "申请人账号不存在");
        }
        boolean approved = Constants.ApplicationStatus.APPROVED.equals(request.status());
        if (!approved && !StringUtils.hasText(request.rejectReason())) {
            throw new BusinessException(400, "驳回申请时必须填写原因");
        }
        application.setStatus(request.status());
        application.setReviewerId(current.id());
        application.setReviewedAt(LocalDateTime.now());
        if (approved) {
            application.setRejectReason(null);
            applicant.setRole(Constants.Role.ORGANIZER);
            userMapper.updateById(applicant);
            notificationService.create(
                    applicant.getId(),
                    Constants.NotificationType.ORGANIZER_APPROVED,
                    "组织者申请已通过",
                    "你的活动组织者申请已通过，现在可以发布和管理活动了。",
                    null,
                    application.getId(),
                    null
            );
        } else {
            application.setRejectReason(request.rejectReason().trim());
            notificationService.create(
                    applicant.getId(),
                    Constants.NotificationType.ORGANIZER_REJECTED,
                    "组织者申请未通过",
                    "你的活动组织者申请未通过，原因：" + request.rejectReason().trim(),
                    null,
                    application.getId(),
                    null
            );
        }
        organizerApplicationMapper.updateById(application);
        return toApplicationVO(application);
    }

    public List<ActivityCategory> listCategories(boolean onlyEnabled) {
        LambdaQueryWrapper<ActivityCategory> wrapper = new LambdaQueryWrapper<ActivityCategory>()
                .eq(onlyEnabled, ActivityCategory::getEnabled, true)
                .orderByAsc(ActivityCategory::getSortOrder)
                .orderByAsc(ActivityCategory::getId);
        return categoryMapper.selectList(wrapper);
    }

    @Transactional
    @AuditLog(module = "后台管理", action = "新增活动分类")
    public ActivityCategory createCategory(CategoryRequest request) {
        String name = request.name().trim();
        Long exists = categoryMapper.selectCount(new LambdaQueryWrapper<ActivityCategory>()
                .eq(ActivityCategory::getName, name));
        if (exists != null && exists > 0) {
            throw new BusinessException(409, "分类名称已存在");
        }
        ActivityCategory category = new ActivityCategory();
        category.setName(name);
        category.setDescription(request.description() == null ? null : request.description().trim());
        category.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        category.setEnabled(request.enabled() == null || request.enabled());
        categoryMapper.insert(category);
        return category;
    }

    @Transactional
    @AuditLog(module = "后台管理", action = "编辑活动分类")
    public ActivityCategory updateCategory(Long id, CategoryRequest request) {
        ActivityCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(404, "分类不存在");
        }
        String name = request.name().trim();
        Long duplicate = categoryMapper.selectCount(new LambdaQueryWrapper<ActivityCategory>()
                .eq(ActivityCategory::getName, name)
                .ne(ActivityCategory::getId, id));
        if (duplicate != null && duplicate > 0) {
            throw new BusinessException(409, "分类名称已存在");
        }
        category.setName(name);
        category.setDescription(request.description() == null ? null : request.description().trim());
        category.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        if (request.enabled() != null) {
            category.setEnabled(request.enabled());
        }
        categoryMapper.updateById(category);
        return category;
    }

    @Transactional
    @AuditLog(module = "后台管理", action = "删除活动分类")
    public void deleteCategory(Long id) {
        ActivityCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(404, "分类不存在");
        }
        Long count = activityMapper.selectCount(new LambdaQueryWrapper<Activity>()
                .eq(Activity::getCategoryId, id));
        if (count != null && count > 0) {
            throw new BusinessException(409, "该分类下已有活动，不能直接删除，可先停用或迁移活动");
        }
        categoryMapper.deleteById(id);
    }

    public PageResult<UserVO> pageUsers(String keyword, String role, String status, long page, long size) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(StringUtils.hasText(role), User::getRole, role)
                .eq(StringUtils.hasText(status), User::getAccountStatus, status)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(User::getUsername, keyword)
                        .or().like(User::getRealName, keyword)
                        .or().like(User::getStudentId, keyword))
                .orderByDesc(User::getCreatedAt);
        Page<User> result = userMapper.selectPage(new Page<>(page, size), wrapper);
        List<UserVO> records = result.getRecords().stream().map(UserVO::from).toList();
        return PageResult.of(result, records);
    }

    @Transactional
    @AuditLog(module = "后台管理", action = "修改用户账号状态")
    public UserVO updateUserStatus(Long id, String accountStatus) {
        LoginUser current = SecurityUtils.requireUser();
        if (current.id().equals(id)) {
            throw new BusinessException(400, "不能修改自己的账号状态");
        }
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (Constants.Role.ADMIN.equals(user.getRole())) {
            throw new BusinessException(400, "不能停用管理员账号");
        }
        user.setAccountStatus(accountStatus);
        userMapper.updateById(user);
        return UserVO.from(user);
    }

    public PageResult<OperationLog> pageLogs(String module, String keyword, LocalDate startDate,
                                             LocalDate endDate, long page, long size) {
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<OperationLog>()
                .eq(StringUtils.hasText(module), OperationLog::getModule, module)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(OperationLog::getOperatorName, keyword)
                        .or().like(OperationLog::getAction, keyword)
                        .or().like(OperationLog::getRequestUri, keyword))
                .ge(startDate != null, OperationLog::getCreatedAt, startDate == null ? null : startDate.atStartOfDay())
                .lt(endDate != null, OperationLog::getCreatedAt, endDate == null ? null : endDate.plusDays(1).atStartOfDay())
                .orderByDesc(OperationLog::getCreatedAt);
        Page<OperationLog> result = operationLogMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result, result.getRecords());
    }

    public List<Long> organizerIds() {
        return userMapper.selectList(new LambdaQueryWrapper<User>()
                        .eq(User::getRole, Constants.Role.ORGANIZER))
                .stream().map(User::getId).toList();
    }

    private OrganizerApplicationVO toApplicationVO(OrganizerApplication application) {
        User applicant = userMapper.selectById(application.getUserId());
        User reviewer = application.getReviewerId() == null ? null : userMapper.selectById(application.getReviewerId());
        return new OrganizerApplicationVO(
                application.getId(),
                application.getUserId(),
                applicant == null ? null : applicant.getUsername(),
                applicant == null ? null : applicant.getRealName(),
                applicant == null ? null : applicant.getStudentId(),
                application.getCollegeClub(),
                application.getContact(),
                application.getReason(),
                application.getStatus(),
                application.getRejectReason(),
                application.getReviewerId(),
                reviewer == null ? null : reviewer.getRealName(),
                application.getReviewedAt(),
                application.getCreatedAt()
        );
    }
}
