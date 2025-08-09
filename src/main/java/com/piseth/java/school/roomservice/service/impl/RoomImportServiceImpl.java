package com.piseth.java.school.roomservice.service.impl;

import static com.piseth.java.school.roomservice.util.ExcelParsingUtils.*;
import static com.piseth.java.school.roomservice.util.RoomImportConstants.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.apache.poi.ss.usermodel.Cell;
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

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Service
@Slf4j
@RequiredArgsConstructor
public class RoomImportServiceImpl implements RoomImportService{
	
	private final SkippedRoomDocumentRepository skippedRoomDocumentRepository;
	private final RoomRepository roomRepository;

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

    // ---------------------------------------------------------
    // Orchestrator
    // ---------------------------------------------------------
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
                processRow(row, displayRow, batchId, headerIndex, validRooms, skippedRows, reasonsPerRow, skippedDocs);
            }

            return skippedRoomDocumentRepository.saveAll(skippedDocs)
                .thenMany(roomRepository.saveAll(validRooms))
                .collectList()
                .map(saved -> new RoomImportSummary(saved.size(), skippedDocs.size(), skippedRows, reasonsPerRow));

        } catch (IOException e) {
            return Mono.error(new RuntimeException("Fail to read Excel file", e));
        }
    }

    // ---------------------------------------------------------
    // Per Row
    // ---------------------------------------------------------
    private void processRow(
            Row row,
            int displayRow,
            String batchId,
            Map<String, Integer> headerIndex,
            List<Room> validRooms,
            List<Integer> skippedRows,
            Map<Integer, List<String>> reasonsPerRow,
            List<SkippedRoomDocument> skippedDocs) {

        if (row == null) {
            recordSkipMultiple(List.of("Empty row"), Collections.emptyMap(), displayRow, batchId, skippedRows, reasonsPerRow, skippedDocs);
            return;
        }

        RoomRow rr = extractRow(row, headerIndex, displayRow);
        List<String> errors = validateRow(rr, headerIndex, row);

        if (!errors.isEmpty()) {
            Map<String, Object> rowData = buildRowData(rr);
            recordSkipMultiple(errors, rowData, displayRow, batchId, skippedRows, reasonsPerRow, skippedDocs);
            return;
        }

        Room room = buildRoom(rr);
        room.setCreatedAt(LocalDateTime.now());
        room.setLastUpdated(LocalDateTime.now());

        validRooms.add(room);
    }

    // ---------------------------------------------------------
    // Header index
    // ---------------------------------------------------------
    private Map<String, Integer> readHeaderIndex(Row headerRow) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < headerRow.getLastCellNum(); i++) {
            Cell c = headerRow.getCell(i);
            if (c == null) continue;
            String raw = c.getStringCellValue();
            if (!StringUtils.hasText(raw)) continue;
            map.put(normalizeHeader(raw), i);
        }
        return map;
    }

    // ---------------------------------------------------------
    // Extract / Validate / Build RowData / Build Room
    // ---------------------------------------------------------
    private RoomRow extractRow(Row row, Map<String, Integer> headerIndex, int displayRow) {
        RoomRow rr = new RoomRow();
        rr.setDisplayRow(displayRow);

        rr.setName(asString(row, headerIndex.get(H_NAME)));
        rr.setPrice(asDouble(row, headerIndex.get(H_PRICE)));
        rr.setFloor(asInteger(row, headerIndex.get(H_FLOOR)));
        rr.setRoomSize(asDouble(row, headerIndex.get(H_ROOM_SIZE)));

        rr.setLat(asDouble(row, headerIndex.get(H_LAT)));
        rr.setLng(asDouble(row, headerIndex.get(H_LNG)));
        rr.setAddress(asString(row, headerIndex.get(H_ADDRESS)));
        rr.setCity(asString(row, headerIndex.get(H_CITY)));
        rr.setDistrict(asString(row, headerIndex.get(H_DISTRICT)));
        rr.setCommune(asString(row, headerIndex.get(H_COMMUNE)));
        rr.setVillage(asString(row, headerIndex.get(H_VILLAGE)));

        rr.setHasFan(asBoolean(row, headerIndex.get(H_HAS_FAN)));
        rr.setHasAirConditioner(asBoolean(row, headerIndex.get(H_HAS_AC)));
        rr.setHasParking(asBoolean(row, headerIndex.get(H_HAS_PARKING)));
        rr.setHasPrivateBathroom(asBoolean(row, headerIndex.get(H_HAS_PRIVATE_BATHROOM)));
        rr.setHasBalcony(asBoolean(row, headerIndex.get(H_HAS_BALCONY)));
        rr.setHasKitchen(asBoolean(row, headerIndex.get(H_HAS_KITCHEN)));
        rr.setHasFridge(asBoolean(row, headerIndex.get(H_HAS_FRIDGE)));
        rr.setHasWashingMachine(asBoolean(row, headerIndex.get(H_HAS_WASHING_MACHINE)));
        rr.setHasTV(asBoolean(row, headerIndex.get(H_HAS_TV)));
        rr.setHasWiFi(asBoolean(row, headerIndex.get(H_HAS_WIFI)));
        rr.setHasElevator(asBoolean(row, headerIndex.get(H_HAS_ELEVATOR)));

        rr.setMaxOccupants(asInteger(row, headerIndex.get(H_MAX_OCCUPANTS)));
        rr.setIsPetFriendly(asBoolean(row, headerIndex.get(H_IS_PET_FRIENDLY)));
        rr.setIsSmokingAllowed(asBoolean(row, headerIndex.get(H_IS_SMOKING_ALLOWED)));
        rr.setIsSharedRoom(asBoolean(row, headerIndex.get(H_IS_SHARED_ROOM)));
        rr.setGenderPreference(asEnum(row, headerIndex.get(H_GENDER_PREF), GenderPreference.class));

        rr.setRoomType(asEnum(row, headerIndex.get(H_ROOM_TYPE), RoomType.class));
        rr.setPropertyType(asEnum(row, headerIndex.get(H_PROPERTY_TYPE), PropertyType.class));

        rr.setDistanceToCenter(asDouble(row, headerIndex.get(H_DISTANCE_TO_CENTER)));
        rr.setNearbyLandmarks(asCommaList(row, headerIndex.get(H_NEARBY_LANDMARKS)));

        rr.setIsUtilityIncluded(asBoolean(row, headerIndex.get(H_IS_UTILITY_INCLUDED)));
        rr.setDepositRequired(asBoolean(row, headerIndex.get(H_DEPOSIT_REQUIRED)));
        rr.setMinStayMonths(asInteger(row, headerIndex.get(H_MIN_STAY_MONTHS)));

        rr.setHasPhotos(asBoolean(row, headerIndex.get(H_HAS_PHOTOS)));
        rr.setPhotoCount(asInteger(row, headerIndex.get(H_PHOTO_COUNT)));
        rr.setHasVideoTour(asBoolean(row, headerIndex.get(H_HAS_VIDEO_TOUR)));

        rr.setVerifiedListing(asBoolean(row, headerIndex.get(H_VERIFIED_LISTING)));

        rr.setAvailableFrom(asLocalDateTime(row, headerIndex.get(H_AVAILABLE_FROM)));
        rr.setAvailableTo(asLocalDateTime(row, headerIndex.get(H_AVAILABLE_TO)));

        return rr;
    }

    private List<String> validateRow(RoomRow rr, Map<String, Integer> headerIndex, Row row) {
        List<String> errors = new ArrayList<>();

        if (!StringUtils.hasText(rr.getName())) {
            errors.add("Missing room name");
        }
        if (rr.getPrice() == null) {
            errors.add("Missing or invalid price");
        } else if (rr.getPrice() < 0) {
            errors.add("Price cannot be negative");
        }
        if (rr.getFloor() == null) {
            errors.add("Missing or invalid floor");
        } else if (rr.getFloor() < 0) {
            errors.add("Floor cannot be negative");
        }
        if (rr.getRoomSize() != null && rr.getRoomSize() <= 0) {
            errors.add("Room size must be > 0");
        }

        // enum hints (header present & non-empty cell → parse failed)
        if (headerIndex.containsKey(H_ROOM_TYPE) && asString(row, headerIndex.get(H_ROOM_TYPE)) != null && rr.getRoomType() == null) {
            errors.add("Invalid room-type (does not match enum)");
        }
        if (headerIndex.containsKey(H_PROPERTY_TYPE) && asString(row, headerIndex.get(H_PROPERTY_TYPE)) != null && rr.getPropertyType() == null) {
            errors.add("Invalid property-type (does not match enum)");
        }
        if (headerIndex.containsKey(H_GENDER_PREF) && asString(row, headerIndex.get(H_GENDER_PREF)) != null && rr.getGenderPreference() == null) {
            errors.add("Invalid gender-preference (does not match enum)");
        }

        // dates
        if (rr.getAvailableFrom() != null && rr.getAvailableTo() != null && rr.getAvailableFrom().isAfter(rr.getAvailableTo())) {
            errors.add("available-from must be <= available-to");
        }

        // geo bounds
        if (rr.getLat() != null && (rr.getLat() < -90 || rr.getLat() > 90)) {
            errors.add("lat must be between -90 and 90");
        }
        if (rr.getLng() != null && (rr.getLng() < -180 || rr.getLng() > 180)) {
            errors.add("lng must be between -180 and 180");
        }

        return errors;
    }

    private Map<String, Object> buildRowData(RoomRow rr) {
        Map<String, Object> rowData = new LinkedHashMap<>();

        put(rowData, H_NAME, rr.getName());
        put(rowData, H_PRICE, rr.getPrice());
        put(rowData, H_FLOOR, rr.getFloor());
        put(rowData, H_ROOM_SIZE, rr.getRoomSize());

        put(rowData, H_LAT, rr.getLat());
        put(rowData, H_LNG, rr.getLng());
        put(rowData, H_ADDRESS, rr.getAddress());
        put(rowData, H_CITY, rr.getCity());
        put(rowData, H_DISTRICT, rr.getDistrict());
        put(rowData, H_COMMUNE, rr.getCommune());
        put(rowData, H_VILLAGE, rr.getVillage());

        put(rowData, H_HAS_FAN, rr.getHasFan());
        put(rowData, H_HAS_AC, rr.getHasAirConditioner());
        put(rowData, H_HAS_PARKING, rr.getHasParking());
        put(rowData, H_HAS_PRIVATE_BATHROOM, rr.getHasPrivateBathroom());
        put(rowData, H_HAS_BALCONY, rr.getHasBalcony());
        put(rowData, H_HAS_KITCHEN, rr.getHasKitchen());
        put(rowData, H_HAS_FRIDGE, rr.getHasFridge());
        put(rowData, H_HAS_WASHING_MACHINE, rr.getHasWashingMachine());
        put(rowData, H_HAS_TV, rr.getHasTV());
        put(rowData, H_HAS_WIFI, rr.getHasWiFi());
        put(rowData, H_HAS_ELEVATOR, rr.getHasElevator());

        put(rowData, H_MAX_OCCUPANTS, rr.getMaxOccupants());
        put(rowData, H_IS_PET_FRIENDLY, rr.getIsPetFriendly());
        put(rowData, H_IS_SMOKING_ALLOWED, rr.getIsSmokingAllowed());
        put(rowData, H_IS_SHARED_ROOM, rr.getIsSharedRoom());
        put(rowData, H_GENDER_PREF, rr.getGenderPreference());

        put(rowData, H_ROOM_TYPE, rr.getRoomType());
        put(rowData, H_PROPERTY_TYPE, rr.getPropertyType());

        put(rowData, H_DISTANCE_TO_CENTER, rr.getDistanceToCenter());
        put(rowData, H_NEARBY_LANDMARKS, rr.getNearbyLandmarks());

        put(rowData, H_IS_UTILITY_INCLUDED, rr.getIsUtilityIncluded());
        put(rowData, H_DEPOSIT_REQUIRED, rr.getDepositRequired());
        put(rowData, H_MIN_STAY_MONTHS, rr.getMinStayMonths());

        put(rowData, H_HAS_PHOTOS, rr.getHasPhotos());
        put(rowData, H_PHOTO_COUNT, rr.getPhotoCount());
        put(rowData, H_HAS_VIDEO_TOUR, rr.getHasVideoTour());

        put(rowData, H_VERIFIED_LISTING, rr.getVerifiedListing());

        put(rowData, H_AVAILABLE_FROM, rr.getAvailableFrom());
        put(rowData, H_AVAILABLE_TO, rr.getAvailableTo());

        return rowData;
    }

    private Room buildRoom(RoomRow rr) {
        Room room = new Room();

        room.setName(rr.getName());
        room.setPrice(rr.getPrice());
        room.setFloor(rr.getFloor());
        if (rr.getRoomSize() != null) room.setRoomSize(rr.getRoomSize());

        // Location not yet mapped to embedded object; stash into extraAttributes
        if (room.getExtraAttributes() == null) {
            room.setExtraAttributes(new HashMap<>());
        }
        if (rr.getLat() != null) room.getExtraAttributes().put("lat", rr.getLat());
        if (rr.getLng() != null) room.getExtraAttributes().put("lng", rr.getLng());
        if (StringUtils.hasText(rr.getAddress())) room.getExtraAttributes().put("address", rr.getAddress());
        if (StringUtils.hasText(rr.getCity())) room.getExtraAttributes().put("city", rr.getCity());
        if (StringUtils.hasText(rr.getDistrict())) room.getExtraAttributes().put("district", rr.getDistrict());
        if (StringUtils.hasText(rr.getCommune())) room.getExtraAttributes().put("commune", rr.getCommune());
        if (StringUtils.hasText(rr.getVillage())) room.getExtraAttributes().put("village", rr.getVillage());

        if (rr.getHasFan() != null) room.setHasFan(rr.getHasFan());
        if (rr.getHasAirConditioner() != null) room.setHasAirConditioner(rr.getHasAirConditioner());
        if (rr.getHasParking() != null) room.setHasParking(rr.getHasParking());
        if (rr.getHasPrivateBathroom() != null) room.setHasPrivateBathroom(rr.getHasPrivateBathroom());
        if (rr.getHasBalcony() != null) room.setHasBalcony(rr.getHasBalcony());
        if (rr.getHasKitchen() != null) room.setHasKitchen(rr.getHasKitchen());
        if (rr.getHasFridge() != null) room.setHasFridge(rr.getHasFridge());
        if (rr.getHasWashingMachine() != null) room.setHasWashingMachine(rr.getHasWashingMachine());
        if (rr.getHasTV() != null) room.setHasTV(rr.getHasTV());
        if (rr.getHasWiFi() != null) room.setHasWiFi(rr.getHasWiFi());
        if (rr.getHasElevator() != null) room.setHasElevator(rr.getHasElevator());

        if (rr.getMaxOccupants() != null) room.setMaxOccupants(rr.getMaxOccupants());
        if (rr.getIsPetFriendly() != null) room.setIsPetFriendly(rr.getIsPetFriendly());
        if (rr.getIsSmokingAllowed() != null) room.setIsSmokingAllowed(rr.getIsSmokingAllowed());
        if (rr.getIsSharedRoom() != null) room.setIsSharedRoom(rr.getIsSharedRoom());
        if (rr.getGenderPreference() != null) room.setGenderPreference(rr.getGenderPreference());

        if (rr.getRoomType() != null) room.setRoomType(rr.getRoomType());
        if (rr.getPropertyType() != null) room.setPropertyType(rr.getPropertyType());

        if (rr.getDistanceToCenter() != null) room.setDistanceToCenter(rr.getDistanceToCenter());
        if (rr.getNearbyLandmarks() != null && !rr.getNearbyLandmarks().isEmpty()) {
            room.setNearbyLandmarks(rr.getNearbyLandmarks());
        }

        if (rr.getIsUtilityIncluded() != null) room.setIsUtilityIncluded(rr.getIsUtilityIncluded());
        if (rr.getDepositRequired() != null) room.setDepositRequired(rr.getDepositRequired());
        if (rr.getMinStayMonths() != null) room.setMinStayMonths(rr.getMinStayMonths());

        if (rr.getHasPhotos() != null) room.setHasPhotos(rr.getHasPhotos());
        if (rr.getPhotoCount() != null) room.setPhotoCount(rr.getPhotoCount());
        if (rr.getHasVideoTour() != null) room.setHasVideoTour(rr.getHasVideoTour());

        if (rr.getVerifiedListing() != null) room.setVerifiedListing(rr.getVerifiedListing());

        if (rr.getAvailableFrom() != null) room.setAvailableFrom(rr.getAvailableFrom());
        if (rr.getAvailableTo() != null) room.setAvailableTo(rr.getAvailableTo());

        return room;
    }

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

    // ---------------------------------------------------------
    // Row DTO
    // ---------------------------------------------------------
    @Data
    private static class RoomRow {
        int displayRow;

        String name;
        Double price;
        Integer floor;
        Double roomSize;

        Double lat;
        Double lng;
        String address;
        String city;
        String district;
        String commune;
        String village;

        Boolean hasFan;
        Boolean hasAirConditioner;
        Boolean hasParking;
        Boolean hasPrivateBathroom;
        Boolean hasBalcony;
        Boolean hasKitchen;
        Boolean hasFridge;
        Boolean hasWashingMachine;
        Boolean hasTV;
        Boolean hasWiFi;
        Boolean hasElevator;

        Integer maxOccupants;
        Boolean isPetFriendly;
        Boolean isSmokingAllowed;
        Boolean isSharedRoom;
        GenderPreference genderPreference;

        RoomType roomType;
        PropertyType propertyType;

        Double distanceToCenter;
        List<String> nearbyLandmarks;

        Boolean isUtilityIncluded;
        Boolean depositRequired;
        Integer minStayMonths;

        Boolean hasPhotos;
        Integer photoCount;
        Boolean hasVideoTour;

        Boolean verifiedListing;

        LocalDateTime availableFrom;
        LocalDateTime availableTo;
    }
}
