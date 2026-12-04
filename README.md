# 高校选课系统（WEB 应用开发实验一）

原生 HTML/CSS/JavaScript + Java Servlet + 自编 DAO + 外部数据库的四层选课系统，按照《WEB应用开发》实验指南（一）接口契约 v1.1 实现。

## 1. 环境版本

| 项目 | 版本 / 说明 |
| --- | --- |
| JDK | 17.0.4，编译目标 Java 17 |
| Web 容器 | Apache Tomcat 10.1.62 |
| Web 规范 | Jakarta Servlet 6.0（`jakarta.servlet.*`，不使用 web.xml） |
| 构建工具 | Apache Maven 3.9.16，标准 WAR 工程 |
| 数据库 | MySQL Community Server 5.7.26（独立运行的数据库服务） |
| JDBC 驱动 | `com.mysql:mysql-connector-j:8.0.33`（runtime，唯一的应用依赖） |
| 前端 | 原生 HTML / CSS / JavaScript，浏览器原生 Fetch API |
| 操作系统 | Windows 11 |

除 Tomcat 提供的 Servlet API 外，应用只引入了 MySQL 官方 JDBC 驱动；未使用任何第三方框架或 JSON 库，JSON 由 Controller 用标准 Java 自行序列化。

## 2. 项目结构

```
.
├── pom.xml
├── README.md
├── .gitignore
├── db/
│   ├── init.sql              # 建库建表 + 导入统一实验数据（可重复执行）
│   └── README.md             # 数据库安装、初始化、账号、环境变量、连接测试
├── screenshots/              # 运行截图（登录页、课程页、空状态、错误状态）
├── src/main/
│   ├── java/edu/course/
│   │   ├── model/            # 公共 Model：Student、StudentAccount、Course
│   │   ├── dao/              # CourseDao（自编 JDBC 数据访问）
│   │   ├── service/          # CourseService（身份验证、课程筛选）
│   │   └── controller/       # LoginServlet、CourseServlet、ApiJsonSupport
│   └── webapp/
│       ├── index.html        # 登录页
│       ├── courses.html      # 可选课程页
│       ├── css/style.css
│       └── js/login.js、courses.js
├── view.zip                  # src/main/webapp/ → webapp/
├── controller.zip            # edu/course/controller/ → controller/
├── service.zip               # edu/course/service/ → service/
└── dao.zip                   # edu/course/dao/ → dao/
```

## 3. 四层职责

| 层 | 代码 | 职责 | 依赖 |
| --- | --- | --- | --- |
| View | `webapp/index.html`、`courses.html`、`css/`、`js/` | 表单、调用 API、渲染列表与错误提示；不在浏览器保存账号密码，不硬编码课程数据 | 只通过 HTTP 调用 `./api/*` |
| Controller | `LoginServlet`、`CourseServlet`、`ApiJsonSupport` | Servlet 映射、参数校验、Session 管理、HTTP 状态码与 JSON 响应 | 只调用 `CourseService` 的公开方法 |
| Service | `CourseService` | 验证学生身份（精确比较学号与密码）、筛选 `remaining > 0` 的课程 | 只调用 `CourseDao` 的公开方法；不接触 Servlet/HTTP/Session |
| DAO | `CourseDao` | 自行建立 JDBC 连接、`PreparedStatement` 参数化查询、结果映射、资源释放 | 只依赖 `java.sql`、MySQL 驱动和公共 Model |

- 公共 Model（`edu.course.model`）按指南原样使用，record 访问方法为 `studentId()` 形式。
- `StudentAccount` 只在 DAO 与 Service 之间传递；Service 登录成功返回的 `Student` 不含密码。
- DAO 的连接配置只从 Tomcat 进程的环境变量读取（`COURSE_DB_URL`、`COURSE_DB_USER`、`COURSE_DB_PASSWORD`），不在构造时连接数据库。
- 数据库连接或查询失败时，DAO 抛出不含敏感信息的运行时异常，由 Controller 统一返回 HTTP 500 / `INTERNAL_ERROR`。

## 4. 数据库初始化与连接配置

数据库的详细安装、初始化、专用账号创建和连接测试方法见 [db/README.md](db/README.md)，基本步骤：

1. 启动一个独立运行的 MySQL 服务（本实验使用 5.7.26）。
2. 用有建库权限的账号执行初始化脚本（可重复执行，不会破坏非实验数据）：

   ```bash
   mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 < db/init.sql
   ```

