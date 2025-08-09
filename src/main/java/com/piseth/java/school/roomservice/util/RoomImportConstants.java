package com.piseth.java.school.roomservice.util;

import java.time.format.DateTimeFormatter;
import java.util.List;

public final class RoomImportConstants {

    private RoomImportConstants() {}

    // Headers
    public static final String H_NAME = "name";
    public static final String H_PRICE = "price";
    public static final String H_FLOOR = "floor";
    public static final String H_ROOM_SIZE = "room-size";

    public static final String H_LAT = "lat";
    public static final String H_LNG = "lng";
    public static final String H_ADDRESS = "address";
    public static final String H_CITY = "city";
    public static final String H_DISTRICT = "district";
    public static final String H_COMMUNE = "commune";
    public static final String H_VILLAGE = "village";

    public static final String H_HAS_FAN = "has-fan";
    public static final String H_HAS_AC = "has-air-conditioner";
    public static final String H_HAS_PARKING = "has-parking";
    public static final String H_HAS_PRIVATE_BATHROOM = "has-private-bathroom";
    public static final String H_HAS_BALCONY = "has-balcony";
    public static final String H_HAS_KITCHEN = "has-kitchen";
    public static final String H_HAS_FRIDGE = "has-fridge";
    public static final String H_HAS_WASHING_MACHINE = "has-washing-machine";
    public static final String H_HAS_TV = "has-tv";
    public static final String H_HAS_WIFI = "has-wifi";
    public static final String H_HAS_ELEVATOR = "has-elevator";

    public static final String H_MAX_OCCUPANTS = "max-occupants";
    public static final String H_IS_PET_FRIENDLY = "is-pet-friendly";
    public static final String H_IS_SMOKING_ALLOWED = "is-smoking-allowed";
    public static final String H_IS_SHARED_ROOM = "is-shared-room";
    public static final String H_GENDER_PREF = "gender-preference";

    public static final String H_ROOM_TYPE = "room-type";
    public static final String H_PROPERTY_TYPE = "property-type";

    public static final String H_DISTANCE_TO_CENTER = "distance-to-center";
    public static final String H_NEARBY_LANDMARKS = "nearby-landmarks";

    public static final String H_IS_UTILITY_INCLUDED = "is-utility-included";
    public static final String H_DEPOSIT_REQUIRED = "deposit-required";
    public static final String H_MIN_STAY_MONTHS = "min-stay-months";

    public static final String H_HAS_PHOTOS = "has-photos";
    public static final String H_PHOTO_COUNT = "photo-count";
    public static final String H_HAS_VIDEO_TOUR = "has-video-tour";
    public static final String H_VERIFIED_LISTING = "verified-listing";

    public static final String H_AVAILABLE_FROM = "available-from";
    public static final String H_AVAILABLE_TO = "available-to";

    // Date formats
    public static final List<DateTimeFormatter> DATE_FORMATS = List.of(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("MM/dd/yyyy")
    );

    public static final List<DateTimeFormatter> DATETIME_FORMATS = List.of(
        DateTimeFormatter.ISO_LOCAL_DATE_TIME
    );
}
