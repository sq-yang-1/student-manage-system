package com.student.controller;

import com.student.entity.Person;
import com.student.entity.PersonStyle;
import com.student.security.PersonPrincipal;
import com.student.service.AccountService;
import com.student.service.OperationAuditService;
import com.student.service.PersonService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class PersonAdminController {

    private final PersonService personService;
    private final PasswordEncoder passwordEncoder;
    private final AccountService accountService;
    private final OperationAuditService operationAuditService;

    public PersonAdminController(
            PersonService personService,
            PasswordEncoder passwordEncoder,
            AccountService accountService,
            OperationAuditService operationAuditService
    ) {
        this.personService = personService;
        this.passwordEncoder = passwordEncoder;
        this.accountService = accountService;
        this.operationAuditService = operationAuditService;
    }

    public record CreateUserRequest(
            @NotBlank(message = "用户名不能为空")
            @Size(max = 11, message = "用户名长度不能超过11")
            String name,

            @NotBlank(message = "密码不能为空")
            @Size(min = 6, max = 32, message = "密码长度需在6~32之间")
            String password,

            @Email(message = "邮箱格式不正确")
            @Size(max = 32, message = "邮箱长度不能超过32")
            String mail,

            @Min(value = 1, message = "用户类型只能为1~3")
            @Max(value = 3, message = "用户类型只能为1~3")
            Integer style
    ) {
    }

    public record UserResponse(
            Integer personId,
            String name,
            String mail,
            Integer style
    ) {
        public static UserResponse from(Person p) {
            return new UserResponse(p.getPersonId(), p.getName(), p.getMail(), p.getStyle());
        }
    }

    @GetMapping
    public Map<String, Object> listUsers(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
    
    return personService.pageUsers(page, size);
}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest req) {
        if (personService.existsByName(req.name())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已存在");
        }

        Person p = new Person();
        p.setName(req.name());
        p.setPassword(passwordEncoder.encode(req.password()));
        p.setMail(req.mail());
        p.setStyle(req.style() == null ? PersonStyle.STUDENT : req.style());

        personService.save(p);
        return UserResponse.from(p);
    }

    @DeleteMapping("/{personId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@AuthenticationPrincipal PersonPrincipal principal, @PathVariable Integer personId) {
        accountService.deleteUserByPersonId(personId);
        operationAuditService.record(
                principal.getPerson().getPersonId(),
                principal.getPerson().getStyle(),
                "DELETE_USER",
                "Person",
                personId,
                "管理员删除用户"
        );
    }
}