3. 建议创建只能访问 `course_system` 库的专用账号（参考 db/README.md）。
4. 通过**启动 Tomcat 的进程环境变量**注入连接配置：

   | 环境变量 | 说明 | 示例（占位密码） |
   | --- | --- | --- |
   | `COURSE_DB_URL` | JDBC 连接地址 | `jdbc:mysql://127.0.0.1:3306/course_system?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true` |
   | `COURSE_DB_USER` | 数据库专用账号 | `course_app` |
   | `COURSE_DB_PASSWORD` | 数据库密码 | `<你的密码>` |

   让 Tomcat 进程取得这些变量的常用方式（任选其一，修改后需重启 Tomcat）：

   - **Windows 命令行启动**：在启动 Tomcat 的同一个命令行窗口先 `set COURSE_DB_URL=...`，再执行 `catalina.bat run`；也可以写进 `Tomcat/bin/setenv.bat`。
   - **IDEA**：Run Configuration → Tomcat Server → Environment variables 中填入三个变量。
   - **系统环境变量**：在“系统属性 → 环境变量”中添加，然后重新打开终端并重启 Tomcat / IDE。

   真实密码只放在本机环境变量中，不写入仓库。

## 5. 构建与部署

```bash
# 1) 构建，输出 target/course-system.war
mvn clean package

# 2) 停止 Tomcat（或按重新部署流程清除旧部署）
#    删除 webapps/course-system/ 与 webapps/course-system.war

# 3) 部署新 WAR
copy target\course-system.war <Tomcat>\webapps\

# 4) 在设置了 COURSE_DB_* 环境变量的终端中启动 Tomcat
<Tomcat>\bin\catalina.bat run
```

访问地址：`http://localhost:8080/course-system/index.html`（Tomcat 的 HTTP 端口不同时替换端口）。

## 6. 测试账号（统一实验数据，均为虚构）

| 学号 | 姓名 | 密码 |
| --- | --- | --- |
| 20260001 | 张三 | demo123 |
| 20260002 | 李四 | demo456 |

课程数据：CS001 Web应用开发（余 15）、CS002 计算机网络（余 8）、CS003 数据库原理（余 0，已满）、CS004 操作系统（余 20）。

## 7. API 简介

所有响应：`Content-Type: application/json; charset=UTF-8`，`Cache-Control: no-store`，顶层字段为 `code`（String）、`message`（String）、`data`。

### POST ./api/login —— 学生登录

请求：`Content-Type: application/x-www-form-urlencoded; charset=UTF-8`，表单体 `studentId=...&password=...`。

| 情况 | HTTP | code |
| --- | --- | --- |
| 登录成功，建立新会话（30 分钟不活动失效），返回 `studentId`、`studentName` | 200 | `SUCCESS` |
| 学号不存在或密码错误（统一返回） | 401 | `INVALID_CREDENTIALS` |
| 缺少参数、参数为空白、参数重复、Content-Type 错误或缺失、URL 带查询串 | 400 | `INVALID_PARAMETER` |
| 数据库连接/查询失败等内部异常 | 500 | `INTERNAL_ERROR` |

登录成功时旧会话失效并建立新会话（`studentId` 属性，类型 String，最大不活动时间 1800 秒）；登录失败（400/401/500）时旧会话同样失效。

### GET ./api/courses —— 浏览可选课程

请求：浏览器自动携带 `JSESSIONID` Cookie，无需参数。

| 情况 | HTTP | code |
| --- | --- | --- |
| 已登录，返回 `remaining > 0` 的课程数组（统一数据为 CS001、CS002、CS004） | 200 | `SUCCESS` |
| 已登录但无可选课程，`data` 为 `[]` | 200 | `SUCCESS` |
| 未登录或会话失效 | 401 | `UNAUTHORIZED` |
| 内部异常（如数据库不可用） | 500 | `INTERNAL_ERROR` |

未声明的路径和 HTTP 方法由 Tomcat 默认处理（404 / 405）。

## 8. 已完成的验收测试

测试方式：`mvn clean package` 构建并部署到 Tomcat 10.1.62 后，用脚本发送原始 HTTP 请求（手工管理 Cookie），并在真实浏览器中操作页面。下表全部通过。

