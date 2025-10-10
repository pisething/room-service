package com.piseth.java.school.roomservice.domain;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.*;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Document("processed_events")
@CompoundIndexes({
    @CompoundIndex(name = "idx_agg_unique", def = "{'aggregateType': 1, 'aggregateId': 1}", unique = true)
})
public class ProcessedEvent {
    @Id
    private String id;

    private String aggregateType; // "Room"
    private String aggregateId;   // room id
    private String lastEventId;
    private Instant lastOccurredAt;
}
