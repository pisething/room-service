package com.piseth.java.school.roomservice.service.impl;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.piseth.java.school.roomservice.domain.Room;
import com.piseth.java.school.roomservice.domain.SkippedRoomDocument;
import com.piseth.java.school.roomservice.domain.enumeration.GenderPreference;
import com.piseth.java.school.roomservice.domain.enumeration.PropertyType;
import com.piseth.java.school.roomservice.domain.enumeration.RoomType;
import com.piseth.java.school.roomservice.dto.RoomImportSummary;
import com.piseth.java.school.roomservice.repository.RoomRepository;
import com.piseth.java.school.roomservice.repository.SkippedRoomDocumentRepository;
import com.piseth.java.school.roomservice.service.RoomImportService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Service
@Slf4j
@RequiredArgsConstructor
public class RoomImportServiceImpl implements RoomImportService{
	
	private final SkippedRoomDocumentRepository skippedRoomDocumentRepository;
	private final RoomRepository roomRepository;

	// Headers (normalized to lower-dashed)
    private static final String H_NAME = "name";
    private static final String H_PRICE = "price";
    private static final String H_FLOOR = "floor";
    private static final String H_ROOM_SIZE = "room-size";

    private static final String H_LAT = "lat";
    private static final String H_LNG = "lng";
    private static final String H_ADDRESS = "address";
    private static final String H_CITY = "city";
    private static final String H_DISTRICT = "district";
    private static final String H_COMMUNE = "commune";
    private static final String H_VILLAGE = "village";

    private static final String H_HAS_FAN = "has-fan";
    private static final String H_HAS_AC = "has-air-conditioner";
    private static final String H_HAS_PARKING = "has-parking";
    private static final String H_HAS_PRIVATE_BATHROOM = "has-private-bathroom";
    private static final String H_HAS_BALCONY = "has-balcony";
    private static final String H_HAS_KITCHEN = "has-kitchen";
    private static final String H_HAS_FRIDGE = "has-fridge";
    private static final String H_HAS_WASHING_MACHINE = "has-washing-machine";
    private static final String H_HAS_TV = "has-tv";
    private static final String H_HAS_WIFI = "has-wifi";
    private static final String H_HAS_ELEVATOR = "has-elevator";

    private static final String H_MAX_OCCUPANTS = "max-occupants";
    private static final String H_IS_PET_FRIENDLY = "is-pet-friendly";
    private static final String H_IS_SMOKING_ALLOWED = "is-smoking-allowed";
    private static final String H_IS_SHARED_ROOM = "is-shared-room";
    private static final String H_GENDER_PREF = "gender-preference";

    private static final String H_ROOM_TYPE = "room-type";
    private static final String H_PROPERTY_TYPE = "property-type";

    private static final String H_DISTANCE_TO_CENTER = "distance-to-center";
    private static final String H_NEARBY_LANDMARKS = "nearby-landmarks";

    private static final String H_IS_UTILITY_INCLUDED = "is-utility-included";
    private static final String H_DEPOSIT_REQUIRED = "deposit-required";
    private static final String H_MIN_STAY_MONTHS = "min-stay-months";

    private static final String H_HAS_PHOTOS = "has-photos";
    private static final String H_PHOTO_COUNT = "photo-count";
    private static final String H_HAS_VIDEO_TOUR = "has-video-tour";
    private static final String H_VERIFIED_LISTING = "verified-listing";

