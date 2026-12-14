package com.itca.timetable.dto;

import java.util.List;

public record DashboardSummaryDto(long totalFaculty, long totalClasses, long totalSubjects,
                                  long totalClassrooms,
                                  GenerationSummaryDto activeGeneration,
                                  List<GenerationSummaryDto> recentGenerations) {
}