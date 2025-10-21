package com.llm.nlp.dto.integrity;

import lombok.Data;

@Data
public class UpdateDatasetQaRequest {
    private String question;
    private String answer;
}