    private static final String H_AVAILABLE_FROM = "available-from";
    private static final String H_AVAILABLE_TO = "available-to";

    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("MM/dd/yyyy")
    );
    private static final List<DateTimeFormatter> DATETIME_FORMATS = List.of(
        DateTimeFormatter.ISO_LOCAL_DATE_TIME
    );

    @Override
    public Mono<RoomImportSummary> importRooms(FilePart filePart) {
        String filename = filePart.filename();
        if (!StringUtils.hasText(filename) || !filename.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            return Mono.error(new IllegalArgumentException("Only .xlsx files are supported"));
        }

        return DataBufferUtils.join(filePart.content())
            .map(this::toByteArray)
            .flatMap(bytes -> parseAndSaveRooms(new ByteArrayInputStream(bytes)));
    }

    private byte[] toByteArray(DataBuffer buffer) {
        byte[] bytes = new byte[buffer.readableByteCount()];
        buffer.read(bytes);
        DataBufferUtils.release(buffer);
        return bytes;
    }

    private Mono<RoomImportSummary> parseAndSaveRooms(ByteArrayInputStream inputStream) {
        String batchId = UUID.randomUUID().toString();

        try (Workbook workbook = new XSSFWorkbook(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null || sheet.getLastRowNum() < 1) {
                return Mono.error(new IllegalArgumentException("Excel is empty or missing header row"));
            }

            Row headerRow = sheet.getRow(0);
            Map<String, Integer> headerIndex = readHeaderIndex(headerRow);

            List<Room> validRooms = new ArrayList<>();
            List<Integer> skippedRows = new ArrayList<>();
            Map<Integer, List<String>> reasonsPerRow = new HashMap<>();
            List<SkippedRoomDocument> skippedDocs = new ArrayList<>();

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                int displayRow = i + 1;

                if (row == null) {
                    recordSkipMultiple(List.of("Empty row"), Collections.emptyMap(), displayRow, batchId, skippedRows, reasonsPerRow, skippedDocs);
                    continue;
                }

                // --- Read fields ---
                String name = asString(row, headerIndex.get(H_NAME));
                Double price = asDouble(row, headerIndex.get(H_PRICE));
                Integer floor = asInteger(row, headerIndex.get(H_FLOOR));
                Double roomSize = asDouble(row, headerIndex.get(H_ROOM_SIZE));

                Double lat = asDouble(row, headerIndex.get(H_LAT));
                Double lng = asDouble(row, headerIndex.get(H_LNG));
                String address = asString(row, headerIndex.get(H_ADDRESS));
                String city = asString(row, headerIndex.get(H_CITY));
                String district = asString(row, headerIndex.get(H_DISTRICT));
                String commune = asString(row, headerIndex.get(H_COMMUNE));
                String village = asString(row, headerIndex.get(H_VILLAGE));

                Boolean hasFan = asBoolean(row, headerIndex.get(H_HAS_FAN));
                Boolean hasAirConditioner = asBoolean(row, headerIndex.get(H_HAS_AC));
                Boolean hasParking = asBoolean(row, headerIndex.get(H_HAS_PARKING));
                Boolean hasPrivateBathroom = asBoolean(row, headerIndex.get(H_HAS_PRIVATE_BATHROOM));
                Boolean hasBalcony = asBoolean(row, headerIndex.get(H_HAS_BALCONY));
                Boolean hasKitchen = asBoolean(row, headerIndex.get(H_HAS_KITCHEN));
                Boolean hasFridge = asBoolean(row, headerIndex.get(H_HAS_FRIDGE));
                Boolean hasWashingMachine = asBoolean(row, headerIndex.get(H_HAS_WASHING_MACHINE));
                Boolean hasTV = asBoolean(row, headerIndex.get(H_HAS_TV));
                Boolean hasWiFi = asBoolean(row, headerIndex.get(H_HAS_WIFI));
                Boolean hasElevator = asBoolean(row, headerIndex.get(H_HAS_ELEVATOR));

                Integer maxOccupants = asInteger(row, headerIndex.get(H_MAX_OCCUPANTS));
                Boolean isPetFriendly = asBoolean(row, headerIndex.get(H_IS_PET_FRIENDLY));
                Boolean isSmokingAllowed = asBoolean(row, headerIndex.get(H_IS_SMOKING_ALLOWED));
                Boolean isSharedRoom = asBoolean(row, headerIndex.get(H_IS_SHARED_ROOM));
                GenderPreference genderPreference = asEnum(row, headerIndex.get(H_GENDER_PREF), GenderPreference.class);

                RoomType roomType = asEnum(row, headerIndex.get(H_ROOM_TYPE), RoomType.class);
                PropertyType propertyType = asEnum(row, headerIndex.get(H_PROPERTY_TYPE), PropertyType.class);

                Double distanceToCenter = asDouble(row, headerIndex.get(H_DISTANCE_TO_CENTER));
                List<String> nearbyLandmarks = asCommaList(row, headerIndex.get(H_NEARBY_LANDMARKS));

                Boolean isUtilityIncluded = asBoolean(row, headerIndex.get(H_IS_UTILITY_INCLUDED));
                Boolean depositRequired = asBoolean(row, headerIndex.get(H_DEPOSIT_REQUIRED));
                Integer minStayMonths = asInteger(row, headerIndex.get(H_MIN_STAY_MONTHS));

                Boolean hasPhotos = asBoolean(row, headerIndex.get(H_HAS_PHOTOS));
                Integer photoCount = asInteger(row, headerIndex.get(H_PHOTO_COUNT));
                Boolean hasVideoTour = asBoolean(row, headerIndex.get(H_HAS_VIDEO_TOUR));

                Boolean verifiedListing = asBoolean(row, headerIndex.get(H_VERIFIED_LISTING));

                LocalDateTime availableFrom = asLocalDateTime(row, headerIndex.get(H_AVAILABLE_FROM));
                LocalDateTime availableTo = asLocalDateTime(row, headerIndex.get(H_AVAILABLE_TO));

                // --- Validate (collect ALL issues) ---
                List<String> errors = new ArrayList<>();

                if (!StringUtils.hasText(name)) {
                    errors.add("Missing room name");
                }
                if (price == null) {
                    errors.add("Missing or invalid price");
                } else if (price < 0) {
                    errors.add("Price cannot be negative");
                }
                if (floor == null) {
                    errors.add("Missing or invalid floor");
                } else if (floor < 0) {
                    errors.add("Floor cannot be negative");
                }
                if (roomSize != null && roomSize <= 0) {
                    errors.add("Room size must be > 0");
                }

                // Enum hints (header present & non-empty cell → parse failed)
                if (headerIndex.containsKey(H_ROOM_TYPE) && asString(row, headerIndex.get(H_ROOM_TYPE)) != null && roomType == null) {
                    errors.add("Invalid room-type (does not match enum)");
                }
                if (headerIndex.containsKey(H_PROPERTY_TYPE) && asString(row, headerIndex.get(H_PROPERTY_TYPE)) != null && propertyType == null) {
                    errors.add("Invalid property-type (does not match enum)");
                }
                if (headerIndex.containsKey(H_GENDER_PREF) && asString(row, headerIndex.get(H_GENDER_PREF)) != null && genderPreference == null) {
                    errors.add("Invalid gender-preference (does not match enum)");
                }

                // Dates
                if (availableFrom != null && availableTo != null && availableFrom.isAfter(availableTo)) {
                    errors.add("available-from must be <= available-to");
                }

                // Geo bounds
                if (lat != null && (lat < -90 || lat > 90)) {
                    errors.add("lat must be between -90 and 90");
                }
                if (lng != null && (lng < -180 || lng > 180)) {
                    errors.add("lng must be between -180 and 180");
                }

                // Prepare rowData for skipped doc/debug
                Map<String, Object> rowData = new LinkedHashMap<>();
                put(rowData, H_NAME, name);
                put(rowData, H_PRICE, price);
                put(rowData, H_FLOOR, floor);
                put(rowData, H_ROOM_SIZE, roomSize);

                put(rowData, H_LAT, lat);
                put(rowData, H_LNG, lng);
                put(rowData, H_ADDRESS, address);
                put(rowData, H_CITY, city);
                put(rowData, H_DISTRICT, district);
                put(rowData, H_COMMUNE, commune);
                put(rowData, H_VILLAGE, village);

                put(rowData, H_HAS_FAN, hasFan);
                put(rowData, H_HAS_AC, hasAirConditioner);
                put(rowData, H_HAS_PARKING, hasParking);
                put(rowData, H_HAS_PRIVATE_BATHROOM, hasPrivateBathroom);
                put(rowData, H_HAS_BALCONY, hasBalcony);
                put(rowData, H_HAS_KITCHEN, hasKitchen);
                put(rowData, H_HAS_FRIDGE, hasFridge);
                put(rowData, H_HAS_WASHING_MACHINE, hasWashingMachine);
                put(rowData, H_HAS_TV, hasTV);
                put(rowData, H_HAS_WIFI, hasWiFi);
                put(rowData, H_HAS_ELEVATOR, hasElevator);

                put(rowData, H_MAX_OCCUPANTS, maxOccupants);
                put(rowData, H_IS_PET_FRIENDLY, isPetFriendly);
                put(rowData, H_IS_SMOKING_ALLOWED, isSmokingAllowed);
                put(rowData, H_IS_SHARED_ROOM, isSharedRoom);
                put(rowData, H_GENDER_PREF, genderPreference);

                put(rowData, H_ROOM_TYPE, roomType);
                put(rowData, H_PROPERTY_TYPE, propertyType);

                put(rowData, H_DISTANCE_TO_CENTER, distanceToCenter);
                put(rowData, H_NEARBY_LANDMARKS, nearbyLandmarks);

                put(rowData, H_IS_UTILITY_INCLUDED, isUtilityIncluded);
                put(rowData, H_DEPOSIT_REQUIRED, depositRequired);
                put(rowData, H_MIN_STAY_MONTHS, minStayMonths);

                put(rowData, H_HAS_PHOTOS, hasPhotos);
                put(rowData, H_PHOTO_COUNT, photoCount);
                put(rowData, H_HAS_VIDEO_TOUR, hasVideoTour);

                put(rowData, H_VERIFIED_LISTING, verifiedListing);

                put(rowData, H_AVAILABLE_FROM, availableFrom);
                put(rowData, H_AVAILABLE_TO, availableTo);

                if (!errors.isEmpty()) {
                    recordSkipMultiple(errors, rowData, displayRow, batchId, skippedRows, reasonsPerRow, skippedDocs);
                    continue;
                }

                // --- Build Room ---
                Room room = new Room();
                room.setName(name);
                room.setPrice(price);
                room.setFloor(floor);
                if (roomSize != null) {
                    room.setRoomSize(roomSize);
                }

                // Location not provided; stash geo+address into extraAttributes for now
                if (room.getExtraAttributes() == null) {
                    room.setExtraAttributes(new HashMap<>());
                }
                if (lat != null) { room.getExtraAttributes().put("lat", lat); }
                if (lng != null) { room.getExtraAttributes().put("lng", lng); }
                if (StringUtils.hasText(address)) { room.getExtraAttributes().put("address", address); }
                if (StringUtils.hasText(city)) { room.getExtraAttributes().put("city", city); }
                if (StringUtils.hasText(district)) { room.getExtraAttributes().put("district", district); }
                if (StringUtils.hasText(commune)) { room.getExtraAttributes().put("commune", commune); }
                if (StringUtils.hasText(village)) { room.getExtraAttributes().put("village", village); }

                if (hasFan != null) { room.setHasFan(hasFan); }
                if (hasAirConditioner != null) { room.setHasAirConditioner(hasAirConditioner); }
                if (hasParking != null) { room.setHasParking(hasParking); }
                if (hasPrivateBathroom != null) { room.setHasPrivateBathroom(hasPrivateBathroom); }
                if (hasBalcony != null) { room.setHasBalcony(hasBalcony); }
                if (hasKitchen != null) { room.setHasKitchen(hasKitchen); }
                if (hasFridge != null) { room.setHasFridge(hasFridge); }
                if (hasWashingMachine != null) { room.setHasWashingMachine(hasWashingMachine); }
                if (hasTV != null) { room.setHasTV(hasTV); }
                if (hasWiFi != null) { room.setHasWiFi(hasWiFi); }
                if (hasElevator != null) { room.setHasElevator(hasElevator); }

                if (maxOccupants != null) { room.setMaxOccupants(maxOccupants); }
                if (isPetFriendly != null) { room.setIsPetFriendly(isPetFriendly); }
                if (isSmokingAllowed != null) { room.setIsSmokingAllowed(isSmokingAllowed); }
                if (isSharedRoom != null) { room.setIsSharedRoom(isSharedRoom); }
                if (genderPreference != null) { room.setGenderPreference(genderPreference); }

                if (roomType != null) { room.setRoomType(roomType); }
                if (propertyType != null) { room.setPropertyType(propertyType); }

                if (distanceToCenter != null) { room.setDistanceToCenter(distanceToCenter); }
                if (nearbyLandmarks != null && !nearbyLandmarks.isEmpty()) { room.setNearbyLandmarks(nearbyLandmarks); }

                if (isUtilityIncluded != null) { room.setIsUtilityIncluded(isUtilityIncluded); }
                if (depositRequired != null) { room.setDepositRequired(depositRequired); }
                if (minStayMonths != null) { room.setMinStayMonths(minStayMonths); }

                if (hasPhotos != null) { room.setHasPhotos(hasPhotos); }
                if (photoCount != null) { room.setPhotoCount(photoCount); }
                if (hasVideoTour != null) { room.setHasVideoTour(hasVideoTour); }

                if (verifiedListing != null) { room.setVerifiedListing(verifiedListing); }

                if (availableFrom != null) { room.setAvailableFrom(availableFrom); }
                if (availableTo != null) { room.setAvailableTo(availableTo); }

                room.setCreatedAt(LocalDateTime.now());
                room.setLastUpdated(LocalDateTime.now());

                validRooms.add(room);
            }

            return skippedRoomDocumentRepository.saveAll(skippedDocs)
                .thenMany(roomRepository.saveAll(validRooms))
                .collectList()
                .map(saved -> new RoomImportSummary(saved.size(), skippedDocs.size(), skippedRows, reasonsPerRow));

        } catch (IOException e) {
            return Mono.error(new RuntimeException("Fail to read Excel file", e));
        }
    }

    // ---------- helpers ----------

    private void recordSkipMultiple(
        List<String> reasonsList,
        Map<String, Object> rowData,
        int displayRow,
        String batchId,
        List<Integer> skippedRows,
        Map<Integer, List<String>> reasonsPerRow,
        List<SkippedRoomDocument> skippedDocs) {

        skippedRows.add(displayRow);
        reasonsPerRow.put(displayRow, new ArrayList<>(reasonsList));
        skippedDocs.add(buildSkippedRoomDocument(displayRow, rowData, reasonsList, batchId));
    }

    private SkippedRoomDocument buildSkippedRoomDocument(
        int rowNumber,
        Map<String, Object> rowData,
        List<String> reasons,
        String batchId) {

        return SkippedRoomDocument.builder()
            .rowNumber(rowNumber)
            .rowData(rowData)
            .reasons(reasons)
            .uploadBatchId(batchId)
            .uploadDate(LocalDateTime.now())
            .build();
    }

    private Map<String, Integer> readHeaderIndex(Row headerRow) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < headerRow.getLastCellNum(); i++) {
            Cell c = headerRow.getCell(i);
            if (c == null) {
                continue;
            }
            String raw = c.getStringCellValue();
            if (!StringUtils.hasText(raw)) {
                continue;
            }
            map.put(normalizeHeader(raw), i);
        }
        return map;
    }

    private String normalizeHeader(String s) {
        String n = s.trim().toLowerCase(Locale.ROOT)
            .replaceAll("[_\\s]+", "-")
            .replaceAll("[^a-z0-9\\-]", "");
        return n;
    }

    private String asString(Row row, Integer idx) {
        if (idx == null) { return null; }
        Cell cell = row.getCell(idx);
        if (cell == null) { return null; }
        try {
            if (cell.getCellType() == CellType.STRING) {
                String v = cell.getStringCellValue();
                if (StringUtils.hasText(v)) { return v.trim(); }
            } else if (cell.getCellType() == CellType.NUMERIC) {
                double d = cell.getNumericCellValue();
                if (Math.floor(d) == d) { return String.valueOf((long) d); }
                return String.valueOf(d);
            } else if (cell.getCellType() == CellType.BOOLEAN) {
                return String.valueOf(cell.getBooleanCellValue());
            } else if (cell.getCellType() == CellType.FORMULA) {
                return cell.getStringCellValue();
            }
        } catch (Exception ignored) { }
        return null;
    }

    private Double asDouble(Row row, Integer idx) {
        if (idx == null) { return null; }
        Cell cell = row.getCell(idx);
        if (cell == null) { return null; }
        try {
            if (cell.getCellType() == CellType.NUMERIC) {
                return cell.getNumericCellValue();
            } else if (cell.getCellType() == CellType.STRING) {
                String s = cell.getStringCellValue();
                if (StringUtils.hasText(s)) { return Double.valueOf(s.trim()); }
            }
        } catch (Exception ignored) { }
        return null;
    }

    private Integer asInteger(Row row, Integer idx) {
        Double d = asDouble(row, idx);
        if (d == null) { return null; }
        return d.intValue();
    }

    private Boolean asBoolean(Row row, Integer idx) {
        if (idx == null) { return null; }
        Cell cell = row.getCell(idx);
        if (cell == null) { return null; }
        try {
            if (cell.getCellType() == CellType.BOOLEAN) {
                return cell.getBooleanCellValue();
            } else {
                String s = asString(row, idx);
                if (!StringUtils.hasText(s)) { return null; }
                String t = s.trim().toLowerCase(Locale.ROOT);
                switch (t) {
                    case "true":
                    case "yes":
                    case "y":
                    case "1":
                        return true;
                    case "false":
                    case "no":
                    case "n":
                    case "0":
                        return false;
                    default:
                        return null;
                }
            }
        } catch (Exception ignored) { }
        return null;
    }

    private <E extends Enum<E>> E asEnum(Row row, Integer idx, Class<E> type) {
        String s = asString(row, idx);
        if (!StringUtils.hasText(s)) { return null; }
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

    private List<String> asCommaList(Row row, Integer idx) {
        String s = asString(row, idx);
        if (!StringUtils.hasText(s)) { return Collections.emptyList(); }
        return Stream.of(s.split(","))
            .map(String::trim)
            .filter(StringUtils::hasText)
            .toList();
    }

    private LocalDateTime asLocalDateTime(Row row, Integer idx) {
        if (idx == null) { return null; }
        Cell cell = row.getCell(idx);
        if (cell == null) { return null; }
        try {
            if (DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue();
            }
            String s = asString(row, idx);
            if (!StringUtils.hasText(s)) { return null; }

            for (var fmt : DATETIME_FORMATS) {
                try { return LocalDateTime.parse(s.trim(), fmt); } catch (Exception ignored) { }
            }
            for (var fmt : DATE_FORMATS) {
                try { return LocalDate.parse(s.trim(), fmt).atStartOfDay(); } catch (Exception ignored) { }
            }
        } catch (Exception ignored) { }
        return null;
    }

    private void put(Map<String, Object> map, String key, Object val) {
        if (val != null && !(val instanceof String && !StringUtils.hasText((String) val))) {
            map.put(key, val);
        }
    }
}
