package com.itca.timetable.service;

import com.itca.timetable.entity.TimeSlot;
import com.itca.timetable.entity.TimetableEntry;
import com.itca.timetable.entity.TimetableGeneration;
import com.itca.timetable.enums.GenerationStatus;
import com.itca.timetable.enums.SlotType;
import com.itca.timetable.exception.BusinessRuleException;
import com.itca.timetable.exception.ResourceNotFoundException;
import com.itca.timetable.repository.TimeSlotRepository;
import com.itca.timetable.repository.TimetableEntryRepository;
import com.itca.timetable.repository.TimetableGenerationRepository;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ExcelExportService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a");
    private final TimetableGenerationRepository generationRepository;
    private final TimetableEntryRepository entryRepository;
    private final TimeSlotRepository timeSlotRepository;

    public ExcelExportService(TimetableGenerationRepository generationRepository,
                              TimetableEntryRepository entryRepository,
                              TimeSlotRepository timeSlotRepository) {
        this.generationRepository = generationRepository;
        this.entryRepository = entryRepository;
        this.timeSlotRepository = timeSlotRepository;
    }

    public byte[] export(Long generationId) {
        TimetableGeneration generation = generationRepository.findById(generationId)
                .orElseThrow(() -> new ResourceNotFoundException("Timetable generation", generationId));
        if (generation.getStatus() != GenerationStatus.SUCCESS) {
            throw new BusinessRuleException("Cannot export timetable because generation "
                    + generationId + " is not successful.");
        }

        List<TimetableEntry> entries = entryRepository.findDetailedByGenerationId(generationId);
        if (entries.isEmpty()) {
            throw new BusinessRuleException("No timetable entries found for generation " + generationId);
        }

        String configurationKey = entries.get(0).getTimeSlot().getConfigurationKey();
        List<TimeSlot> allSlots = timeSlotRepository.findByConfigurationKey(configurationKey).stream()
                .sorted(Comparator.comparing(TimeSlot::getDayOfWeek)
                        .thenComparingInt(TimeSlot::getPeriodNumber)).toList();
        if (allSlots.isEmpty()) {
            throw new BusinessRuleException("No time-slot configuration found: " + configurationKey);
        }

        // One representative column per period number. Do not create columns for
        // every weekday's slots; weekdays are represented by rows in the Excel grid.
        Map<Integer, TimeSlot> displaySlotByPeriod = new LinkedHashMap<>();
        for (TimeSlot slot : allSlots) {
            displaySlotByPeriod.putIfAbsent(slot.getPeriodNumber(), slot);
        }
        List<TimeSlot> displaySlots = new ArrayList<>(displaySlotByPeriod.values());
        displaySlots.sort(Comparator.comparingInt(TimeSlot::getPeriodNumber));

        Map<String, List<TimetableEntry>> classGroups = new LinkedHashMap<>();
        entries.stream().sorted(Comparator
                        .comparing((TimetableEntry e) -> e.getAcademicClass().getId())
                        .thenComparing(e -> e.getTimeSlot().getDayOfWeek())
                        .thenComparingInt(e -> e.getTimeSlot().getPeriodNumber())
                        .thenComparingInt(TimetableEntry::getBatchNo))
                .forEach(e -> {
                    String code = com.itca.timetable.dto.TimetableDtoMapper.classCode(e.getAcademicClass());
                    classGroups.computeIfAbsent(code, k -> new ArrayList<>()).add(e);
                });

        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            CellStyle title = style(workbook, IndexedColors.DARK_BLUE, IndexedColors.WHITE, 16, true);
            CellStyle subTitle = style(workbook, IndexedColors.WHITE, IndexedColors.DARK_BLUE, 11, true);
            CellStyle header = style(workbook, IndexedColors.GREY_25_PERCENT, IndexedColors.BLACK, 10, true);
            CellStyle dayStyle = style(workbook, IndexedColors.PALE_BLUE, IndexedColors.BLACK, 10, true);
            CellStyle normal = style(workbook, IndexedColors.WHITE, IndexedColors.BLACK, 9, false);
            CellStyle breakStyle = style(workbook, IndexedColors.LIGHT_YELLOW, IndexedColors.DARK_RED, 9, true);

            for (Map.Entry<String, List<TimetableEntry>> group : classGroups.entrySet()) {
                List<TimetableEntry> classEntries = group.getValue();
                var academicClass = classEntries.get(0).getAcademicClass();
                String sheetName = safeSheetName(group.getKey());
                Sheet sheet = workbook.createSheet(sheetName);
                int lastCol = displaySlots.size(); // one column per period; weekdays are rows

                Row r0 = sheet.createRow(0);
                r0.setHeightInPoints(28);
                put(r0, 0, "M.M.M. UNIVERSITY OF TECHNOLOGY, GORAKHPUR", title);
                sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, lastCol));

                Row r1 = sheet.createRow(1);
                put(r1, 0, "ACADEMIC SESSION: " + generation.getAcademicSession(), subTitle);
                sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, lastCol));

                Row r2 = sheet.createRow(2);
                String branch = academicClass.getProgram().getName();
                String section = academicClass.getSection() == null || academicClass.getSection().isBlank()
                        ? "" : " | Section: " + academicClass.getSection();
                put(r2, 0, "Branch: " + branch + section + " | Semester: " + academicClass.getSemester()
                        + " | Class: " + group.getKey(), subTitle);
                sheet.addMergedRegion(new CellRangeAddress(2, 2, 0, lastCol));

                Row headerRow = sheet.createRow(4);
                headerRow.setHeightInPoints(34);
                put(headerRow, 0, "DAY / PERIOD", header);
                for (int i = 0; i < displaySlots.size(); i++) {
                    TimeSlot slot = displaySlots.get(i);
                    String label;
                    if (slot.getSlotType() == SlotType.LUNCH || slot.getSlotType() == SlotType.BREAK) {
                        label = slot.getSlotType().toString();
                    } else {
                        label = "PERIOD " + slot.getPeriodNumber();
                    }
                    label += "\n" + slot.getStartTime().format(TIME) + " - " + slot.getEndTime().format(TIME);
                    put(headerRow, i + 1, label, header);
                }

                Map<DayOfWeek, Map<Integer, List<TimetableEntry>>> byDayAndPeriod = new EnumMap<>(DayOfWeek.class);
                for (TimetableEntry entry : classEntries) {
                    TimeSlot entrySlot = entry.getTimeSlot();
                    byDayAndPeriod.computeIfAbsent(entrySlot.getDayOfWeek(), d -> new LinkedHashMap<>())
                            .computeIfAbsent(entrySlot.getPeriodNumber(), id -> new ArrayList<>()).add(entry);
                }

                Map<DayOfWeek, Map<Integer, TimeSlot>> configuredSlotByDayAndPeriod = new EnumMap<>(DayOfWeek.class);
                for (TimeSlot slot : allSlots) {
                    configuredSlotByDayAndPeriod.computeIfAbsent(slot.getDayOfWeek(), d -> new LinkedHashMap<>())
                            .put(slot.getPeriodNumber(), slot);
                }

                List<DayOfWeek> days = List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);
                int rowIndex = 5;
                for (DayOfWeek day : days) {
                    boolean configured = configuredSlotByDayAndPeriod.containsKey(day);
                    if (!configured) continue;
                    Row row = sheet.createRow(rowIndex++);
                    row.setHeightInPoints(88);
                    put(row, 0, titleCase(day.toString()), dayStyle);
                    for (int i = 0; i < displaySlots.size(); i++) {
                        TimeSlot columnSlot = displaySlots.get(i);
                        TimeSlot daySlot = configuredSlotByDayAndPeriod
                                .getOrDefault(day, Map.of()).get(columnSlot.getPeriodNumber());
                        SlotType slotType = daySlot == null ? columnSlot.getSlotType() : daySlot.getSlotType();
                        CellStyle cellStyle = (slotType == SlotType.LUNCH || slotType == SlotType.BREAK)
                                ? breakStyle : normal;
                        List<TimetableEntry> atSlot = byDayAndPeriod.getOrDefault(day, Map.of())
                                .getOrDefault(columnSlot.getPeriodNumber(), List.of());
                        String value;
                        if (slotType == SlotType.LUNCH) value = "LUNCH";
                        else if (slotType == SlotType.BREAK) value = "BREAK";
                        else value = formatEntries(atSlot);
                        Cell cell = row.createCell(i + 1);
                        cell.setCellValue(value);
                        cell.setCellStyle(cellStyle);
                    }

                    // Keep each period as an independent cell. Practical assignments
                    // occupy two consecutive periods, so the same assignment is
                    // intentionally visible in both period cells instead of merging
                    // the cells and leaving the second period visually blank.

                }

                Row footer = sheet.createRow(rowIndex + 1);
                put(footer, 0, "Generated by Smart ITCA Timetable Generator | Generation ID: " + generationId, subTitle);
                sheet.addMergedRegion(new CellRangeAddress(rowIndex + 1, rowIndex + 1, 0, lastCol));
                sheet.setColumnWidth(0, 18 * 256);
                for (int i = 0; i < displaySlots.size(); i++) sheet.setColumnWidth(i + 1, 27 * 256);
                sheet.createFreezePane(1, 5);
                sheet.getPrintSetup().setLandscape(true);
                sheet.setFitToPage(true);
                sheet.getPrintSetup().setFitWidth((short) 1);
                sheet.getPrintSetup().setFitHeight((short) 1);
                sheet.setRepeatingRows(new CellRangeAddress(0, 4, -1, -1));
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to generate Excel timetable file.", ex);
        }
    }

    private String formatEntries(List<TimetableEntry> entries) {
        if (entries == null || entries.isEmpty()) return "";
        return entries.stream().sorted(Comparator.comparingInt(TimetableEntry::getBatchNo))
                .map(e -> {
                    String batch = e.getBatchNo() == 0 ? "Whole Class" : "Batch " + e.getBatchNo();
                    String faculty = e.getFaculty().getDisplayCode();
                    return e.getSubject().getCode() + " - " + e.getSubject().getName()
                            + "\n" + e.getSessionType() + " | " + batch
                            + "\nFaculty: " + faculty + " | Room: " + e.getClassroom().getRoomCode();
                }).reduce((a, b) -> a + "\n\n" + b).orElse("");
    }

    private CellStyle style(XSSFWorkbook workbook, IndexedColors fill, IndexedColors fontColor,
                            int fontSize, boolean bold) {
        CellStyle style = workbook.createCellStyle();
        org.apache.poi.ss.usermodel.Font font = workbook.createFont();
        font.setBold(bold);
        font.setFontHeightInPoints((short) fontSize);
        font.setColor(fontColor.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(fill.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setWrapText(true);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private void put(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private String titleCase(String value) {
        return value.substring(0, 1) + value.substring(1).toLowerCase();
    }

    private String safeSheetName(String name) {
        String safe = name.replaceAll("[\\\\/*?:\\[\\]]", "-");
        if (safe.length() > 31) safe = safe.substring(0, 31);
        return safe.isBlank() ? "Class" : safe;
    }
}
