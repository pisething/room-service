package com.piseth.java.school.roomservice.repository;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

import com.piseth.java.school.roomservice.domain.Room;

import reactor.core.publisher.Flux;

public interface RoomRepository extends ReactiveMongoRepository<Room, String>{
	
	//Flux<Room> findByName(String name);
	
	Flux<Room> findByNameContainingIgnoreCase(String name);
	
	

	
}
