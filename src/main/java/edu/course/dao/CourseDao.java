package edu.course.dao;

import edu.course.model.Course;
import edu.course.model.StudentAccount;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class CourseDao {

    private static final String ENV_DB_URL = "COURSE_DB_URL";
    private static final String ENV_DB_USER = "COURSE_DB_USER";
    private static final String ENV_DB_PASSWORD = "COURSE_DB_PASSWORD";

    private static final String SQL_FIND_STUDENT_BY_ID =
            "SELECT student_id, student_name, password FROM students WHERE student_id = ?";

    private static final String SQL_FIND_ALL_COURSES =
            "SELECT course_id, course_name, teacher_name, credits, capacity, remaining "
                    + "FROM courses ORDER BY course_id ASC";

    private static final String MYSQL_DRIVER_CLASS = "com.mysql.cj.jdbc.Driver";

    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;

    public CourseDao() {
        this.dbUrl = System.getenv(ENV_DB_URL);
        this.dbUser = System.getenv(ENV_DB_USER);
        this.dbPassword = System.getenv(ENV_DB_PASSWORD);
    }

    public StudentAccount findStudentById(String studentId) {
        if (studentId == null || studentId.isEmpty()) {
            return null;
        }

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_STUDENT_BY_ID)) {
            statement.setString(1, studentId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    String foundId = rs.getString("student_id");
                    if (studentId.equals(foundId)) {
                        return new StudentAccount(
                                foundId,
                                rs.getString("student_name"),
                                rs.getString("password")
                        );
                    }
                }
            }
            return null;
        } catch (SQLException e) {
            throw new IllegalStateException("Database query failed: " + describe(e));
        }
    }

    public List<Course> findAllCourses() {
        List<Course> courses = new ArrayList<>();

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_ALL_COURSES);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                courses.add(new Course(
                        rs.getString("course_id"),
                        rs.getString("course_name"),
                        rs.getString("teacher_name"),
                        rs.getInt("credits"),
                        rs.getInt("capacity"),
                        rs.getInt("remaining")
                ));
            }
            return List.copyOf(courses);
        } catch (SQLException e) {
            throw new IllegalStateException("Database query failed: " + describe(e));
        }
    }

    private Connection openConnection() throws SQLException {
        if (dbUrl == null || dbUrl.isBlank()) {
            throw new IllegalStateException("Database connection URL is not configured");
        }

        ensureDriverLoaded();

        Properties props = new Properties();
        if (dbUser != null && !dbUser.isEmpty()) {
            props.setProperty("user", dbUser);
        }
        if (dbPassword != null) {
            props.setProperty("password", dbPassword);
        }
        if (!dbUrl.contains("connectTimeout=")) {
            props.setProperty("connectTimeout", "5000");
        }
        if (!dbUrl.contains("socketTimeout=")) {
            props.setProperty("socketTimeout", "10000");
        }
        return DriverManager.getConnection(dbUrl, props);
    }

    private static void ensureDriverLoaded() {
        try {
            Class.forName(MYSQL_DRIVER_CLASS);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("JDBC driver class not found");
        }
    }

    /**
     * 只提取 SQLState 与厂商错误码用于排查，不带原始异常信息（其中可能含主机、账号等连接细节）。
     */
    private static String describe(SQLException e) {
        String state = e.getSQLState();
        return "SQLState=" + (state != null && !state.isBlank() ? state : "UNKNOWN")
                + ", errorCode=" + e.getErrorCode();
    }
}
