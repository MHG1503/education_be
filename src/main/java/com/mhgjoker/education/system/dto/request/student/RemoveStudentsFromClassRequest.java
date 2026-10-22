package com.mhgjoker.education.system.dto.request.student;

import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RemoveStudentsFromClassRequest {

    Long classId;

    List<Long> studentIds;

}
