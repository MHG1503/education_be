package com.mhgjoker.education.system.config;

import com.mhgjoker.education.system.entity.*;
import com.mhgjoker.education.system.repository.*;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "demo-data.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final String DEMO_PASSWORD = "Education@123";
    private static final List<String> SUBJECT_NAMES = List.of(
            "Toán học", "Ngữ văn", "Tiếng Anh", "Vật lý", "Hóa học", "Sinh học",
            "Lịch sử", "Địa lý", "Tin học", "Công nghệ", "Giáo dục kinh tế và pháp luật", "Giáo dục thể chất"
    );

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final EducationLevelRepository educationLevelRepository;
    private final GradeRepository gradeRepository;
    private final SubjectRepository subjectRepository;
    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final TeacherSubjectRepository teacherSubjectRepository;
    private final TeachingAssignmentRepository teachingAssignmentRepository;
    private final QuestionRepository questionRepository;
    private final ExamRepository examRepository;
    private final ExamResultRepository examResultRepository;
    private final UserAnswerRepository userAnswerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Map<String, RoleEntity> roles = ensureRoles();
        ensureUser("demo.admin", "admin.demo@education.local", "Quản trị viên Demo", roles.get("ADMIN"));
        Map<String, SubjectEntity> subjects = ensureSubjects();
        Map<String, GradeEntity> grades = ensureOrganization();
        List<TeacherEntity> teachers = ensureTeachers(roles.get("TEACHER"));
        List<SchoolClassEntity> classes = ensureClasses(grades, teachers);
        List<StudentEntity> students = ensureStudents(roles.get("STUDENT"), classes);
        ensureAssignments(teachers, subjects, classes);
        Map<String, List<QuestionEntity>> questions = ensureQuestions(subjects, teachers);
        List<ExamEntity> exams = ensureExams(subjects, grades, questions, classes, teachers);
        ensureResults(students, exams);
    }

    private Map<String, RoleEntity> ensureRoles() {
        Map<String, RoleEntity> result = roleRepository.findAll().stream()
                .collect(Collectors.toMap(RoleEntity::getName, Function.identity(), (a, b) -> a));
        Map<String, String> descriptions = Map.of(
                "ADMIN", "Quản trị toàn bộ hệ thống",
                "TEACHER", "Giáo viên phụ trách lớp học và nội dung",
                "STUDENT", "Học sinh tham gia học tập và kỳ thi"
        );
        descriptions.forEach((name, description) -> result.computeIfAbsent(name,
                key -> roleRepository.save(new RoleEntity(key, description))));
        return result;
    }

    private Map<String, SubjectEntity> ensureSubjects() {
        Map<String, SubjectEntity> existing = subjectRepository.findAll().stream()
                .collect(Collectors.toMap(SubjectEntity::getSubjectName, Function.identity(), (a, b) -> a));
        for (String name : SUBJECT_NAMES) {
            existing.computeIfAbsent(name, key -> subjectRepository.save(SubjectEntity.builder().subjectName(key).build()));
        }
        return existing;
    }

    private Map<String, GradeEntity> ensureOrganization() {
        Map<String, EducationLevelEntity> levels = educationLevelRepository.findAll().stream()
                .collect(Collectors.toMap(EducationLevelEntity::getCode, Function.identity(), (a, b) -> a));
        levels.computeIfAbsent("THCS", key -> educationLevelRepository.save(EducationLevelEntity.builder()
                .code("THCS").name("Trung học cơ sở").build()));
        levels.computeIfAbsent("THPT", key -> educationLevelRepository.save(EducationLevelEntity.builder()
                .code("THPT").name("Trung học phổ thông").build()));

        Map<String, GradeEntity> grades = gradeRepository.findAll().stream()
                .collect(Collectors.toMap(GradeEntity::getGradeName, Function.identity(), (a, b) -> a));
        for (int number = 6; number <= 12; number++) {
            String name = "Khối " + number;
            EducationLevelEntity level = number <= 9 ? levels.get("THCS") : levels.get("THPT");
            grades.computeIfAbsent(name, key -> gradeRepository.save(GradeEntity.builder()
                    .gradeName(key).educationLevel(level).build()));
        }
        return grades;
    }

    private List<TeacherEntity> ensureTeachers(RoleEntity role) {
        String[][] data = {
                {"Nguyễn Minh Anh", "minhanh.gv@education.demo", "0901000001"},
                {"Trần Thu Hà", "thuha.gv@education.demo", "0901000002"},
                {"Lê Quốc Bảo", "quocbao.gv@education.demo", "0901000003"},
                {"Phạm Hoàng Lan", "hoanglan.gv@education.demo", "0901000004"},
                {"Vũ Đức Thành", "ducthanh.gv@education.demo", "0901000005"},
                {"Đỗ Ngọc Mai", "ngocmai.gv@education.demo", "0901000006"},
                {"Bùi Thanh Tùng", "thanhtung.gv@education.demo", "0901000007"},
                {"Hoàng Hải Yến", "haiyen.gv@education.demo", "0901000008"},
                {"Đặng Tuấn Kiệt", "tuankiet.gv@education.demo", "0901000009"},
                {"Ngô Khánh Linh", "khanhlinh.gv@education.demo", "0901000010"},
                {"Dương Việt Hùng", "viethung.gv@education.demo", "0901000011"},
                {"Mai Phương Thảo", "phuongthao.gv@education.demo", "0901000012"}
        };
        Map<String, TeacherEntity> existing = teacherRepository.findAll().stream()
                .collect(Collectors.toMap(TeacherEntity::getEmail, Function.identity(), (a, b) -> a));
        for (int i = 0; i < data.length; i++) {
            String[] row = data[i];
            if (existing.containsKey(row[1])) continue;
            UserEntity user = ensureUser("gv" + String.format("%02d", i + 1), row[1], row[0], role);
            TeacherEntity teacher = teacherRepository.save(TeacherEntity.builder()
                    .user(user).fullName(row[0]).email(row[1]).phone(row[2]).build());
            existing.put(row[1], teacher);
        }
        return Arrays.stream(data).map(row -> existing.get(row[1])).toList();
    }

    private List<SchoolClassEntity> ensureClasses(Map<String, GradeEntity> grades, List<TeacherEntity> teachers) {
        Map<String, SchoolClassEntity> existing = schoolClassRepository.findAll().stream()
                .collect(Collectors.toMap(SchoolClassEntity::getCode, Function.identity(), (a, b) -> a));
        List<SchoolClassEntity> result = new ArrayList<>();
        int teacherIndex = 0;
        for (int grade = 6; grade <= 12; grade++) {
            int classCount = grade >= 10 ? 2 : 1;
            for (int letter = 0; letter < classCount; letter++) {
                String code = grade + String.valueOf((char) ('A' + letter)) + "-2026";
                String name = "Lớp " + grade + (char) ('A' + letter) + " - Năm học 2026-2027";
                TeacherEntity homeroom = teachers.get(teacherIndex++ % teachers.size());
                SchoolClassEntity schoolClass = existing.get(code);
                if (schoolClass == null) {
                    schoolClass = schoolClassRepository.save(SchoolClassEntity.builder()
                            .code(code).name(name).grade(grades.get("Khối " + grade)).homeroomTeacher(homeroom).build());
                    existing.put(code, schoolClass);
                }
                result.add(schoolClass);
            }
        }
        return result;
    }

    private List<StudentEntity> ensureStudents(RoleEntity role, List<SchoolClassEntity> classes) {
        String[] familyNames = {"Nguyễn", "Trần", "Lê", "Phạm", "Hoàng", "Vũ", "Đặng", "Bùi", "Đỗ"};
        String[] givenNames = {"Gia Hân", "Minh Khang", "Khánh An", "Đức Anh", "Thảo Vy", "Quang Huy"};
        Map<String, StudentEntity> existing = studentRepository.findAll().stream()
                .collect(Collectors.toMap(StudentEntity::getCode, Function.identity(), (a, b) -> a));
        List<StudentEntity> result = new ArrayList<>();
        int sequence = 1;
        for (SchoolClassEntity schoolClass : classes) {
            for (int index = 0; index < 4; index++) {
                String code = "HS2026" + String.format("%04d", sequence);
                StudentEntity student = existing.get(code);
                if (student == null) {
                    String fullName = familyNames[(sequence - 1) % familyNames.length] + " " + givenNames[(sequence - 1) % givenNames.length];
                    String email = "hocsinh" + String.format("%02d", sequence) + "@education.demo";
                    UserEntity user = ensureUser("hs" + String.format("%02d", sequence), email, fullName, role);
                    student = studentRepository.save(StudentEntity.builder()
                            .user(user).schoolClass(schoolClass).code(code).fullName(fullName)
                            .gender(sequence % 2 == 0 ? "Nam" : "Nữ")
                            .dob(LocalDate.of(2013 - (schoolClass.getGrade().getGradeName().endsWith("6") ? 0 :
                                    Integer.parseInt(schoolClass.getGrade().getGradeName().replace("Khối ", "")) - 6), (sequence % 12) + 1, (sequence % 25) + 1))
                            .phone("0912" + String.format("%06d", sequence))
                            .parentPhone("0988" + String.format("%06d", sequence)).build());
                    existing.put(code, student);
                }
                result.add(student);
                sequence++;
            }
        }
        return result;
    }

    private UserEntity ensureUser(String username, String email, String fullName, RoleEntity role) {
        return userRepository.findByEmail(email).orElseGet(() -> userRepository.save(UserEntity.builder()
                .username(username).email(email).fullname(fullName)
                .password(passwordEncoder.encode(DEMO_PASSWORD)).role(role).enabled(true)
                .createdAt(LocalDateTime.now()).build()));
    }

    private void ensureAssignments(List<TeacherEntity> teachers, Map<String, SubjectEntity> subjects,
                                   List<SchoolClassEntity> classes) {
        for (int index = 0; index < SUBJECT_NAMES.size(); index++) {
            TeacherEntity teacher = teachers.get(index);
            SubjectEntity subject = subjects.get(SUBJECT_NAMES.get(index));
            if (!teacherSubjectRepository.existsByTeacher_IdAndSubject_Id(teacher.getId(), subject.getId())) {
                teacherSubjectRepository.save(TeacherSubjectEntity.builder().teacher(teacher).subject(subject).build());
            }
            for (SchoolClassEntity schoolClass : classes) {
                if (!teachingAssignmentRepository.existsByTeacher_IdAndSubject_IdAndSchoolClass_Id(
                        teacher.getId(), subject.getId(), schoolClass.getId())) {
                    teachingAssignmentRepository.save(TeachingAssignmentEntity.builder()
                            .teacher(teacher).subject(subject).schoolClass(schoolClass).build());
                }
            }
        }
    }

    private Map<String, List<QuestionEntity>> ensureQuestions(Map<String, SubjectEntity> subjects, List<TeacherEntity> teachers) {
        Map<String, QuestionEntity> existing = questionRepository.findAll().stream()
                .collect(Collectors.toMap(q -> q.getSubject().getId() + "|" + q.getContent(), Function.identity(), (a, b) -> a));
        Map<String, List<QuestionEntity>> result = new LinkedHashMap<>();
        for (int subjectIndex = 0; subjectIndex < SUBJECT_NAMES.size(); subjectIndex++) {
            String subjectName = SUBJECT_NAMES.get(subjectIndex);
            SubjectEntity subject = subjects.get(subjectName);
            String ownerEmail = teachers.get(subjectIndex).getEmail();
            List<QuestionEntity> subjectQuestions = new ArrayList<>();
            for (QuestionSeed seed : questionSeeds(subjectName)) {
                String key = subject.getId() + "|" + seed.content();
                QuestionEntity question = existing.get(key);
                if (question == null) {
                    question = QuestionEntity.builder().content(seed.content()).subject(subject)
                            .level(seed.level()).mark(2).options(new LinkedHashSet<>()).build();
                    question.setCreatedBy(ownerEmail);
                    for (int i = 0; i < seed.options().size(); i++) {
                        question.getOptions().add(OptionEntity.builder().question(question)
                                .content(seed.options().get(i)).isCorrect(i == seed.correctIndex()).build());
                    }
                    question = questionRepository.save(question);
                    existing.put(key, question);
                } else if (question.getCreatedBy() == null) {
                    jdbcTemplate.update("UPDATE question SET created_by = ? WHERE id = ? AND created_by IS NULL",
                            ownerEmail, question.getId());
                    question.setCreatedBy(ownerEmail);
                }
                subjectQuestions.add(question);
            }
            result.put(subjectName, subjectQuestions);
        }
        return result;
    }

    private List<ExamEntity> ensureExams(Map<String, SubjectEntity> subjects, Map<String, GradeEntity> grades,
                                         Map<String, List<QuestionEntity>> questions, List<SchoolClassEntity> classes,
                                         List<TeacherEntity> teachers) {
        Map<String, ExamEntity> existing = examRepository.findAll().stream()
                .collect(Collectors.toMap(ExamEntity::getTitle, Function.identity(), (a, b) -> a));
        List<ExamEntity> result = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (int i = 0; i < SUBJECT_NAMES.size(); i++) {
            String subjectName = SUBJECT_NAMES.get(i);
            int gradeNumber = 6 + (i % 7);
            String title = "Đề kiểm tra " + subjectName + " " + gradeNumber + " - Chuyên đề học kỳ I";
            ExamEntity exam = existing.get(title);
            if (exam == null) {
                LocalDateTime time = i < 4 ? now.minusDays(14 - i) : i < 8 ? now.minusMinutes(15) : now.plusDays(i - 7);
                exam = examRepository.save(ExamEntity.builder()
                        .title(title)
                        .description("Đề đánh giá kiến thức trọng tâm " + subjectName + " dành cho khối " + gradeNumber
                                + ", gồm câu hỏi nhận biết, thông hiểu và vận dụng.")
                        .time(time).durationMinutes(45).publishedYear(2026).isPublished(i != 11)
                        .totalMarks(10D).grade(grades.get("Khối " + gradeNumber))
                        .subject(subjects.get(subjectName)).schoolClass(classes.stream()
                                .filter(item -> item.getGrade().getGradeName().equals("Khối " + gradeNumber))
                                .findFirst().orElseThrow())
                        .questions(new LinkedHashSet<>(questions.get(subjectName))).build());
                exam.setCreatedBy(teachers.get(i).getEmail());
                exam = examRepository.save(exam);
                existing.put(title, exam);
            } else {
                boolean changed = false;
                if (exam.getSchoolClass() == null) {
                    exam.setSchoolClass(classes.stream().filter(item -> item.getGrade().getGradeName()
                            .equals("Khối " + gradeNumber)).findFirst().orElseThrow());
                    changed = true;
                }
                if (exam.getCreatedBy() == null) {
                    jdbcTemplate.update("UPDATE exam SET created_by = ? WHERE id = ? AND created_by IS NULL",
                            teachers.get(i).getEmail(), exam.getId());
                    exam.setCreatedBy(teachers.get(i).getEmail());
                    changed = true;
                }
                if (changed) exam = examRepository.save(exam);
            }
            result.add(exam);
        }
        return result;
    }

    private void ensureResults(List<StudentEntity> students, List<ExamEntity> exams) {
        List<ExamEntity> completedExams = exams.subList(0, Math.min(4, exams.size()));
        for (int studentIndex = 0; studentIndex < Math.min(16, students.size()); studentIndex++) {
            StudentEntity student = students.get(studentIndex);
            for (int examIndex = 0; examIndex < completedExams.size(); examIndex++) {
                if ((studentIndex + examIndex) % 3 == 2) continue;
                ExamEntity exam = completedExams.get(examIndex);
                if (examResultRepository.existsByUserIdAndExamId(student.getUser().getId(), exam.getId())) continue;
                List<QuestionEntity> examQuestions = new ArrayList<>(exam.getQuestions());
                int correctCount = Math.max(1, examQuestions.size() - ((studentIndex + examIndex) % 3));
                ExamResultEntity result = examResultRepository.save(ExamResultEntity.builder()
                        .user(student.getUser()).exam(exam).score(correctCount * 2D)
                        .startedAt(exam.getTime().plusMinutes(2)).finishedAt(exam.getTime().plusMinutes(34 + studentIndex % 8))
                        .submissionStatus(SubmissionStatus.COMPLETED).build());
                for (int q = 0; q < examQuestions.size(); q++) {
                    QuestionEntity question = examQuestions.get(q);
                    List<OptionEntity> options = new ArrayList<>(question.getOptions());
                    OptionEntity correct = options.stream().filter(option -> Boolean.TRUE.equals(option.getIsCorrect())).findFirst().orElseThrow();
                    OptionEntity selected = q < correctCount ? correct : options.stream().filter(option -> !Boolean.TRUE.equals(option.getIsCorrect())).findFirst().orElse(correct);
                    userAnswerRepository.save(UserAnswerEntity.builder().examResult(result).question(question)
                            .selectedOption(selected).isCorrect(selected.equals(correct)).build());
                }
            }
        }
    }

    private List<QuestionSeed> questionSeeds(String subject) {
        return switch (subject) {
            case "Toán học" -> List.of(
                    q("Nghiệm của phương trình $2x + 6 = 0$ là?", "Dễ", 1, "$x=3$", "$x=-3$", "$x=-2$", "$x=2$"),
                    q("Giá trị của $\\sqrt{144}$ bằng bao nhiêu?", "Dễ", 2, "10", "11", "12", "14"),
                    q("Đạo hàm của hàm số $y=x^3-2x$ là?", "Trung bình", 0, "$3x^2-2$", "$x^2-2$", "$3x-2$", "$3x^2$"),
                    q("Diện tích hình tròn bán kính $r=3$ là?", "Trung bình", 3, "$3\\pi$", "$6\\pi$", "$8\\pi$", "$9\\pi$"),
                    q("Tổng các nghiệm của $x^2-5x+6=0$ bằng?", "Khó", 1, "-5", "5", "6", "-6"));
            case "Ngữ văn" -> List.of(
                    q("Tác giả của truyện ngắn “Lão Hạc” là ai?", "Dễ", 0, "Nam Cao", "Ngô Tất Tố", "Kim Lân", "Tô Hoài"),
                    q("Phương thức biểu đạt chính của một văn bản kể chuyện là gì?", "Dễ", 1, "Miêu tả", "Tự sự", "Nghị luận", "Thuyết minh"),
                    q("Biện pháp tu từ trong câu “Mặt trời xuống biển như hòn lửa” là gì?", "Trung bình", 2, "Nhân hóa", "Ẩn dụ", "So sánh", "Hoán dụ"),
                    q("“Tuyên ngôn Độc lập” được Chủ tịch Hồ Chí Minh đọc vào ngày nào?", "Dễ", 3, "19/8/1945", "30/4/1975", "7/5/1954", "2/9/1945"),
                    q("Yếu tố nào quan trọng nhất khi viết đoạn văn nghị luận xã hội?", "Khó", 0, "Luận điểm rõ và dẫn chứng phù hợp", "Dùng thật nhiều từ Hán Việt", "Chỉ kể lại sự việc", "Viết càng dài càng tốt"));
            case "Tiếng Anh" -> List.of(
                    q("Choose the correct form: She ___ to school every day.", "Dễ", 1, "go", "goes", "going", "gone"),
                    q("The opposite of “generous” is ___.", "Dễ", 2, "kind", "helpful", "selfish", "friendly"),
                    q("Choose the correct sentence in the present perfect tense.", "Trung bình", 0, "I have finished my homework.", "I finish my homework yesterday.", "I am finish my homework.", "I has finished my homework."),
                    q("If it rains tomorrow, we ___ at home.", "Trung bình", 3, "stayed", "stay", "would stay", "will stay"),
                    q("Which word has a different stress pattern?", "Khó", 2, "computer", "important", "family", "attractive"));
            case "Vật lý" -> List.of(
                    q("Đơn vị SI của lực là gì?", "Dễ", 0, "Newton (N)", "Joule (J)", "Watt (W)", "Pascal (Pa)"),
                    q("Công thức tính vận tốc trong chuyển động đều là?", "Dễ", 1, "$v=t/s$", "$v=s/t$", "$v=s.t$", "$v=s+t$"),
                    q("Một vật đi được 120 m trong 20 s. Vận tốc của vật là?", "Trung bình", 2, "4 m/s", "5 m/s", "6 m/s", "8 m/s"),
                    q("Định luật Ohm cho đoạn mạch được viết là?", "Trung bình", 3, "$U=I/R$", "$R=U.I$", "$I=U.R$", "$I=U/R$"),
                    q("Khi tần số dao động tăng gấp đôi, chu kỳ sẽ thay đổi thế nào?", "Khó", 0, "Giảm một nửa", "Tăng gấp đôi", "Không đổi", "Tăng gấp bốn"));
            case "Hóa học" -> List.of(
                    q("Công thức hóa học của nước là?", "Dễ", 1, "$\\ce{HO}$", "$\\ce{H2O}$", "$\\ce{H2O2}$", "$\\ce{OH2^-}$"),
                    q("Khí nào chiếm tỉ lệ lớn nhất trong không khí?", "Dễ", 2, "Oxygen", "Carbon dioxide", "Nitrogen", "Hydrogen"),
                    q("Dung dịch có pH = 3 thuộc môi trường nào?", "Trung bình", 0, "Axit", "Bazơ", "Trung tính", "Muối"),
                    q("Phương trình nào biểu diễn phản ứng trung hòa?", "Trung bình", 3, "$\\ce{C + O2 -> CO2}$", "$\\ce{2H2 + O2 -> 2H2O}$", "$\\ce{CaCO3 -> CaO + CO2}$", "$\\ce{HCl + NaOH -> NaCl + H2O}$"),
                    q("Số mol của 11,2 lít khí ở điều kiện tiêu chuẩn là?", "Khó", 1, "0,25 mol", "0,5 mol", "1 mol", "2 mol"));
            case "Sinh học" -> List.of(
                    q("Đơn vị cấu trúc cơ bản của cơ thể sống là gì?", "Dễ", 0, "Tế bào", "Mô", "Cơ quan", "Hệ cơ quan"),
                    q("Bào quan thực hiện quang hợp ở thực vật là?", "Dễ", 2, "Ty thể", "Ribosome", "Lục lạp", "Không bào"),
                    q("Vật chất di truyền chủ yếu trong tế bào là?", "Trung bình", 1, "Protein", "DNA", "Lipid", "Glucose"),
                    q("Cặp bazơ nào liên kết bổ sung trong DNA?", "Trung bình", 3, "A-G", "T-C", "A-C", "A-T"),
                    q("Quá trình giảm phân tạo ra tế bào con có bộ nhiễm sắc thể như thế nào?", "Khó", 0, "Giảm một nửa", "Tăng gấp đôi", "Giữ nguyên", "Không có nhiễm sắc thể"));
            case "Lịch sử" -> List.of(
                    q("Nhà nước đầu tiên trong lịch sử Việt Nam là?", "Dễ", 1, "Âu Lạc", "Văn Lang", "Đại Cồ Việt", "Đại Việt"),
                    q("Chiến thắng Bạch Đằng năm 938 gắn với ai?", "Dễ", 2, "Trần Hưng Đạo", "Lý Thường Kiệt", "Ngô Quyền", "Quang Trung"),
                    q("Cách mạng tháng Tám thành công vào năm nào?", "Dễ", 0, "1945", "1930", "1954", "1975"),
                    q("Hiệp định Genève về Đông Dương được ký năm nào?", "Trung bình", 3, "1946", "1950", "1973", "1954"),
                    q("Đường lối đổi mới toàn diện đất nước được đề ra tại Đại hội nào?", "Khó", 1, "Đại hội V", "Đại hội VI", "Đại hội VII", "Đại hội VIII"));
            case "Địa lý" -> List.of(
                    q("Việt Nam nằm ở khu vực nào của châu Á?", "Dễ", 0, "Đông Nam Á", "Đông Á", "Nam Á", "Tây Á"),
                    q("Đỉnh núi cao nhất Việt Nam là?", "Dễ", 2, "Ngọc Linh", "Tây Côn Lĩnh", "Fansipan", "Bạch Mã"),
                    q("Đồng bằng lớn nhất nước ta là?", "Dễ", 1, "Đồng bằng sông Hồng", "Đồng bằng sông Cửu Long", "Đồng bằng Thanh Hóa", "Đồng bằng duyên hải miền Trung"),
                    q("Loại gió gây mùa đông lạnh ở miền Bắc là?", "Trung bình", 3, "Gió phơn Tây Nam", "Tín phong", "Gió mùa Tây Nam", "Gió mùa Đông Bắc"),
                    q("Ngành kinh tế biển nào có lợi thế nhờ bờ biển dài và nhiều bãi tắm?", "Trung bình", 0, "Du lịch biển", "Luyện kim", "Trồng lúa", "Khai thác than"));
            case "Tin học" -> List.of(
                    q("Thiết bị nào dùng để nhập dữ liệu văn bản vào máy tính?", "Dễ", 1, "Màn hình", "Bàn phím", "Máy in", "Loa"),
                    q("Hệ nhị phân sử dụng hai chữ số nào?", "Dễ", 2, "1 và 2", "0 và 2", "0 và 1", "1 và 10"),
                    q("Trong lập trình, cấu trúc nào dùng để lặp lại một nhóm lệnh?", "Trung bình", 0, "Vòng lặp", "Biến", "Hằng", "Hàm nhập"),
                    q("Giao thức phổ biến để truy cập trang web bảo mật là?", "Trung bình", 3, "FTP", "SMTP", "HTTP", "HTTPS"),
                    q("Độ phức tạp trung bình của tìm kiếm nhị phân là?", "Khó", 1, "$O(n)$", "$O(\\log n)$", "$O(n^2)$", "$O(1)$"));
            case "Công nghệ" -> List.of(
                    q("Bản vẽ kỹ thuật dùng để làm gì?", "Dễ", 0, "Truyền đạt thông tin kỹ thuật", "Trang trí sản phẩm", "Ghi chép văn học", "Tính điểm học tập"),
                    q("Vật liệu nào thuộc nhóm kim loại đen?", "Dễ", 2, "Đồng", "Nhôm", "Thép", "Nhựa"),
                    q("Mạch điện gia đình ở Việt Nam thường có điện áp bao nhiêu?", "Dễ", 1, "110 V", "220 V", "380 V", "12 V"),
                    q("Thiết bị nào có chức năng bảo vệ mạch khi quá tải?", "Trung bình", 3, "Công tắc", "Ổ cắm", "Phích cắm", "Aptomat"),
                    q("Bước đầu tiên của quy trình thiết kế kỹ thuật là?", "Trung bình", 0, "Xác định vấn đề", "Chế tạo hàng loạt", "Quảng cáo", "Đóng gói"));
            case "Giáo dục kinh tế và pháp luật" -> List.of(
                    q("Pháp luật do cơ quan nào ban hành và bảo đảm thực hiện?", "Dễ", 1, "Gia đình", "Nhà nước", "Nhà trường", "Doanh nghiệp"),
                    q("Hành vi mua hàng phù hợp với khả năng tài chính thể hiện điều gì?", "Dễ", 2, "Tiêu dùng cảm tính", "Đầu cơ", "Tiêu dùng hợp lý", "Lãng phí"),
                    q("Công dân đủ bao nhiêu tuổi có quyền bầu cử theo quy định chung?", "Trung bình", 0, "18 tuổi", "16 tuổi", "20 tuổi", "21 tuổi"),
                    q("Loại hình nào là chủ thể cơ bản của nền kinh tế?", "Trung bình", 3, "Câu lạc bộ", "Tổ dân phố", "Nhóm bạn", "Doanh nghiệp"),
                    q("Khi quyền lợi hợp pháp bị xâm phạm, công dân nên làm gì?", "Khó", 1, "Tự ý trả đũa", "Yêu cầu cơ quan có thẩm quyền giải quyết", "Đăng thông tin chưa kiểm chứng", "Bỏ qua mọi trường hợp"));
            default -> List.of(
                    q("Khởi động trước khi tập luyện có tác dụng chính nào?", "Dễ", 0, "Làm nóng cơ thể và phòng chấn thương", "Gây mệt sớm", "Giảm nhịp tim", "Thay thế buổi tập"),
                    q("Hoạt động nào phát triển sức bền tim mạch?", "Dễ", 2, "Đứng yên", "Ngồi học", "Chạy bền", "Ngủ"),
                    q("Khi bị bong gân nhẹ, xử trí ban đầu phù hợp là?", "Trung bình", 1, "Tiếp tục vận động mạnh", "Nghỉ, chườm lạnh và kê cao", "Xoa bóp mạnh ngay", "Chườm nóng ngay"),
                    q("Chỉ số BMI được tính theo công thức nào?", "Trung bình", 3, "Cân nặng × chiều cao", "Chiều cao / cân nặng", "Cân nặng / chiều cao", "Cân nặng / chiều cao²"),
                    q("Nguyên tắc quan trọng khi tăng khối lượng tập luyện là?", "Khó", 0, "Tăng dần và phù hợp thể trạng", "Tăng tối đa ngay buổi đầu", "Bỏ qua hồi phục", "Chỉ tập một nhóm cơ"));
        };
    }

    private QuestionSeed q(String content, String level, int correctIndex, String... options) {
        return new QuestionSeed(content, level, List.of(options), correctIndex);
    }

    private record QuestionSeed(String content, String level, List<String> options, int correctIndex) {}
}
