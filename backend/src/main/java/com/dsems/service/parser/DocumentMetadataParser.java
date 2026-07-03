package com.dsems.service.parser;

import com.dsems.dto.DocumentSuggestionResponse.DocumentSuggestionResponseBuilder;

public interface DocumentMetadataParser {
    void parse(String text, DocumentSuggestionResponseBuilder builder, String fileName);
}
