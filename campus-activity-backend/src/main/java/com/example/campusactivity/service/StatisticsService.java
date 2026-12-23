package com.example.campusactivity.service;

import com.example.campusactivity.aspect.AuditLog;
import com.example.campusactivity.common.Constants;
import com.example.campusactivity.dto.StatisticsQuery;
import com.example.campusactivity.entity.Activity;
import com.example.campusactivity.exception.BusinessException;
import com.example.campusactivity.mapper.ActivityMapper;
import com.example.campusactivity.mapper.StatisticsMapper;
import com.example.campusactivity.security.LoginUser;
import com.example.campusactivity.security.SecurityUtils;
import com.example.campusactivity.vo.CheckinVO;
import com.example.campusactivity.vo.DashboardStatVO;
import com.example.campusactivity.vo.ExportFile;
import com.example.campusactivity.vo.RegistrationVO;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String CONTENT_TYPE = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final StatisticsMapper statisticsMapper;
    private final ActivityMapper activityMapper;
    private final RegistrationService registrationService;
    private final CheckinService checkinService;

    public DashboardStatVO overview(Long categoryId, LocalDate startDate, LocalDate endDate) {
        StatisticsQuery query = buildQuery(categoryId, startDate, endDate);
        Map<String, Object> row = statisticsMapper.selectOverview(query);
        if (row == null) {
            return new DashboardStatVO(0, 0, 0, 0, 0, 0);
        }
        long registered = longValue(row.get("registeredCount"));
        long checkedIn = longValue(row.get("checkedInCount"));
        double rate = registered == 0 ? 0D : Math.round(checkedIn * 10000D / registered) / 100D;
        return new DashboardStatVO(
                longValue(row.get("totalActivities")),
                registered,
                checkedIn,
                longValue(row.get("absentCount")),
                longValue(row.get("pendingCount")),
                rate
        );
    }

    public Map<String, Object> charts(Long categoryId, LocalDate startDate, LocalDate endDate) {
        StatisticsQuery query = buildQuery(categoryId, startDate, endDate);
        List<Map<String, Object>> monthly = statisticsMapper.selectMonthly(query);
        List<Map<String, Object>> categories = statisticsMapper.selectCategoryStats(query);
        List<Map<String, Object>> hot = statisticsMapper.selectHot(query);
        List<Map<String, Object>> registrationStatus = statisticsMapper.selectStatusStats(query);
        fillRate(monthly);
        fillRate(categories);
        fillRate(hot);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("monthly", monthly);
        result.put("categories", categories);
        result.put("hot", hot);
        result.put("registrationStatus", registrationStatus);
        return result;
    }

    @AuditLog(module = "统计", action = "导出报名名单")
    public ExportFile exportRegistrations(Long activityId, String status, String keyword) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        List<RegistrationVO> records = registrationService.listAllByActivity(activityId, status, keyword);
        List<String> headers = List.of("序号", "活动", "姓名", "学号", "联系方式", "报名状态", "报名时间", "签到状态", "签到时间", "备注");
        List<List<String>> rows = new ArrayList<>();
        int index = 1;
        for (RegistrationVO record : records) {
            rows.add(List.of(
                    String.valueOf(index++),
                    nullToEmpty(record.activityTitle()),
                    nullToEmpty(record.signName()),
                    nullToEmpty(record.studentId()),
                    nullToEmpty(record.contact()),
                    registrationStatusLabel(record.status()),
                    formatTime(record.createdAt()),
                    checkinStatusLabel(record.checkinStatus()),
                    formatTime(record.checkinTime()),
                    nullToEmpty(record.remark())
            ));
        }
        return buildExcel("报名名单", headers, rows, "报名名单_" + safeFilename(activity.getTitle()) + ".xlsx");
    }

    @AuditLog(module = "统计", action = "导出签到名单")
    public ExportFile exportCheckins(Long activityId, String checkinStatus, String keyword) {
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null) {
            throw new BusinessException(404, "活动不存在");
        }
        List<CheckinVO> records = checkinService.listAll(activityId, checkinStatus, keyword);
        List<String> headers = List.of("序号", "活动", "姓名", "学号", "联系方式", "报名状态", "签到状态", "签到方式", "签到时间", "操作人");
        List<List<String>> rows = new ArrayList<>();
        int index = 1;
        for (CheckinVO record : records) {
            rows.add(List.of(
                    String.valueOf(index++),
                    activity.getTitle(),
                    nullToEmpty(record.signName()),
                    nullToEmpty(record.studentId()),
                    nullToEmpty(record.contact()),
                    registrationStatusLabel(record.registrationStatus()),
                    checkinStatusLabel(record.checkinStatus()),
                    checkinMethodLabel(record.method()),
                    formatTime(record.checkinTime()),
                    nullToEmpty(record.operatorName())
            ));
        }
        return buildExcel("签到名单", headers, rows, "签到名单_" + safeFilename(activity.getTitle()) + ".xlsx");
    }

    private StatisticsQuery buildQuery(Long categoryId, LocalDate startDate, LocalDate endDate) {
        LoginUser current = SecurityUtils.requireUser();
        if (!SecurityUtils.isAdmin(current) && !SecurityUtils.isOrganizer(current)) {
            throw new BusinessException(403, "仅活动组织者和管理员可以查看统计数据");
        }
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BusinessException(400, "开始日期不能晚于结束日期");
        }
        StatisticsQuery query = new StatisticsQuery();
        query.setCategoryId(categoryId);
        query.setStartDate(startDate);
        query.setEndDate(endDate);
        if (!SecurityUtils.isAdmin(current)) {
            query.setOrganizerId(current.id());
        }
        activityMapper.refreshEnded();
        activityMapper.refreshOngoing();
        return query;
    }

    private void fillRate(List<Map<String, Object>> rows) {
        for (Map<String, Object> row : rows) {
            long registered = longValue(row.get("registeredCount"));
            long checkedIn = longValue(row.get("checkedInCount"));
            row.put("checkinRate", registered == 0 ? 0D : Math.round(checkedIn * 10000D / registered) / 100D);
        }
    }

    private ExportFile buildExcel(String sheetName, List<String> headers, List<List<String>> rows, String filename) {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(sheetName);
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);

            CellStyle bodyStyle = workbook.createCellStyle();
            bodyStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            bodyStyle.setBorderBottom(BorderStyle.THIN);
            bodyStyle.setBorderTop(BorderStyle.THIN);
            bodyStyle.setBorderLeft(BorderStyle.THIN);
            bodyStyle.setBorderRight(BorderStyle.THIN);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.size(); i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers.get(i));
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, Math.min(255, Math.max(14, headers.get(i).length() * 3 + 6)) * 256);
            }
            for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
                Row row = sheet.createRow(rowIndex + 1);
                List<String> values = rows.get(rowIndex);
                for (int column = 0; column < values.size(); column++) {
                    Cell cell = row.createCell(column);
                    cell.setCellValue(safeExcelText(values.get(column)));
                    cell.setCellStyle(bodyStyle);
                    String text = values.get(column);
                    if (text != null && text.length() > sheet.getColumnWidth(column) / 256) {
                        sheet.setColumnWidth(column, Math.min(255, text.length() * 2 + 6) * 256);
                    }
                }
            }
            workbook.write(output);
            return new ExportFile(output.toByteArray(), filename, CONTENT_TYPE);
        } catch (IOException ex) {
            throw new BusinessException(500, "导出文件失败，请稍后重试");
        }
    }

    private long longValue(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }

    private String formatTime(LocalDateTime time) {
        return time == null ? "" : time.format(TIME_FORMATTER);
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private String registrationStatusLabel(String status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case Constants.RegistrationStatus.PENDING -> "待审核";
            case Constants.RegistrationStatus.APPROVED -> "已通过";
            case Constants.RegistrationStatus.REJECTED -> "已拒绝";
            case Constants.RegistrationStatus.CANCELED -> "已取消";
            default -> status;
        };
    }

    private String checkinStatusLabel(String status) {
        if (status == null || "NOT_CHECKED_IN".equals(status)) {
            return "未签到";
        }
        return switch (status) {
            case Constants.CheckinStatus.CHECKED_IN -> "已签到";
            case Constants.CheckinStatus.ABSENT -> "缺席";
            default -> status;
        };
    }

    private String checkinMethodLabel(String method) {
        if (method == null) {
            return "";
        }
        return switch (method) {
            case Constants.CheckinMethod.CODE -> "签到码";
            case Constants.CheckinMethod.MANUAL -> "手动签到";
            case Constants.CheckinMethod.ABSENT -> "缺席确认";
            default -> method;
        };
    }

    private String safeExcelText(String value) {
        if (value == null) {
            return "";
        }
        if (!value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0) {
            return "'" + value;
        }
        return value;
    }

    private String safeFilename(String value) {
        if (value == null) {
            return "活动";
        }
        return value.replaceAll("[\\\\/:*?\"<>|]", "_");
    }
}
