# 校园活动报名与管理系统 V1.0

GitHub 仓库：<https://github.com/djjskr/campus-activity-management-systemV1.0>

一个面向高校学生、活动组织者和系统管理员的校园活动报名与管理系统。项目采用前后端分离的 B/S 架构，实现活动发布、在线报名与审核、签到码/二维码签到、通知公告、个人中心、数据统计、文件导出和后台管理等功能。

## 一、技术栈

| 层次 | 技术 | 实际版本 |
| --- | --- | --- |
| 后端 | Spring Boot / Spring Security / AspectJ | 4.0.11 |
| 后端 | JDK | 21.0.13.1 LTS |
| 后端 | MyBatis-Plus | 3.5.19 |
| 后端 | JJWT | 0.13.0 |
| 后端 | Knife4j | 5.0.0 |
| 数据库 | MySQL | 8.4.13.1 |
| 前端 | Vue / Vite / Element Plus | 3.5.48 / 8.4.5 / 2.14.10 |
| 前端 | Pinia / Vue Router / Axios / ECharts | 3.0.4 / 4.6.5 / 1.22.0 / 6.1.0 |

后端使用 Java 21 Record 定义请求和响应对象，并启用 `spring.threads.virtual.enabled=true` 虚拟线程。前端预构建产物已复制到后端 `src/main/resources/static`，打包后的 jar 可直接提供网站页面。

## 二、演示账号

所有初始账号的密码均为 `Campus123`。

| 角色 | 用户名 | 说明 |
| --- | --- | --- |
| 管理员 | `admin` | 组织者审批、分类、用户、公告、日志、活动监管 |
| 活动组织者 | `organizer1` | 发布活动、报名审核、签到管理、数据统计 |
| 学生 | `student1` | 活动浏览、报名、签到、通知、收藏、申请成为组织者 |

此外还有 `organizer2`～`organizer5`、`student2`～`student60` 用于演示和测试。`student1` 的真实姓名为王三，学号 `273486119`。

## 三、主要功能

- 用户认证：注册、登录、退出、当前用户、修改密码、账号禁用、JWT 登录态和 Token 版本控制。
- 组织者申请：学生提交申请，管理员审批，通过后增加组织者角色并保留学生权限。
- 活动管理：发布、编辑、取消、分类筛选、关键词搜索、活动封面上传、活动状态自动流转。
- 报名管理：在线报名、取消、重新报名、组织者审核、拒绝原因、报名名单和报名统计。
- 签到管理：UUID 签到码、二维码、学生凭码签到、组织者手动签到、缺席确认、签到统计。
- 通知公告：报名/审核/活动变更通知、站内提醒、手动提醒、24 小时自动提醒、公告发布/编辑/置顶/下架。
- 个人中心：基本资料、头像上传、我的报名、我的收藏、个人数据概览、组织者申请。
- 数据统计：ECharts 月度趋势、分类报名/实到对比、热门活动排行、报名状态分布和签到率。
- 后台管理：组织者审批、活动分类、用户禁用/启用、活动监管、操作日志查询。
- 文件能力：图片上传校验、本地存储、静态资源访问、报名名单和签到名单 Excel 导出。
- 安全与审计：BCrypt 密码、JWT、RBAC、资源归属校验、参数校验、全局异常处理、AOP 操作日志、SQL 参数化。

## 四、目录结构

```text
校园活动报名与管理系统 V1.0/
├── campus-activity-backend/          后端 Spring Boot 项目
│   ├── src/main/java/                后端源码
│   ├── src/main/resources/           配置、Mapper XML、构建后的前端静态资源
│   ├── src/main/resources/static/    前端 dist 构建产物（随 jar 运行）
│   ├── uploads/                      上传的封面和头像
│   ├── Dockerfile
│   └── pom.xml
├── campus-activity-frontend/         前端 Vue 3 项目
│   ├── src/                          页面、组件、API、Store、路由
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── package.json
│   └── vite.config.js
├── sql/
│   ├── schema.sql                    10 张业务表建表脚本
│   └── data.sql                      36 场活动、248 条报名等初始化数据
├── scripts/
│   ├── start-demo.cmd                一键启动脚本（Windows）
│   ├── start-demo.ps1
│   ├── start-docker.cmd              Docker Compose 一键启动
│   ├── start-docker.ps1
│   └── build.ps1                     前端构建 + 后端打包脚本
├── docs/                             过程文档
├── docker-compose.yml
└── README.md
```

## 五、本地运行

### 1. 启动 MySQL

本机课程环境位于项目上一级目录的 `环境` 文件夹。在项目根目录执行：

```powershell
..\环境\mysql-start.cmd
```

如果换到学校电脑，请安装 MySQL 8.4，创建数据库 `db_campus_activity`，并确保应用用户 `campus_app` 有该数据库权限。默认连接配置：

- 地址：`127.0.0.1:3306`
- 数据库：`db_campus_activity`
- 用户名：`campus_app`
- 密码：`CampusApp@2026`

数据库为空时执行：

```powershell
mysql -u campus_app -p db_campus_activity < sql\schema.sql
mysql -u campus_app -p db_campus_activity < sql\data.sql
```

