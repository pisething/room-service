package com.piseth.java.school.roomservice.service.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.util.List;

import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.query.Criteria;

import com.piseth.java.school.roomservice.domain.enumeration.GenderPreference;
import com.piseth.java.school.roomservice.domain.enumeration.PropertyType;
import com.piseth.java.school.roomservice.domain.enumeration.RoomType;
import com.piseth.java.school.roomservice.dto.RoomFilterDTO;
import com.piseth.java.school.roomservice.util.RoomConstants;
import com.piseth.java.school.roomservice.util.RoomCriteriaBuilder;

public class RoomCriteriaBuilderTest {
	
	@Test
    void shouldReturnEmptyCriteria_whenNoFilterProvided() {
        RoomFilterDTO filter = new RoomFilterDTO();

        Criteria criteria = RoomCriteriaBuilder.build(filter);

        assertThat(criteria.getCriteriaObject()).isEmpty();
    }

    @Test
    void shouldAddNameCriteria_whenNameProvided() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setName("Luxury Room");

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"name\"").contains("Luxury Room");
    }

    @Test
    void shouldAddFloorCriteria_whenFloorProvided() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setFloor(2);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"floor\"").contains("2");
    }

    @Test
    void shouldAddRoomSizeRange_whenMinOrMaxProvided() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setRoomSizeMin(20.0);
        filter.setRoomSizeMax(40.0);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"roomSize\"").contains("$gte").contains("$lte");
    }

    @Test
    void shouldAddCityAndDistrict() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setCity("Phnom Penh");
        filter.setDistrict("Chamkarmon");

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"location.city\"").contains("Phnom Penh");
        assertThat(json).contains("\"location.district\"").contains("Chamkarmon");
    }

    @Test
    void shouldAddPrice_withOp_lt() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setPrice(500d);
        filter.setPriceOp(RoomConstants.OP_LT);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"price\"").contains("$lt");
    }

    @Test
    void shouldAddPrice_withOp_lte() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setPrice(500d);
        filter.setPriceOp(RoomConstants.OP_LTE);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"price\"").contains("$lte");
    }

    @Test
    void shouldAddPrice_withOp_gt() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setPrice(500d);
        filter.setPriceOp(RoomConstants.OP_GT);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"price\"").contains("$gt");
    }

    @Test
    void shouldAddPrice_withOp_gte() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setPrice(500d);
        filter.setPriceOp(RoomConstants.OP_GTE);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"price\"").contains("$gte");
    }

    @Test
    void shouldAddPrice_withOp_eq() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setPrice(500d);
        filter.setPriceOp(RoomConstants.OP_EQ);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"price\"").contains("500");
    }

    @Test
    void shouldAddPriceRange_whenMinAndMaxProvided() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setPriceMin(200d);
        filter.setPriceMax(800d);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"price\"").contains("$gte").contains("$lte");
    }
    
    @Test
    void shouldLogWarning_whenInvalidPriceOperatorProvided() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setPrice(100d);
        filter.setPriceOp("invalidOp"); // not lt, lte, gt, gte, eq

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        // The criteria will be empty because invalid operator is ignored
        assertThat(json).isEqualTo("{}");
        
    }


    @Test
    void shouldAddBooleanAmenities_andRules() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setHasWiFi(true);
        filter.setHasKitchen(true);
        filter.setHasElevator(false);
        filter.setIsSharedRoom(false);
        filter.setIsPetFriendly(true);
        filter.setIsSmokingAllowed(false);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"hasWiFi\"").contains("true");
        assertThat(json).contains("\"hasKitchen\"").contains("true");
        assertThat(json).contains("\"hasElevator\"").contains("false");
        assertThat(json).contains("\"isSharedRoom\"").contains("false");
        assertThat(json).contains("\"isPetFriendly\"").contains("true");
        assertThat(json).contains("\"isSmokingAllowed\"").contains("false");
    }
    
    @Test
    void shouldAddHasWashingMachineAndHasTV() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setHasWashingMachine(true);
        filter.setHasTV(false);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        var and = andList(criteria);

        Document washingMachineDoc = findCriterion(and, RoomConstants.FIELD_HAS_WASHING_MACHINE);
        Document tvDoc = findCriterion(and, RoomConstants.FIELD_HAS_TV);

        assertThat(washingMachineDoc).isNotNull();
        assertThat(washingMachineDoc.get(RoomConstants.FIELD_HAS_WASHING_MACHINE)).isEqualTo(true);

        assertThat(tvDoc).isNotNull();
        assertThat(tvDoc.get(RoomConstants.FIELD_HAS_TV)).isEqualTo(false);
    }

    @Test
    void shouldAddEnums_roomType_propertyType_genderPreference() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setRoomType(RoomType.STUDIO);
        filter.setPropertyType(PropertyType.APARTMENT);
        filter.setGenderPreference(GenderPreference.NO_PREFERENCE);

        Criteria c = RoomCriteriaBuilder.build(filter);
        List<Document> and = andList(c);

        Document roomTypeDoc = findCriterion(and, "roomType");
        Document propertyTypeDoc = findCriterion(and, "propertyType");
        Document genderPrefDoc = findCriterion(and, "genderPreference");

        assertThat(roomTypeDoc).isNotNull();
        assertThat(roomTypeDoc.get("roomType")).isEqualTo(RoomType.STUDIO);

        assertThat(propertyTypeDoc).isNotNull();
        assertThat(propertyTypeDoc.get("propertyType")).isEqualTo(PropertyType.APARTMENT);

        assertThat(genderPrefDoc).isNotNull();
        assertThat(genderPrefDoc.get("genderPreference")).isEqualTo(GenderPreference.NO_PREFERENCE);
    }

    @Test
    void shouldAddVerifiedListing() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setVerifiedListing(true);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"verifiedListing\"").contains("true");
    }
    @Test
    void shouldAddAvailableFrom_gte() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setAvailableFrom(LocalDateTime.of(2025, 9, 1, 0, 0));

        Criteria c = RoomCriteriaBuilder.build(filter);
        var and = andList(c);

        Document fromDoc = findCriterion(and, "availableFrom");

        assertThat(fromDoc).isNotNull();
        assertThat(((Document) fromDoc.get("availableFrom")).containsKey("$gte")).isTrue();
    }

    @Test
    void shouldAddAvailableTo_lte() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setAvailableTo(LocalDateTime.of(2025, 12, 31, 0, 0));

        Criteria c = RoomCriteriaBuilder.build(filter);
        var and = andList(c);

        Document toDoc = findCriterion(and, "availableTo");

        assertThat(toDoc).isNotNull();
        assertThat(((Document) toDoc.get("availableTo")).containsKey("$lte")).isTrue();
    }

    @Test
    void shouldAddMinStayMonths_gte() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setMinStayMonths(6);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"minStayMonths\"").contains("$gte");
    }

    @Test
    void shouldAddMaxOccupants_lte() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setMaxOccupants(3);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"maxOccupants\"").contains("$lte");
    }

    @Test
    void shouldAddNearbyLandmarks_in() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setNearbyLandmarks(List.of("university", "mall"));

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"nearbyLandmarks\"").contains("$in");
    }

    // ---- SORT TESTS ----

    @Test
    void sort_withValidFieldASC() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setDirection("asc");
        filter.setSortBy("price");

        Sort sort = RoomCriteriaBuilder.sort(filter);

        assertThat(sort.getOrderFor("price")).isNotNull();
        assertThat(sort.getOrderFor("price").getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void sort_withInvalidField_throwException() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setDirection("asc");
        filter.setSortBy("type"); // invalid field

        assertThatThrownBy(() -> RoomCriteriaBuilder.sort(filter))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Invalid sort field");
    }

    @Test
    void sort_withDefaultValue() {
        RoomFilterDTO filter = new RoomFilterDTO(); // no sortBy or direction

        Sort sort = RoomCriteriaBuilder.sort(filter);

        assertThat(sort.getOrderFor("name")).isNotNull();
        assertThat(sort.getOrderFor("name").getDirection()).isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void sort_withDirectionDESC() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setDirection("desc");

        Sort sort = RoomCriteriaBuilder.sort(filter);

        assertThat(sort.getOrderFor("name")).isNotNull();
        assertThat(sort.getOrderFor("name").getDirection()).isEqualTo(Sort.Direction.DESC);
    }
    
 // --- MORE BOOLEAN AMENITIES / RULES ---

    @Test
    void shouldAddMoreBooleanAmenitiesAndRules() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setHasFridge(true);
        filter.setHasParking(true);
        filter.setHasPrivateBathroom(true);
        filter.setHasBalcony(false);
        filter.setHasFan(true);
        filter.setHasAirConditioner(false);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"hasFridge\"").contains("true");
        assertThat(json).contains("\"hasParking\"").contains("true");
        assertThat(json).contains("\"hasPrivateBathroom\"").contains("true");
        assertThat(json).contains("\"hasBalcony\"").contains("false");
        assertThat(json).contains("\"hasFan\"").contains("true");
        assertThat(json).contains("\"hasAirConditioner\"").contains("false");
    }

    // --- ENUM NEGATIVE (nulls should not add criteria) ---

    @Test
    void shouldNotAddEnumCriteria_whenEnumsAreNull() {
        RoomFilterDTO filter = new RoomFilterDTO();
        // all enums null by default

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).doesNotContain("\"roomType\"");
        assertThat(json).doesNotContain("\"propertyType\"");
        assertThat(json).doesNotContain("\"genderPreference\"");
    }

    // --- VERIFIED LISTING false ---

    @Test
    void shouldAddVerifiedListingFalse() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setVerifiedListing(false);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"verifiedListing\"").contains("false");
    }

    // --- DATE EDGE CASES (only from / only to already covered; add both present) ---

    @Test
    void shouldAddAvailableFromAndTo() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setAvailableFrom(LocalDateTime.of(2025, 9, 1, 0, 0));
        filter.setAvailableTo(LocalDateTime.of(2025, 12, 31, 0, 0));

        Criteria c = RoomCriteriaBuilder.build(filter);
        var and = andList(c);

        Document fromDoc = findCriterion(and, "availableFrom");
        Document toDoc   = findCriterion(and, "availableTo");

        assertThat(fromDoc).isNotNull();
        assertThat(((Document) fromDoc.get("availableFrom")).containsKey("$gte")).isTrue();

        assertThat(toDoc).isNotNull();
        assertThat(((Document) toDoc.get("availableTo")).containsKey("$lte")).isTrue();
    }


    // --- PRICE NEGATIVE CASES (range requires both min & max in your builder) ---

    @Test
    void priceMinOnly_shouldNotAddRange() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setPriceMin(200d); // no max

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        // With your current builder logic, price range is added ONLY if both min and max exist
        assertThat(json).doesNotContain("\"price\""); // no price $gte/$lte added
    }

    @Test
    void priceMaxOnly_shouldNotAddRange() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setPriceMax(800d); // no min

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).doesNotContain("\"price\"");
    }

    // --- ROOM SIZE EDGE CASES (builder supports min OR max) ---

    @Test
    void roomSizeMinOnly_shouldAddGte() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setRoomSizeMin(18.0);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"roomSize\"").contains("$gte");
    }

    @Test
    void roomSizeMaxOnly_shouldAddLte() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setRoomSizeMax(30.0);

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).contains("\"roomSize\"").contains("$lte");
    }

    // --- LANDMARKS EDGE CASES ---

    @Test
    void nearbyLandmarksEmpty_shouldNotAddIn() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setNearbyLandmarks(List.of()); // empty

        Criteria criteria = RoomCriteriaBuilder.build(filter);
        String json = toJson(criteria);

        assertThat(json).doesNotContain("\"nearbyLandmarks\"");
    }

    // --- SORT: other allowed fields ---

    @Test
    void sort_byCreatedAt_desc() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setSortBy("createdAt");
        filter.setDirection("desc");

        Sort sort = RoomCriteriaBuilder.sort(filter);

        assertThat(sort.getOrderFor("createdAt")).isNotNull();
        assertThat(sort.getOrderFor("createdAt").getDirection())
            .isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void sort_byRoomSize_asc() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setSortBy("roomSize");
        filter.setDirection("asc");

        Sort sort = RoomCriteriaBuilder.sort(filter);

        assertThat(sort.getOrderFor("roomSize")).isNotNull();
        assertThat(sort.getOrderFor("roomSize").getDirection())
            .isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void sort_byCity_asc() {
        RoomFilterDTO filter = new RoomFilterDTO();
        filter.setSortBy("location.city"); // allowed in ALLOWED_SORT_FIELDS
        filter.setDirection("asc");

        Sort sort = RoomCriteriaBuilder.sort(filter);

        assertThat(sort.getOrderFor("location.city")).isNotNull();
        assertThat(sort.getOrderFor("location.city").getDirection())
            .isEqualTo(Sort.Direction.ASC);
    }


    // --- helpers ---

    private static String toJson(Criteria criteria) {
        Document doc = criteria.getCriteriaObject();
        return doc == null ? "{}" : doc.toJson();
    }
    
    @SuppressWarnings("unchecked")
    private static List<Document> andList(Criteria criteria) {
        Document root = criteria.getCriteriaObject();
        Object and = root.get("$and");
        return and instanceof List<?> list ? (List<Document>) list : List.of();
    }

    private static Document findCriterion(List<Document> and, String fieldName) {
        for (Document d : and) {
            if (d.containsKey(fieldName)) {
                return d;
            }
        }
        return null;
    }

}
