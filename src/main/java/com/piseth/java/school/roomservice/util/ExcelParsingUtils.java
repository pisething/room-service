package com.piseth.java.school.roomservice.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.DateUtil;
import org.springframework.util.StringUtils;

import lombok.extern.slf4j.Slf4j;

import static com.piseth.java.school.roomservice.util.RoomImportConstants.*;

@Slf4j
public final class ExcelParsingUtils {

    private ExcelParsingUtils() {}

    public static String normalizeHeader(String s) {
        return s.trim().toLowerCase(Locale.ROOT)
            .replaceAll("[_\\s]+", "-")
            .replaceAll("[^a-z0-9\\-]", "");
    }

    public static String asString(Row row, Integer idx) {
        if (idx == null) return null;
        Cell cell = row.getCell(idx);
        if (cell == null) return null;
        try {
            return switch (cell.getCellType()) {
                case STRING -> {
                    String v = cell.getStringCellValue();
                    yield StringUtils.hasText(v) ? v.trim() : null;
                }
                case NUMERIC -> {
                    double d = cell.getNumericCellValue();
                    yield (Math.floor(d) == d) ? String.valueOf((long) d) : String.valueOf(d);
                }
                case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
                case FORMULA -> cell.getStringCellValue();
                default -> null;
            };
        } catch (Exception ignored) {}
        return null;
    }

    public static Double asDouble(Row row, Integer idx) {
        if (idx == null) return null;
        Cell cell = row.getCell(idx);
        if (cell == null) return null;
        try {
            if (cell.getCellType() == CellType.NUMERIC) {
                return cell.getNumericCellValue();
            } else if (cell.getCellType() == CellType.STRING) {
                String s = cell.getStringCellValue();
                if (StringUtils.hasText(s)) return Double.valueOf(s.trim());
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static Integer asInteger(Row row, Integer idx) {
        Double d = asDouble(row, idx);
        return d != null ? d.intValue() : null;
    }

    public static Boolean asBoolean(Row row, Integer idx) {
        if (idx == null) return null;
        Cell cell = row.getCell(idx);
        if (cell == null) return null;
        try {
            if (cell.getCellType() == CellType.BOOLEAN) {
                return cell.getBooleanCellValue();
            } else {
                String s = asString(row, idx);
                if (!StringUtils.hasText(s)) return null;
                return switch (s.trim().toLowerCase(Locale.ROOT)) {
                    case "true", "yes", "y", "1" -> true;
                    case "false", "no", "n", "0" -> false;
                    default -> null;
                };
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static <E extends Enum<E>> E asEnum(Row row, Integer idx, Class<E> type) {
        String s = asString(row, idx);
        if (!StringUtils.hasText(s)) return null;
        String key = s.trim()
            .replace('-', ' ')
            .replace('_', ' ')
            .toUpperCase(Locale.ROOT)
            .replace(' ', '_');
        try {
            return Enum.valueOf(type, key);
        } catch (IllegalArgumentException ex) {
            log.warn("Unknown enum value '{}' for {}", s, type.getSimpleName());
            return null;
        }
    }

    public static List<String> asCommaList(Row row, Integer idx) {
        String s = asString(row, idx);
        if (!StringUtils.hasText(s)) return Collections.emptyList();
        return Stream.of(s.split(","))
            .map(String::trim)
            .filter(StringUtils::hasText)
            .toList();
    }

    public static LocalDateTime asLocalDateTime(Row row, Integer idx) {
        if (idx == null) return null;
        Cell cell = row.getCell(idx);
        if (cell == null) return null;
        try {
            if (DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue();
            }
            String s = asString(row, idx);
            if (!StringUtils.hasText(s)) return null;

            for (var fmt : DATETIME_FORMATS) {
                try { return LocalDateTime.parse(s.trim(), fmt); } catch (Exception ignored) {}
            }
            for (var fmt : DATE_FORMATS) {
                try { return LocalDate.parse(s.trim(), fmt).atStartOfDay(); } catch (Exception ignored) {}
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static void put(Map<String, Object> map, String key, Object val) {
        if (val != null && !(val instanceof String && !StringUtils.hasText((String) val))) {
            map.put(key, val);
        }
    }
}