### 2. 初始化数据说明

`schema.sql` 创建 10 张业务表，`data.sql` 写入：

- 66 个账号（1 个管理员、5 个组织者、60 个学生）
- 6 个活动分类、8 条组织者申请
- 36 场活动（12 场已结束、4 场进行中、18 场报名中、2 场已取消）
- 248 条报名记录、80 条签到记录
- 120 条收藏记录、28 条通知、5 条公告、10 条操作日志

### 3. 启动系统

在项目根目录双击或运行：

```powershell
scripts\start-demo.cmd
```

脚本会优先使用项目上一级 `环境` 中的 JDK 21 和 MySQL 启动脚本。也可以手动执行：

```powershell
cd campus-activity-backend
java -jar target\campus-activity-backend-1.0.0.jar
```

访问：

- 网站：<http://localhost:8090>
- Knife4j 接口文档：<http://localhost:8090/doc.html>
- OpenAPI JSON：<http://localhost:8090/v3/api-docs>

系统默认监听 `8090`，可通过环境变量 `SERVER_PORT` 修改。当前机器 8080 端口被 Steam 后台占用，因此使用 8090，不影响系统功能。

### 4. 前后端开发模式

```powershell
# 后端
cd campus-activity-backend
mvn -Dmaven.repo.local=..\..\环境\m2 spring-boot:run

# 前端（另开终端）
cd campus-activity-frontend
npm install
npm run dev
```

开发模式访问 <http://localhost:5173>，Vite 会把 `/api` 和 `/uploads` 代理到 `http://127.0.0.1:8090`。开发二维码如需在本机浏览器直接打开，可将后端环境变量 `APP_FRONTEND_URL` 设置为 `http://localhost:5173`；单端口演示使用默认的 `http://localhost:8090`。

### 5. 重新构建

```powershell
scripts\build.ps1
```

顺序为：构建前端 → 复制 `dist` 到后端静态资源 → 后端 `mvn package`。

## 六、Docker Compose

项目提供三服务编排：

- `mysql`：MySQL 8.4，初始化执行 `sql/schema.sql` 与 `sql/data.sql`
- `backend`：Spring Boot 应用，端口 8080（宿主机映射 8090）
- `frontend`：Nginx 提供 Vue 静态页面，反向代理 `/api` 和 `/uploads`

启动：

```bash
docker compose up --build -d
```

访问 <http://localhost:8088>。已在本机 Windows 10 + Docker Desktop 4.103.0 上完成容器构建和启动验证；本地 Windows 便携环境方式同时保留可用。

Windows 下也可以双击 `scripts\start-docker.cmd`，脚本会检查 Docker Engine、执行 `docker compose up --build -d` 并打开浏览器。首次构建需要能访问 Docker Hub；如果网络受限，请先配置 Docker 镜像加速或网络代理。

## 七、接口与安全说明

- 所有业务接口统一返回 `{ code, message, data, timestamp }`，`code = 0` 表示成功。
- 除注册、登录、接口文档和静态资源外，接口均需 `Authorization: Bearer <Token>`。
- 角色：`STUDENT`、`ORGANIZER`、`ADMIN`。组织者保留学生权限，但不能报名本人创建的活动；管理员不参与报名。
- 组织者只能操作本人发布的活动；管理员可进行活动监管、组织者审批和后台数据管理。
- 修改密码或退出登录会递增 `tokenVersion`，使旧 Token 立即失效；退出登录还会写入操作日志。
- 数据统计中的“报名人数”为已通过报名记录数，实到人数为已签到记录数，不将两者相加。

## 八、验收状态

已在本地完成：

- Maven 编译与打包；
- Vite 生产构建；
- MySQL 8.4.13.1 建表和初始化；
- Docker Compose 构建并启动 MySQL、后端、前端三个容器，访问 http://localhost:8088 验证；
- 后端启动和接口回归；
- Playwright 驱动的浏览器冒烟测试；
- 登录、活动详情、报名、重新报名、组织者申请、二维码签到、封面、新增活动、Excel 导出、管理员审批、分类管理、用户启停、公告发布/下架等操作流程验证。

## 九、过程文档

项目阶段文档位于 `docs/`，每个文档同时提供 Word 和 PDF 版本：

- `01_项目开发计划书.docx`：项目背景、目标、技术选型、进度和风险规划。
- `02_需求分析说明书.docx`：三类角色、七类功能模块、业务规则、用例与流程图。
- `03_系统设计说明书.docx`：总体架构、模块划分、核心类、接口、安全机制和页面设计。
- `04_数据库设计文档.docx`：10 张业务表结构、字段说明、索引、约束、建表 SQL 和 ER 图。
- `05_软件操作说明书.docx`：三类角色主要操作流程、25 张实际运行截图。
- `06_软件测试报告.docx`：32 个代表性测试用例、问题修复记录和测试结论。
- `源代码文档.docx`：软著格式的源代码文档（前30页 + 后30页，每页50行）。
- `AI辅助开发过程记录.docx`：AI 工具、关键 Prompt、迭代、人工复核与分工记录。

`docs/图表/` 保留了主要图表的 SVG/PNG 源文件。更详细的文档清单见 `docs/README.md`。