| 编号 | 测试操作 | 结果 |
| --- | --- | --- |
| T01 | 20260001/demo123 登录 | 200、SUCCESS，返回张三，跳转课程页 |
| T02 | 20260002/demo456 登录 | 200、SUCCESS，返回李四 |
| T03 | 正确学号、错误密码 | 401、INVALID_CREDENTIALS，无有效登录状态 |
| T04 | 不存在的学号 | 401、INVALID_CREDENTIALS |
| T05 | 缺少密码、空白学号、重复参数（另测：空请求体、错误/缺失 Content-Type、URL 带查询串） | 400、INVALID_PARAMETER |
| T06 | 新会话直接 GET /api/courses | 401、UNAUTHORIZED，未创建会话，无课程数据 |
| T07 | 登录后查询课程 | 200，data 为 3 条记录，字段、类型、值与规范一致 |
| T08 | 检查课程列表 | 无 CS003；顺序为 CS001、CS002、CS004 |
| T09 | 刷新课程页 | 会话保持，正常显示课程 |
| T10 | 清除 Cookie 后刷新课程页 | 401；页面提示“登录状态已失效”并返回登录页 |
| T11 | 登录成功后再次错误登录，再查询课程 | 后续课程请求返回 401 |
| T12 | 单独检查 DAO 和 Service | DAO 返回 4 门，Service 返回 3 门，`Student` 中无密码字段 |
| T13 | 从源码执行 Maven 打包和 Tomcat 部署 | `mvn clean package` 成功，WAR 内仅有 MySQL 驱动一个依赖 |
| T14 | 数据库中把 CS003 的 remaining 改为 1 / 恢复为 0 | 立即显示 / 消失 CS003（每次请求都真实查询数据库） |
| T15 | 停止实验数据库后请求登录和已登录课程 API | 500、INTERNAL_ERROR；恢复后复测正常 |
| 扩展 | 全部课程 remaining 设为 0 | 200、`data: []`，页面显示“暂无可选课程” |
| 扩展 | 学号大小写/首尾空格、密码大小写、SQL 注入式学号 | 均 401（DAO 精确匹配 + 参数化查询） |

手动复测示例（T14、T15）：

```sql
-- T14：在 MySQL 客户端执行，然后刷新课程页
UPDATE course_system.courses SET remaining = 1 WHERE course_id = 'CS003';
UPDATE course_system.courses SET remaining = 0 WHERE course_id = 'CS003';
-- 恢复全部统一数据：重新执行 db/init.sql
```

```bash
# 接口快速自测
curl -i -X POST http://localhost:8080/course-system/api/login \
  -H "Content-Type: application/x-www-form-urlencoded; charset=UTF-8" \
  -d "studentId=20260001&password=demo123" -c cookies.txt
curl -i http://localhost:8080/course-system/api/courses -b cookies.txt
```

## 9. 运行截图

| 登录页面 | 课程页面 |
| --- | --- |
| ![登录页面](screenshots/login.png) | ![课程页面](screenshots/courses.png) |

| 暂无可选课程 | 数据库不可用时的错误提示 |
| --- | --- |
| ![空状态](screenshots/courses-empty.png) | ![错误状态](screenshots/courses-error.png) |

## 10. 已知问题与说明

1. **Tomcat 默认访问日志会记录完整请求行**：若有客户端违反约定把登录参数放进 URL 查询串（服务端已返回 400），密码可能出现在 `logs/localhost_access_log.*.txt`。正常前端走 POST 请求体，不会出现该问题；生产环境应在 `conf/server.xml` 的 `AccessLogValve` 中去掉 `%r`（改用 `%m %U %H`）或关闭访问日志。
2. **明文密码仅为教学简化**：账号密码按指南要求以明文存储与比较，不能作为生产方案。
3. **未做真实 30 分钟超时等待**：会话最大不活动时间已按指南设为 1800 秒（代码中 `setMaxInactiveInterval(1800)`），验证了会话失效后的 401 与页面跳转，但没有实际等待 30 分钟。
4. **验证环境有限**：只在 Windows 11 + MySQL 5.7.26 + Tomcat 10.1.62 + JDK 17.0.4 + Maven 3.9.16 上实测；MySQL 8.0 与 Docker 部署方式未实测。
5. **无连接池**：按指南要求不使用连接池框架，DAO 每次查询新建并关闭一个 JDBC 连接，只适合实验规模。
6. **未包含的功能**：注册、注销、选课、退课、管理员等均不在本实验范围内。
7. **数据库超时**：DAO 中连接超时 5 秒、读取超时 10 秒，避免数据库不可用时请求长时间挂起。
