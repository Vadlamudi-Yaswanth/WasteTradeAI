package com.example.SARVAM_AI_HACK.dto.ai;

import com.example.SARVAM_AI_HACK.entity.MaterialCategory;
import com.example.SARVAM_AI_HACK.entity.MaterialUnit;
import com.example.SARVAM_AI_HACK.entity.QualityGrade;

import java.util.List;

public record DraftResponse(
        String targetType,
        MaterialCategory category,
        String material,
        MaterialUnit unit,
        String quantity,
        String pricePerUnit,
        String minPrice,
        String maxPrice,
        QualityGrade quality,
        String location,
        String description,
        List<String> suggestedFields,
        List<String> warnings
) {
}
