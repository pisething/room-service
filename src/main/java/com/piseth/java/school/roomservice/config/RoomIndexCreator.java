package com.piseth.java.school.roomservice.config;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.index.GeospatialIndex;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.ReactiveIndexOperations;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;

@Component
@RequiredArgsConstructor
@Slf4j
public class RoomIndexCreator implements ApplicationListener<ApplicationReadyEvent>{

    private final ReactiveMongoTemplate mongoTemplate;

	
    @Override
  	public void onApplicationEvent(ApplicationReadyEvent event) {
  		ReactiveIndexOperations indexOps = mongoTemplate.indexOps("room");

          Flux.merge(
                  indexOps.createIndex(new Index().on("price", Sort.Direction.ASC).named("idx_price")),
                  indexOps.createIndex(new Index().on("floor", Sort.Direction.ASC).named("idx_floor")),
                  indexOps.createIndex(new Index().on("roomSize", Sort.Direction.ASC).named("idx_room_size")),
                  indexOps.createIndex(new Index().on("location.city", Sort.Direction.ASC).named("idx_city")),
                  indexOps.createIndex(new Index().on("location.district", Sort.Direction.ASC).named("idx_district")),
                  //indexOps.createIndex(new GeospatialIndex("location.coordinates").named("idx_coordinates")),
                  //db.room.createIndex({ "location.coordinates": "2dsphere" }, { name: "idx_coordinates" })
                  indexOps.createIndex(new Index().on("hasFan", Sort.Direction.ASC).named("idx_hasFan")),
                  indexOps.createIndex(new Index().on("hasAirConditioner", Sort.Direction.ASC).named("idx_hasAirConditioner")),
                  indexOps.createIndex(new Index().on("hasParking", Sort.Direction.ASC).named("idx_hasParking")),
                  indexOps.createIndex(new Index().on("hasPrivateBathroom", Sort.Direction.ASC).named("idx_hasPrivateBathroom")),
                  indexOps.createIndex(new Index().on("hasKitchen", Sort.Direction.ASC).named("idx_hasKitchen")),
                  indexOps.createIndex(new Index().on("hasWiFi", Sort.Direction.ASC).named("idx_hasWiFi")),
                  indexOps.createIndex(new Index().on("isSharedRoom", Sort.Direction.ASC).named("idx_isSharedRoom")),
                  indexOps.createIndex(new Index().on("genderPreference", Sort.Direction.ASC).named("idx_genderPreference")),
                  indexOps.createIndex(new Index().on("roomType", Sort.Direction.ASC).named("idx_roomType")),
                  indexOps.createIndex(new Index().on("propertyType", Sort.Direction.ASC).named("idx_propertyType")),
                  indexOps.createIndex(new Index().on("availableFrom", Sort.Direction.ASC).named("idx_availableFrom")),
                  indexOps.createIndex(new Index().on("verifiedListing", Sort.Direction.ASC).named("idx_verifiedListing")),
                  indexOps.createIndex(new Index().on("createdAt", Sort.Direction.DESC).named("idx_createdAt"))
          ).subscribe(
                  name -> log.info("Index created: {}", name),
                  error -> log.error("Error creating index", error),
                  () -> log.info("All indexes created successfully")
          );
  	}

}
