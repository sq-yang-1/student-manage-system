package com.student.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.student.entity.Person;
import com.student.entity.StuInfo;
import com.student.mapper.PersonMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PersonService extends ServiceImpl<PersonMapper, Person> {

    private final StuInfoService stuInfoService;

    public PersonService(StuInfoService stuInfoService) {
        this.stuInfoService = stuInfoService;
    }

    public boolean existsByUsername(String username) {
        return this.exists(new LambdaQueryWrapper<Person>().eq(Person::getUsername, username));
    }

    // 在PersonService.java中添加
    public List<Person> listByStyle(Integer style) {
        return this.list(new LambdaQueryWrapper<Person>().eq(Person::getStyle, style));
    }
    
    public Map<String, Object> pageUsers(int page, int size, String keyword, Integer style, String studentNo) {
        String normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase();
        String normalizedStudentNo = studentNo == null ? "" : studentNo.trim().toLowerCase();

        List<Person> filtered = this.list().stream()
                .filter(user -> style == null || style.equals(user.getStyle()))
                .filter(user -> matchKeyword(user, normalizedKeyword))
                .filter(user -> matchStudentNo(user, normalizedStudentNo))
                .sorted((a, b) -> Integer.compare(
                        b.getPersonId() == null ? -1 : b.getPersonId(),
                        a.getPersonId() == null ? -1 : a.getPersonId()))
                .toList();

        long total = filtered.size();
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, size);
        int offset = (safePage - 1) * safeSize;
        List<Person> users = offset >= filtered.size()
                ? List.of()
                : filtered.subList(offset, Math.min(filtered.size(), offset + safeSize));

        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / safeSize);

        Map<String, Object> result = new HashMap<>();
        result.put("users", users);
        result.put("total", total);
        result.put("totalPages", totalPages);
        result.put("currentPage", safePage);
        result.put("pageSize", safeSize);
        
        return result;
    }

    private boolean matchKeyword(Person user, String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return true;
        }
        String username = user.getUsername() == null ? "" : user.getUsername().toLowerCase();
        String mail = user.getMail() == null ? "" : user.getMail().toLowerCase();
        String personId = user.getPersonId() == null ? "" : String.valueOf(user.getPersonId());
        return username.contains(keyword) || mail.contains(keyword) || personId.contains(keyword);
    }

    private boolean matchStudentNo(Person user, String studentNo) {
        if (!StringUtils.hasText(studentNo)) {
            return true;
        }
        StuInfo info = stuInfoService.getById(user.getPersonId());
        if (info == null || !StringUtils.hasText(info.getNo())) {
            return false;
        }
        return info.getNo().toLowerCase().contains(studentNo);
    }
}
