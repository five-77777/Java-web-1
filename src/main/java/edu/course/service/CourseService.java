package edu.course.service;

import edu.course.dao.CourseDao;
import edu.course.model.Course;
import edu.course.model.Student;
import edu.course.model.StudentAccount;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class CourseService {

    private final CourseDao dao;

    public CourseService(CourseDao dao) {
        this.dao = Objects.requireNonNull(dao, "CourseDao must not be null");
    }

    public Student login(String studentId, String password) {
        if (studentId == null || studentId.isBlank() || password == null || password.isBlank()) {
            return null;
        }

        StudentAccount account = dao.findStudentById(studentId);
        if (account == null) {
            return null;
        }

        if (!studentId.equals(account.studentId()) || !password.equals(account.password())) {
            return null;
        }

        return new Student(account.studentId(), account.studentName());
    }

    public List<Course> getAvailableCourses() {
        List<Course> allCourses = dao.findAllCourses();
        if (allCourses == null || allCourses.isEmpty()) {
            return List.of();
        }

        List<Course> available = new ArrayList<>();
        for (Course course : allCourses) {
            if (course != null && course.remaining() > 0) {
                available.add(course);
            }
        }
        available.sort(Comparator.comparing(
                Course::courseId,
                Comparator.nullsLast(Comparator.naturalOrder())
        ));
        return List.copyOf(available);
    }
}
