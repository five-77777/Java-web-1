package edu.course.controller;

import edu.course.dao.CourseDao;
import edu.course.model.Course;
import edu.course.service.CourseService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

@WebServlet("/api/courses")
public class CourseServlet extends HttpServlet {

    private final CourseService service = new CourseService(new CourseDao());

    public CourseServlet() {
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        try {
            HttpSession session = req.getSession(false);
            Object studentIdAttr = (session != null)
                    ? session.getAttribute(ApiJsonSupport.SESSION_STUDENT_ID_KEY)
                    : null;

            if (!(studentIdAttr instanceof String studentId) || studentId.isBlank()) {
                ApiJsonSupport.writeError(
                        resp,
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "UNAUTHORIZED",
                        "请先登录"
                );
                return;
            }

            List<Course> availableCourses = service.getAvailableCourses();
            ApiJsonSupport.writeCoursesSuccess(resp, availableCourses);
        } catch (RuntimeException e) {
            getServletContext().log("CourseServlet internal error: " + e.getClass().getSimpleName()
                    + " - " + e.getMessage());
            if (!resp.isCommitted()) {
                ApiJsonSupport.writeError(
                        resp,
                        HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "INTERNAL_ERROR",
                        "服务器内部错误"
                );
            }
        }
    }
}
