package com.example.campusactivity.controller;

import com.example.campusactivity.common.PageResult;
import com.example.campusactivity.common.Result;
import com.example.campusactivity.dto.ActivityQuery;
import com.example.campusactivity.dto.ProfileUpdateRequest;
import com.example.campusactivity.service.ProfileService;
import com.example.campusactivity.vo.ActivityVO;
import com.example.campusactivity.vo.ProfileOverviewVO;
import com.example.campusactivity.vo.RegistrationVO;
import com.example.campusactivity.vo.UserVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "个人中心")
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public Result<UserVO> profile() {
        return Result.success(profileService.getProfile());
    }

    @PutMapping
    public Result<UserVO> updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        return Result.success("个人资料已更新", profileService.updateProfile(request));
    }

    @PostMapping("/avatar")
    public Result<UserVO> uploadAvatar(@RequestParam("file") MultipartFile file) {
        return Result.success("头像已更新", profileService.uploadAvatar(file));
    }

    @GetMapping("/overview")
    public Result<ProfileOverviewVO> overview() {
        return Result.success(profileService.overview());
    }

    @GetMapping("/registrations")
    public Result<PageResult<RegistrationVO>> registrations(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(profileService.registrations(status, page, size));
    }

    @GetMapping("/activities")
    @PreAuthorize("hasRole('ORGANIZER')")
    public Result<PageResult<ActivityVO>> activities(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        ActivityQuery query = new ActivityQuery(keyword, categoryId, status, page, size);
        return Result.success(profileService.activities(query));
    }

    @GetMapping("/favorites")
    public Result<PageResult<ActivityVO>> favorites(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        return Result.success(profileService.favorites(page, size));
    }

    @PostMapping("/favorites/{activityId}")
    public Result<Void> addFavorite(@PathVariable Long activityId) {
        profileService.addFavorite(activityId);
        return Result.success();
    }

    @DeleteMapping("/favorites/{activityId}")
    public Result<Void> removeFavorite(@PathVariable Long activityId) {
        profileService.removeFavorite(activityId);
        return Result.success();
    }
}
