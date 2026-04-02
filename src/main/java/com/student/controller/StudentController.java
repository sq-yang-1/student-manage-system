package com.student.controller;

import com.student.entity.Person;
import com.student.entity.PersonStyle;
import com.student.entity.StuInfo;
import com.student.service.PersonService;
import com.student.service.StuInfoService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;


@RestController
@RequestMapping("/api/v1/students")
@PreAuthorize("hasAnyRole('ADMIN','COMPANY','TEACHER')")
public class StudentController {

    @Resource
    private PersonService personService;

    @Resource
    private StuInfoService stuInfoService;

    public record StudentInfoResponse(
            Integer personId,
            String username,
            String name,
            String sex,
            String no,
            String className,
            String grade,
            String col,
            String teacher,
            String mail
    ) {
        public static StudentInfoResponse from(Person person, StuInfo stuInfo) {
            return new StudentInfoResponse(
                    person.getPersonId(),
                    person.getUsername(),
                    stuInfo != null ? stuInfo.getName() : null,
                    stuInfo != null ? stuInfo.getSex() : null,
                    stuInfo != null ? stuInfo.getNo() : null,
                    stuInfo != null ? stuInfo.getClassName() : null,
                    stuInfo != null ? stuInfo.getGrade() : null,
                    stuInfo != null ? stuInfo.getCol() : null,
                    stuInfo != null ? stuInfo.getTeacher() : null,
                    person.getMail()
            );
        }
    }

    @GetMapping
    public List<StudentInfoResponse> listStudents(
            @RequestParam(value = "page", required = false, defaultValue = "1") Integer page,
            @RequestParam(value = "size", required = false, defaultValue = "20") Integer size,
            HttpServletResponse response
    ) {
        // 获取所有学生用户（style=1表示学生）
        List<Person> all = personService.listByStyle(PersonStyle.STUDENT).stream()
                .sorted(Comparator.comparing(Person::getPersonId, Comparator.nullsLast(Integer::compareTo)).reversed())
                .toList();
        List<Person> persons = paginate(all, page, size);
        writePageHeaders(response, all.size(), page, size);

        return persons.stream()
                .map(person -> {
                    // 根据personId获取对应的StuInfo信息
                    StuInfo stuInfo = stuInfoService.getById(person.getPersonId());
                    return StudentInfoResponse.from(person, stuInfo);
                })
                .toList();
    }

    private <T> List<T> paginate(List<T> source, Integer page, Integer size) {
        if (source == null || source.isEmpty()) {
            return List.of();
        }
        int safePage = page == null ? 1 : Math.max(1, page);
        int safeSize = size == null ? 20 : Math.max(1, Math.min(size, 500));
        int from = (safePage - 1) * safeSize;
        if (from >= source.size()) {
            return List.of();
        }
        int to = Math.min(source.size(), from + safeSize);
        return source.subList(from, to);
    }

    private void writePageHeaders(HttpServletResponse response, int total, Integer page, Integer size) {
        if (response == null) {
            return;
        }
        int safePage = page == null ? 1 : Math.max(1, page);
        int safeSize = size == null ? 20 : Math.max(1, Math.min(size, 500));
        int from = (safePage - 1) * safeSize;
        boolean hasNext = from + safeSize < total;
        response.setHeader("X-Total-Count", String.valueOf(total));
        response.setHeader("X-Page", String.valueOf(safePage));
        response.setHeader("X-Size", String.valueOf(safeSize));
        response.setHeader("X-Has-Next", String.valueOf(hasNext));
    }
}
