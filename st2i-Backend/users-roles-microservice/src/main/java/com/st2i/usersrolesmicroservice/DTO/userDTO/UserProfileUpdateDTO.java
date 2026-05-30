package com.st2i.usersrolesmicroservice.DTO.userDTO;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfileUpdateDTO {

    @NotBlank
    @Size(max = 255)
    private String firstName;

    @NotBlank
    @Size(max = 255)
    private String lastName;

    @NotBlank
    @Email
    @Size(max = 255)
    private String email;

    @NotBlank
    @Pattern(regexp = "^[0-9]{8}$", message = "Phone must be 8 digits")
    private String phone;

    private String photoUrl;

    @NotBlank
    @Pattern(regexp = "^(Male|Female)$", message = "Sex must be Male or Female")
    private String sex;



}