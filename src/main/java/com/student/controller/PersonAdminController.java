package com.student.controller;

import com.student.entity.Person;
import com.student.service.AccountService;
import com.student.service.PersonService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class PersonAdminController {

    private final PersonService personService;
    private final PasswordEncoder passwordEncoder;
    private final AccountService accountService;

    public PersonAdminController(PersonService personService, PasswordEncoder passwordEncoder, AccountService accountService) {
        this.personService = personService;
        this.passwordEncoder = passwordEncoder;
        this.accountService = accountService;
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

            @Min(value = 1, message = "用户类型只能为1或2")
            @Max(value = 2, message = "用户类型只能为1或2")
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
    public List<UserResponse> listUsers() {
        return personService.list().stream().map(UserResponse::from).toList();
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
        p.setStyle(req.style() == null ? 1 : req.style());

        personService.save(p);
        return UserResponse.from(p);
    }

    @DeleteMapping("/{personId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable Integer personId) {
        accountService.deleteUserByPersonId(personId);
    }
}

