package edu.course.controller;

import edu.course.model.Course;
import edu.course.model.Student;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

final class ApiJsonSupport {

    static final String SESSION_STUDENT_ID_KEY = "studentId";
    static final int SESSION_MAX_INACTIVE_SECONDS = 1800;

    private ApiJsonSupport() {
    }

    static void invalidateSessionIfExists(HttpServletRequest req) {
        HttpSession existing = req.getSession(false);
        if (existing != null) {
            try {
                existing.invalidate();
            } catch (IllegalStateException ignored) {
                // Session was already invalidated.
            }
        }
    }

    static void writeStudentSuccess(HttpServletResponse resp, Student student) throws IOException {
        StringBuilder sb = new StringBuilder(128);
        sb.append('{');
        appendField(sb, "code", "SUCCESS");
        sb.append(',');
        appendField(sb, "message", "登录成功");
        sb.append(",\"data\":{");
        appendField(sb, "studentId", student.studentId());
        sb.append(',');
        appendField(sb, "studentName", student.studentName());
        sb.append("}}");
        writeJson(resp, HttpServletResponse.SC_OK, sb.toString());
    }

    static void writeCoursesSuccess(HttpServletResponse resp, List<Course> courses) throws IOException {
        List<Course> safeCourses = (courses != null) ? courses : List.of();
        StringBuilder sb = new StringBuilder(Math.max(128, safeCourses.size() * 120));
        sb.append('{');
        appendField(sb, "code", "SUCCESS");
        sb.append(',');
        appendField(sb, "message", "查询成功");
        sb.append(",\"data\":[");
        for (int i = 0; i < safeCourses.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            Course course = safeCourses.get(i);
            sb.append('{');
            appendField(sb, "courseId", course.courseId());
            sb.append(',');
            appendField(sb, "courseName", course.courseName());
            sb.append(',');
            appendField(sb, "teacherName", course.teacherName());
            sb.append(",\"credits\":").append(course.credits());
            sb.append(",\"capacity\":").append(course.capacity());
            sb.append(",\"remaining\":").append(course.remaining());
            sb.append('}');
        }
        sb.append("]}");
        writeJson(resp, HttpServletResponse.SC_OK, sb.toString());
    }

    static void writeError(HttpServletResponse resp, int status, String code, String message)
            throws IOException {
        StringBuilder sb = new StringBuilder(96);
        sb.append('{');
        appendField(sb, "code", code);
        sb.append(',');
        appendField(sb, "message", message);
        sb.append(",\"data\":null}");
        writeJson(resp, status, sb.toString());
    }

    private static void writeJson(HttpServletResponse resp, int status, String json) throws IOException {
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json; charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.setStatus(status);
        PrintWriter writer = resp.getWriter();
        writer.write(json);
        writer.flush();
    }

    private static void appendField(StringBuilder sb, String name, String value) {
        appendJsonString(sb, name);
        sb.append(':');
        appendJsonString(sb, value);
    }

    private static void appendJsonString(StringBuilder sb, String value) {
        if (value == null) {
            sb.append("null");
            return;
        }
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
                }
            }
        }
        sb.append('"');
    }
}
