package com.mhgjoker.education.system.service.impl;

import com.mhgjoker.education.system.dto.response.education_level.EducationLevelResponse;
import com.mhgjoker.education.system.entity.EducationLevelEntity;
import com.mhgjoker.education.system.mapper.EducationLevelMapper;
import com.mhgjoker.education.system.repository.EducationLevelRepository;
import com.mhgjoker.education.system.repository.GradeRepository;
import com.mhgjoker.education.system.service.EducationLevelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EducationLevelServiceImpl implements EducationLevelService {

    private final EducationLevelRepository repository;
    private final GradeRepository gradeRepository;
    private final EducationLevelMapper educationLevelMapper;

    @Override
    public List<EducationLevelResponse> list() {
        return repository.findAll().stream().map(educationLevelMapper::entityToResponse).toList();
    }

    @Override
    public EducationLevelResponse detail(Long id) {
        return educationLevelMapper.entityToResponse(repository.findById(id).orElse(null));
    }

    @Override
    public EducationLevelResponse saveOrUpdate(EducationLevelEntity examEntity) {
        return educationLevelMapper.entityToResponse(repository.save(examEntity));
    }

    @Override
    public boolean deleteById(Long id) {
        boolean isDeleted = false;
        if (repository.existsById(id)) {
            // Hibernate tự gán null cho khối lớp thay vì báo lỗi khóa ngoại, nên phải chặn tại đây.
            if (gradeRepository.existsByEducationLevel_Id(id)) {
                throw new IllegalStateException("Cấp học đang có khối lớp nên không thể xóa");
            }
            repository.deleteById(id);
            isDeleted = true;
        }
        return isDeleted;
    }
}
