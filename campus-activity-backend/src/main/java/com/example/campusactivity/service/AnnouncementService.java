package com.example.campusactivity.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusactivity.aspect.AuditLog;
import com.example.campusactivity.common.Constants;
import com.example.campusactivity.dto.AnnouncementRequest;
import com.example.campusactivity.entity.Announcement;
import com.example.campusactivity.exception.BusinessException;
import com.example.campusactivity.mapper.AnnouncementMapper;
import com.example.campusactivity.security.LoginUser;
import com.example.campusactivity.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AnnouncementService {

    private final AnnouncementMapper announcementMapper;

    public List<Announcement> listPublic() {
        LocalDateTime now = LocalDateTime.now();
        return announcementMapper.selectList(new LambdaQueryWrapper<Announcement>()
                .eq(Announcement::getStatus, Constants.AnnouncementStatus.PUBLISHED)
                .and(wrapper -> wrapper.isNull(Announcement::getValidFrom).or().le(Announcement::getValidFrom, now))
                .and(wrapper -> wrapper.isNull(Announcement::getValidUntil).or().ge(Announcement::getValidUntil, now))
                .orderByDesc(Announcement::getPinned)
                .orderByDesc(Announcement::getCreatedAt));
    }

    public List<Announcement> listAll() {
        return announcementMapper.selectList(new LambdaQueryWrapper<Announcement>()
                .orderByDesc(Announcement::getPinned)
                .orderByDesc(Announcement::getCreatedAt));
    }

    @Transactional
    @AuditLog(module = "公告", action = "发布系统公告")
    public Announcement create(AnnouncementRequest request) {
        LoginUser current = SecurityUtils.requireUser();
        validateTime(request);
        Announcement announcement = new Announcement();
        announcement.setCreatedBy(current.id());
        apply(announcement, request);
        announcementMapper.insert(announcement);
        return announcement;
    }

    @Transactional
    @AuditLog(module = "公告", action = "编辑系统公告")
    public Announcement update(Long id, AnnouncementRequest request) {
        Announcement announcement = announcementMapper.selectById(id);
        if (announcement == null) {
            throw new BusinessException(404, "公告不存在");
        }
        validateTime(request);
        apply(announcement, request);
        announcementMapper.updateById(announcement);
        return announcement;
    }

    private void apply(Announcement announcement, AnnouncementRequest request) {
        announcement.setTitle(request.title().trim());
        announcement.setContent(request.content().trim());
        announcement.setType(request.type().trim());
        announcement.setPinned(Boolean.TRUE.equals(request.pinned()));
        announcement.setStatus(request.status());
        announcement.setValidFrom(request.validFrom());
        announcement.setValidUntil(request.validUntil());
    }

    private void validateTime(AnnouncementRequest request) {
        if (request.validFrom() != null && request.validUntil() != null
                && request.validFrom().isAfter(request.validUntil())) {
            throw new BusinessException(400, "公告有效期开始时间不能晚于结束时间");
        }
    }
}
