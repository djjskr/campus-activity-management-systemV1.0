package com.example.campusactivity.common;

/**
 * 全系统共享的状态和角色常量。数据库使用同样的字符串值。
 */
public final class Constants {

    private Constants() {
    }

    public static final class Role {
        public static final String STUDENT = "STUDENT";
        public static final String ORGANIZER = "ORGANIZER";
        public static final String ADMIN = "ADMIN";

        private Role() {
        }
    }

    public static final class AccountStatus {
        public static final String NORMAL = "NORMAL";
        public static final String DISABLED = "DISABLED";

        private AccountStatus() {
        }
    }

    public static final class ActivityStatus {
        public static final String REGISTRATION = "REGISTRATION";
        public static final String ONGOING = "ONGOING";
        public static final String ENDED = "ENDED";
        public static final String CANCELED = "CANCELED";

        private ActivityStatus() {
        }
    }

    public static final class RegistrationStatus {
        public static final String PENDING = "PENDING";
        public static final String APPROVED = "APPROVED";
        public static final String REJECTED = "REJECTED";
        public static final String CANCELED = "CANCELED";

        private RegistrationStatus() {
        }
    }

    public static final class CheckinStatus {
        public static final String CHECKED_IN = "CHECKED_IN";
        public static final String ABSENT = "ABSENT";

        private CheckinStatus() {
        }
    }

    public static final class ApplicationStatus {
        public static final String PENDING = "PENDING";
        public static final String APPROVED = "APPROVED";
        public static final String REJECTED = "REJECTED";

        private ApplicationStatus() {
        }
    }

    public static final class AnnouncementStatus {
        public static final String PUBLISHED = "PUBLISHED";
        public static final String HIDDEN = "HIDDEN";

        private AnnouncementStatus() {
        }
    }

    public static final class NotificationType {
        public static final String REGISTRATION_NEW = "REGISTRATION_NEW";
        public static final String REGISTRATION_APPROVED = "REGISTRATION_APPROVED";
        public static final String REGISTRATION_REJECTED = "REGISTRATION_REJECTED";
        public static final String REGISTRATION_CANCELED = "REGISTRATION_CANCELED";
        public static final String ACTIVITY_CHANGED = "ACTIVITY_CHANGED";
        public static final String ACTIVITY_CANCELED = "ACTIVITY_CANCELED";
        public static final String ORGANIZER_APPROVED = "ORGANIZER_APPROVED";
        public static final String ORGANIZER_REJECTED = "ORGANIZER_REJECTED";
        public static final String REMINDER_MANUAL = "REMINDER_MANUAL";
        public static final String REMINDER_AUTO = "REMINDER_AUTO";

        private NotificationType() {
        }
    }

    public static final class CheckinMethod {
        public static final String CODE = "CODE";
        public static final String MANUAL = "MANUAL";
        public static final String ABSENT = "ABSENT";

        private CheckinMethod() {
        }
    }
}
