package com.dsems.service;

import com.dsems.dto.DocumentFilter;

public interface ExportService {
    byte[] exportToExcel(DocumentFilter filter);
}
