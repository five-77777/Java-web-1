package edu.course.controller;

import edu.course.dao.CourseDao;
import edu.course.model.Student;
import edu.course.service.CourseService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/api/login")
public class LoginServlet extends HttpServlet {

    private static final String FORM_CONTENT_TYPE = "application/x-www-form-urlencoded";

    private final CourseService service = new CourseService(new CourseDao());

    public LoginServlet() {
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");

        try {
            if (req.getQueryString() != null || !isFormUrlEncoded(req.getContentType())) {
                failInvalidParameter(req, resp);
                return;
            }

            String[] studentIds;
            String[] passwords;
            try {
                studentIds = req.getParameterValues("studentId");
                passwords = req.getParameterValues("password");
            } catch (IllegalArgumentException | IllegalStateException e) {
                failInvalidParameter(req, resp);
                return;
            }

            if (!isSingleNonBlankValue(studentIds) || !isSingleNonBlankValue(passwords)) {
                failInvalidParameter(req, resp);
                return;
            }

            String studentId = studentIds[0];
            String password = passwords[0];
            Student student = service.login(studentId, password);

            if (student == null) {
                ApiJsonSupport.invalidateSessionIfExists(req);
                ApiJsonSupport.writeError(
                        resp,
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "INVALID_CREDENTIALS",
                        "学号或密码错误"
                );
                return;
            }

            ApiJsonSupport.invalidateSessionIfExists(req);
            HttpSession session = req.getSession(true);
            session.setMaxInactiveInterval(ApiJsonSupport.SESSION_MAX_INACTIVE_SECONDS);
            session.setAttribute(ApiJsonSupport.SESSION_STUDENT_ID_KEY, student.studentId());
            ApiJsonSupport.writeStudentSuccess(resp, student);
        } catch (RuntimeException e) {
            ApiJsonSupport.invalidateSessionIfExists(req);
            getServletContext().log("LoginServlet internal error: " + e.getClass().getSimpleName()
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

    private static void failInvalidParameter(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        ApiJsonSupport.invalidateSessionIfExists(req);
        ApiJsonSupport.writeError(
                resp,
                HttpServletResponse.SC_BAD_REQUEST,
                "INVALID_PARAMETER",
                "学号和密码参数无效"
        );
    }

    private static boolean isFormUrlEncoded(String contentType) {
        if (contentType == null) {
            return false;
        }
        int semicolonIndex = contentType.indexOf(';');
        String mediaType = (semicolonIndex >= 0 ? contentType.substring(0, semicolonIndex) : contentType).trim();
        return FORM_CONTENT_TYPE.equalsIgnoreCase(mediaType);
    }

    private static boolean isSingleNonBlankValue(String[] values) {
        return values != null && values.length == 1 && values[0] != null && !values[0].isBlank();
    }
}
