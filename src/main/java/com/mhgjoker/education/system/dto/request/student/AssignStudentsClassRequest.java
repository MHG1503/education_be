package com.mhgjoker.education.system.dto.request.student;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.List;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AssignStudentsClassRequest {

    @NotNull @Positive Long classId;

    @NotEmpty List<@NotNull @Positive Long> studentIds;
}
