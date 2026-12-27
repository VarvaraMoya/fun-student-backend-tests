package com.example.student.controller;

import com.example.student.dto.user.UserRequest;
import com.example.student.dto.user.UserResponse;
import com.example.student.dto.user.UserResponseList;
import com.example.student.mapper.UserMapper;
import com.example.student.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@SecurityRequirement(name="bearerAuth")
@Tag(name="Пользователи", description="Управление учётными записями для SUPER_ADMIN")
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class UserController {
    private final UserService userService;

    @Operation(summary="Получить список пользователей")
    @GetMapping
    public UserResponseList getAllUsers() {
        return userService.findAll();
    }

    @Operation(summary="Изменить роли пользователя",
            description="Учётная запись определяется по текущему email в теле запроса. Возвращается пустой ответ 200.",
            parameters=@Parameter(name="id",
                    in=ParameterIn.PATH, required=true,
                    schema=@Schema(type="integer", format="int64")))
    @ApiResponse(responseCode="200", description="Роли обновлены",
            content=@Content)
    @PutMapping("/{id}")
    public UserResponse updateUser(@RequestBody UserRequest userRequest) {
        return userService.updateUser(userRequest);
    }

    @Operation(summary="Создать пользователя")
    @PostMapping("/save")
    public UserResponse save(@RequestBody UserRequest userRequest) {
        return userService.save(userRequest);
    }

    @Operation(summary="Удалить пользователя")
    @DeleteMapping("/{id}")
    public void deleteById(@PathVariable Long id) {
        userService.deleteById(id);
    }
}
