package com.mhgjoker.education.system.dto.response.exam_result;

import com.mhgjoker.education.system.entity.SubmissionStatus;

public record SubmissionReceipt(Long submissionId, SubmissionStatus status, Double score, String message) {
}
