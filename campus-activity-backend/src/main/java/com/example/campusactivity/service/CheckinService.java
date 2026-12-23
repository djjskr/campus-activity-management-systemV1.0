package com.example.campusactivity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusactivity.aspect.AuditLog;
import com.example.campusactivity.common.Constants;
import com.example.campusactivity.common.PageResult;
import com.example.campusactivity.dto.CheckinRequest;
import com.example.campusactivity.dto.ManualCheckinRequest;
import com.example.campusactivity.entity.Activity;
import com.example.campusactivity.entity.ActivityCheckin;
import com.example.campusactivity.entity.ActivityRegistration;
import com.example.campusactivity.entity.User;
import com.example.campusactivity.exception.BusinessException;
import com.example.campusactivity.mapper.ActivityCheckinMapper;
import com.example.campusactivity.mapper.ActivityMapper;
import com.example.campusactivity.mapper.ActivityRegistrationMapper;
import com.example.campusactivity.mapper.UserMapper;
import com.example.campusactivity.security.LoginUser;
import com.example.campusactivity.security.SecurityUtils;
import com.example.campusactivity.utils.QrCodeUtil;
import com.example.campusactivity.vo.CheckinCodeVO;
import com.example.campusactivity.vo.CheckinStatsVO;
import com.example.campusactivity.vo.CheckinVO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CheckinService {

    private final ActivityMapper activityMapper;
    private final ActivityRegistrationMapper registrationMapper;
    private final ActivityCheckinMapper checkinMapper;
    private final UserMapper userMapper;

    @Value("${app.frontend-base-url:http://localhost:8080}")
    private String frontendBaseUrl;

    @Transactional
    @AuditLog(module = "签到", action = "生成签到码")
    public CheckinCodeVO generateCode(Long activityId) {
        LoginUser current = SecurityUtils.requireUser();
        Activity activity = activityMapper.selectByIdForUpdate(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        checkManager(current, activity);
        if (Constants.ActivityStatus.CANCELED.equals(activity.getStatus())) {
            throw new BusinessException(409, "活动已取消，不能生成签到码");
        }
        if (LocalDateTime.now().isAfter(activity.getEndTime())) {
            throw new BusinessException(409, "活动已结束，不能生成签到码");
        }
        String code = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime expiresAt = activity.getEndTime().plusMinutes(30);
        activity.setCheckinCode(code);
        activity.setCheckinCodeExpiresAt(expiresAt);
        activityMapper.updateById(activity);
        return codeVO(activity, code, expiresAt);
    }

    public CheckinCodeVO getCode(Long activityId) {
        LoginUser current = SecurityUtils.requireUser();
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        checkManager(current, activity);
        if (!StringUtils.hasText(activity.getCheckinCode())) {
            return null;
        }
        return codeVO(activity, activity.getCheckinCode(), activity.getCheckinCodeExpiresAt());
    }

    @Transactional
    @AuditLog(module = "签到", action = "学生签到")
    public CheckinVO studentCheckin(Long activityId, CheckinRequest request) {
        LoginUser current = SecurityUtils.requireUser();
        if (SecurityUtils.isAdmin(current)) {
            throw new BusinessException(400, "管理员不参与学生签到");
        }
        Activity activity = activityMapper.selectByIdForUpdate(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        if (Constants.ActivityStatus.CANCELED.equals(activity.getStatus())) {
            throw new BusinessException(409, "活动已取消，不能签到");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowStart = activity.getStartTime().minusMinutes(30);
        LocalDateTime windowEnd = activity.getEndTime().plusMinutes(30);
        if (now.isBefore(windowStart)) {
            throw new BusinessException(400, "签到窗口尚未开始（活动开始前 30 分钟开放）");
        }
        if (now.isAfter(windowEnd)) {
            throw new BusinessException(400, "签到窗口已结束，请联系组织者手动补签");
        }
        if (!StringUtils.hasText(activity.getCheckinCode())
                || !activity.getCheckinCode().equals(request.code().trim())) {
            throw new BusinessException(400, "签到码不正确或已失效");
        }
        if (activity.getCheckinCodeExpiresAt() != null && now.isAfter(activity.getCheckinCodeExpiresAt())) {
            throw new BusinessException(400, "签到码已过期");
        }
        ActivityRegistration registration = registrationMapper.selectByActivityAndUser(activityId, current.id());
        if (registration == null || !Constants.RegistrationStatus.APPROVED.equals(registration.getStatus())) {
            throw new BusinessException(409, "只有已通过报名的学生可以签到");
        }
        ActivityCheckin existing = checkinMapper.selectByRegistrationId(registration.getId());
        if (existing != null) {
            if (Constants.CheckinStatus.CHECKED_IN.equals(existing.getStatus())) {
                throw new BusinessException(409, "你已完成签到，不能重复签到");
            }
            throw new BusinessException(409, "已有签到记录，如需调整请联系组织者");
        }
        ActivityCheckin checkin = new ActivityCheckin();
        checkin.setActivityId(activityId);
        checkin.setRegistrationId(registration.getId());
        checkin.setUserId(current.id());
        checkin.setStatus(Constants.CheckinStatus.CHECKED_IN);
        checkin.setMethod(Constants.CheckinMethod.CODE);
        checkin.setOperatorId(current.id());
        checkin.setCheckinTime(now);
        checkinMapper.insert(checkin);
        return toVO(registration, checkin);
    }

    @Transactional
    @AuditLog(module = "签到", action = "手动签到或确认缺席")
    public CheckinVO manualCheckin(Long activityId, ManualCheckinRequest request) {
        LoginUser current = SecurityUtils.requireUser();
        Activity activity = activityMapper.selectByIdForUpdate(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        checkManager(current, activity);
        if (Constants.ActivityStatus.CANCELED.equals(activity.getStatus())) {
            throw new BusinessException(409, "活动已取消，不能进行签到操作");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowStart = activity.getStartTime().minusMinutes(30);
        LocalDateTime windowEnd = activity.getEndTime().plusMinutes(30);
        if (now.isBefore(windowStart)) {
            throw new BusinessException(400, "活动尚未进入签到时段");
        }
        ActivityRegistration registration = registrationMapper.selectById(request.registrationId());
        if (registration == null || !registration.getActivityId().equals(activityId)) {
            throw new BusinessException(404, "该报名记录不属于当前活动");
        }
        if (!Constants.RegistrationStatus.APPROVED.equals(registration.getStatus())) {
            throw new BusinessException(409, "只有已通过报名的学生可以签到");
        }
        ActivityCheckin existing = checkinMapper.selectByRegistrationId(registration.getId());
        if (Constants.CheckinStatus.ABSENT.equals(request.status())) {
            if (now.isBefore(windowEnd)) {
                throw new BusinessException(400, "签到期结束后才能确认缺席");
            }
            if (existing != null && Constants.CheckinStatus.CHECKED_IN.equals(existing.getStatus())) {
                throw new BusinessException(409, "该学生已经签到，不能标记为缺席");
            }
            if (existing != null && Constants.CheckinStatus.ABSENT.equals(existing.getStatus())) {
                return toVO(registration, existing);
            }
            ActivityCheckin absent = new ActivityCheckin();
            absent.setActivityId(activityId);
            absent.setRegistrationId(registration.getId());
            absent.setUserId(registration.getUserId());
            absent.setStatus(Constants.CheckinStatus.ABSENT);
            absent.setMethod(Constants.CheckinMethod.ABSENT);
            absent.setOperatorId(current.id());
            checkinMapper.insert(absent);
            return toVO(registration, absent);
        }

        if (existing != null && Constants.CheckinStatus.CHECKED_IN.equals(existing.getStatus())) {
            throw new BusinessException(409, "该学生已经完成签到");
        }
        if (existing != null) {
            existing.setStatus(Constants.CheckinStatus.CHECKED_IN);
            existing.setMethod(Constants.CheckinMethod.MANUAL);
            existing.setOperatorId(current.id());
            existing.setCheckinTime(now);
            checkinMapper.updateById(existing);
            return toVO(registration, existing);
        }
        ActivityCheckin checkin = new ActivityCheckin();
        checkin.setActivityId(activityId);
        checkin.setRegistrationId(registration.getId());
        checkin.setUserId(registration.getUserId());
        checkin.setStatus(Constants.CheckinStatus.CHECKED_IN);
        checkin.setMethod(Constants.CheckinMethod.MANUAL);
        checkin.setOperatorId(current.id());
        checkin.setCheckinTime(now);
        checkinMapper.insert(checkin);
        return toVO(registration, checkin);
    }

    public PageResult<CheckinVO> page(Long activityId, String checkinStatus, String keyword, long page, long size) {
        LoginUser current = SecurityUtils.requireUser();
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        checkManager(current, activity);
        List<CheckinVO> all = listAllInternal(activityId, checkinStatus, keyword);
        long currentPage = page <= 0 ? 1 : page;
        long pageSize = size <= 0 ? 20 : Math.min(size, 100);
        long total = all.size();
        int from = (int) Math.min(total, (currentPage - 1) * pageSize);
        int to = (int) Math.min(total, from + pageSize);
        List<CheckinVO> records = from >= to ? List.of() : new ArrayList<>(all.subList(from, to));
        return PageResult.of(total, currentPage, pageSize, records);
    }

    public List<CheckinVO> listAll(Long activityId, String checkinStatus, String keyword) {
        LoginUser current = SecurityUtils.requireUser();
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        checkManager(current, activity);
        return listAllInternal(activityId, checkinStatus, keyword);
    }

    public CheckinStatsVO stats(Long activityId) {
        LoginUser current = SecurityUtils.requireUser();
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        checkManager(current, activity);
        long expected = registrationMapper.countByActivityAndStatus(activityId, Constants.RegistrationStatus.APPROVED);
        long checkedIn = checkinMapper.countByActivityAndStatus(activityId, Constants.CheckinStatus.CHECKED_IN);
        long absent = checkinMapper.countByActivityAndStatus(activityId, Constants.CheckinStatus.ABSENT);
        long notCheckedIn = Math.max(0, expected - checkedIn - absent);
        double rate = expected == 0 ? 0D : Math.round(checkedIn * 10000D / expected) / 100D;
        return new CheckinStatsVO(expected, checkedIn, absent, notCheckedIn, rate);
    }

    private List<CheckinVO> listAllInternal(Long activityId, String checkinStatus, String keyword) {
        LambdaQueryWrapper<ActivityRegistration> wrapper = new LambdaQueryWrapper<ActivityRegistration>()
                .eq(ActivityRegistration::getActivityId, activityId)
                .eq(ActivityRegistration::getStatus, Constants.RegistrationStatus.APPROVED)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(ActivityRegistration::getSignName, keyword)
                        .or().like(ActivityRegistration::getStudentId, keyword)
                        .or().like(ActivityRegistration::getContact, keyword))
                .orderByDesc(ActivityRegistration::getCreatedAt);
        List<ActivityRegistration> registrations = registrationMapper.selectList(wrapper);
        List<CheckinVO> all = new ArrayList<>();
        for (ActivityRegistration registration : registrations) {
            ActivityCheckin checkin = checkinMapper.selectByRegistrationId(registration.getId());
            String actualStatus = checkin == null ? "NOT_CHECKED_IN" : checkin.getStatus();
            if (StringUtils.hasText(checkinStatus) && !checkinStatus.equals(actualStatus)) {
                continue;
            }
            all.add(toVO(registration, checkin));
        }
        return all;
    }

    private CheckinCodeVO codeVO(Activity activity, String code, LocalDateTime expiresAt) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowStart = activity.getStartTime().minusMinutes(30);
        LocalDateTime windowEnd = activity.getEndTime().plusMinutes(30);
        boolean valid = !now.isBefore(windowStart) && !now.isAfter(windowEnd)
                && !Constants.ActivityStatus.CANCELED.equals(activity.getStatus());
        String base = frontendBaseUrl == null ? "" : frontendBaseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        String content = base + "/#/checkin?activityId=" + activity.getId() + "&code=" + code;
        return new CheckinCodeVO(
                code,
                QrCodeUtil.toDataUrl(content),
                windowStart,
                windowEnd,
                expiresAt,
                valid,
                activity.getStatus()
        );
    }

    private CheckinVO toVO(ActivityRegistration registration, ActivityCheckin checkin) {
        User operator = checkin == null || checkin.getOperatorId() == null ? null : userMapper.selectById(checkin.getOperatorId());
        return new CheckinVO(
                registration.getId(),
                registration.getUserId(),
                registration.getSignName(),
                registration.getStudentId(),
                registration.getContact(),
                registration.getStatus(),
                checkin == null ? "NOT_CHECKED_IN" : checkin.getStatus(),
                checkin == null ? null : checkin.getMethod(),
                checkin == null ? null : checkin.getCheckinTime(),
                checkin == null ? null : checkin.getOperatorId(),
                operator == null ? null : operator.getRealName()
        );
    }

    private void checkManager(LoginUser current, Activity activity) {
        if (SecurityUtils.isAdmin(current)) {
            return;
        }
        if (!SecurityUtils.isOrganizer(current) || !current.id().equals(activity.getOrganizerId())) {
            throw new BusinessException(403, "只有活动组织者或管理员可以执行该签到操作");
        }
    }
}
