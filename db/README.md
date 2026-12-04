# 实验数据库初始化与连接说明

## 1. 数据库产品与版本

- **数据库产品**：MySQL Community Server（独立运行的外部关系型数据库服务）
- **实测版本**：MySQL 5.7.26（Windows）。初始化脚本与 Connector/J 8.0.33 同样适用于 MySQL 8.0.x，但本实验未在 8.0 上实测
- **字符集与排序规则**：`utf8mb4` / `utf8mb4_unicode_ci`；主键列 `student_id`、`course_id` 及 `password` 使用 `utf8mb4_bin` 保证区分大小写与精确匹配
- **存储引擎**：InnoDB

## 2. JDBC 驱动 Maven 坐标

已在项目根目录 [pom.xml](../pom.xml) 中声明（打包时自动进入 WAR 的 `WEB-INF/lib/`）：

```xml
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <version>8.0.33</version>
    <scope>runtime</scope>
</dependency>
```

## 3. 安装与启动 MySQL

任选以下一种方式启动独立运行的 MySQL 服务（确保服务独立于 Tomcat 运行）：

### 方式 A：本机安装 MySQL（Windows / Linux / macOS）

1. 从 [MySQL 官网](https://dev.mysql.com/downloads/mysql/) 安装 MySQL 5.7 或 8.0（或使用本机已有 MySQL 安装）。
2. 启动 MySQL 服务（Windows 服务管理器中启动 `MySQL` 服务，或在命令行运行 `mysqld --defaults-file=<my.ini>`）。
3. 确认 MySQL 监听端口（默认 `3306`）已启动。

### 方式 B：使用 Docker 启动 MySQL（可选，本实验未实测）

```bash
docker run -d --name course-mysql \
  -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=<你的root密码> \
  mysql:8.0 --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci
```

## 4. 初始化数据库与实验数据

### 步骤 1：执行初始化脚本

确保命令行客户端使用 `utf8mb4` 编码执行 [init.sql](./init.sql)：

```bash
mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 < db/init.sql
```

> **执行顺序与重复执行说明**：
> - 本脚本包含建库（`CREATE DATABASE IF NOT EXISTS`）、建表（`CREATE TABLE IF NOT EXISTS`）与数据写入（`INSERT ... ON DUPLICATE KEY UPDATE`），单文件按顺序执行即可。
> - 重复执行不会删除或破坏数据库中的其他业务库或非实验表，只会把 `course_system` 中的 2 条学生记录与 4 门课程记录恢复为统一实验初始值。

### 步骤 2：创建实验专用最小权限账号（推荐）

应用运行仅需要查询 `course_system` 库中的 `students` 与 `courses` 表，无需使用管理员账号：

```sql
CREATE USER IF NOT EXISTS 'course_app'@'localhost' IDENTIFIED BY '<REPLACE_WITH_APP_PASSWORD>';
CREATE USER IF NOT EXISTS 'course_app'@'127.0.0.1' IDENTIFIED BY '<REPLACE_WITH_APP_PASSWORD>';
GRANT SELECT ON `course_system`.* TO 'course_app'@'localhost';
GRANT SELECT ON `course_system`.* TO 'course_app'@'127.0.0.1';
FLUSH PRIVILEGES;
```

> 请将 `<REPLACE_WITH_APP_PASSWORD>` 替换为自己设置的本地实验密码，**切勿将真实密码提交到 Git 仓库**。

## 5. 环境变量配置示例

DAO 层（`edu.course.dao.CourseDao`）通过读取 Tomcat 进程环境变量获取连接配置：

| 环境变量 | 说明 | 示例值（占位密码） |
| --- | --- | --- |
| `COURSE_DB_URL` | MySQL JDBC 连接 URL | `jdbc:mysql://127.0.0.1:3306/course_system?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true` |
| `COURSE_DB_USER` | 数据库专用账号 | `course_app` |
| `COURSE_DB_PASSWORD` | 数据库专用密码 | `<REPLACE_WITH_APP_PASSWORD>` |

### 在 Tomcat 中配置环境变量（推荐通过 `setenv` 脚本或启动终端注入）

- **Windows（CMD / `bin/setenv.bat`）**：

```bat
set "COURSE_DB_URL=jdbc:mysql://127.0.0.1:3306/course_system?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
set "COURSE_DB_USER=course_app"
set "COURSE_DB_PASSWORD=<REPLACE_WITH_APP_PASSWORD>"
```

- **Linux / macOS / Git Bash（`bin/setenv.sh`）**：

```bash
export COURSE_DB_URL="jdbc:mysql://127.0.0.1:3306/course_system?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
export COURSE_DB_USER="course_app"
export COURSE_DB_PASSWORD="<REPLACE_WITH_APP_PASSWORD>"
```

- **IntelliJ IDEA / VS Code**：在 Tomcat Run Configuration 的 **Environment variables** 中添加上述三个变量。

> 修改环境变量后，必须重启 Tomcat 进程使新配置生效。不要将包含真实密码的 `setenv.bat` / `setenv.sh` 提交至 Git 仓库。

## 6. 连接与数据验证方法

使用专用账号登录 MySQL 并检查中文数据与字段值：

```bash
mysql -h 127.0.0.1 -P 3306 -u course_app -p --default-character-set=utf8mb4 course_system \
  -e "SELECT student_id, student_name FROM students ORDER BY student_id; SELECT * FROM courses ORDER BY course_id;"
```

预期输出：
- `students` 表包含 `20260001`（张三）、`20260002`（李四）共 2 条记录；
- `courses` 表包含 `CS001`、`CS002`、`CS003`（`remaining = 0`）、`CS004` 共 4 条记录，中文显示正常无乱码。

## 7. 常见连接问题排查

应用返回 `500 / INTERNAL_ERROR` 时，错误信息会写入 Tomcat 的 `logs/localhost.<日期>.log`，其中只包含 SQLState 与错误码：

| SQLState / 错误码 | 常见原因 |
| --- | --- |
| 未配置（日志提示 URL is not configured） | Tomcat 进程没有取得 `COURSE_DB_URL`，设置后重启 Tomcat |
| `08001` / `08S01` | 数据库服务未启动，或 URL 中的主机、端口不对 |
| `28000` / `1045` | 数据库账号或密码错误 |
| `42000` / `1049` | URL 中的数据库名不对（未执行 init.sql） |
| `42000` / `1142` | 账号没有 `course_system` 库的查询权限（未 GRANT） |
