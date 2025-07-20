package com.piseth.java.school.roomservice.service.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.query.Criteria;

import com.piseth.java.school.roomservice.dto.RoomFilterDTO;
import com.piseth.java.school.roomservice.util.RoomCriteriaBuilder;

public class RoomCriteriaBuilderTest {
	
	@Test
	void shouldReturnEmptyCriteria_whenNoFilterProvided() {
		// given
		RoomFilterDTO filter = new RoomFilterDTO();
		// when
		Criteria criteria = RoomCriteriaBuilder.build(filter);
		// then
		assertThat(criteria.getCriteriaObject()).isEmpty();
	}
	
	@Test
	void shouldAddNameCriteria_whenNameProvided() {
		// given
		RoomFilterDTO filter = new RoomFilterDTO();
		filter.setName("Luxury Room");
		// when
		Criteria criteria = RoomCriteriaBuilder.build(filter);
		String json = criteria.getCriteriaObject().toJson();
		// then
		assertThat(json).contains("name", "Luxury Room");
	}
	
	@Test
	void shouldAddFloorCriteria_whenFloorProvided() {
		// given
		RoomFilterDTO filter = new RoomFilterDTO();
		filter.setFloor(2);
		// when
		Criteria criteria = RoomCriteriaBuilder.build(filter);
		String json = criteria.getCriteriaObject().toJson();
		// then
		assertThat(json).contains("floor", "2");
	}
	
	@Test
	void shouldAddPriceCriteria_withOperationLT() {
		// given
		RoomFilterDTO filter = new RoomFilterDTO();
		filter.setPrice(60d);
		filter.setPriceOp("lt");
		// when
		Criteria criteria = RoomCriteriaBuilder.build(filter);
		String json = criteria.getCriteriaObject().toJson();
		// then
		assertThat(json).contains("price").contains("$lt"); 
	}

}
