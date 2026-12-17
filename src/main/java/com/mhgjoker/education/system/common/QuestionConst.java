package com.mhgjoker.education.system.common;

public final class QuestionConst {
    // Loại câu hỏi trong API contract, suy ra từ số đáp án đúng.
    public static final String TYPE_SINGLE = "SINGLE_CHOICE";
    public static final String TYPE_MULTIPLE = "MULTIPLE_CHOICE";

    public static final String MULTIPLE_CHOICE = "multiple_choice";	//NOTE Câu hỏi trắc nghiệm nhiều lựa chọn (nhiều đáp án, chọn 1 đúng)
    public static final String MULTIPLE_SELECT = "multiple_select";	//NOTE Câu hỏi có thể chọn nhiều đáp án đúng
    public static final String TRUE_FALSE = "true_false"; // NOTE Câu hỏi đúng/sai
}
