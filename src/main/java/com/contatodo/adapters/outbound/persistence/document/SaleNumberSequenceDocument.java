package com.contatodo.adapters.outbound.persistence.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Counter document backing the atomic sale numbering.
 *
 * <p>A single document holds the global counter, so an increment is confined
 * to one MongoDB document and concurrent reservations cannot receive the same
 * value.</p>
 */
@Document(collection = SaleNumberSequenceDocument.COLLECTION_NAME)
public class SaleNumberSequenceDocument {

    public static final String COLLECTION_NAME = "saleNumberSequences";

    @Id
    private String id;
    private long value;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public long getValue() {
        return value;
    }

    public void setValue(long value) {
        this.value = value;
    }
}
