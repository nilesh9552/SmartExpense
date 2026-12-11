package com.smartexpense.models;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;
import java.io.Serializable;

/**
 * Model representing an item in the offline cloud synchronization queue.
 */
@Entity(tableName = "sync_queue")
public class SyncQueueItem implements Serializable {

    public static final String OP_INSERT = "INSERT";
    public static final String OP_UPDATE = "UPDATE";
    public static final String OP_DELETE = "DELETE";

    public static final String TYPE_EXPENSE = "EXPENSE";
    public static final String TYPE_INCOME = "INCOME";
    public static final String TYPE_BUDGET = "BUDGET";
    public static final String TYPE_CATEGORY = "CATEGORY";

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    private long id;

    @ColumnInfo(name = "entity_type")
    private String entityType;

    @ColumnInfo(name = "entity_id")
    private String entityId;

    @ColumnInfo(name = "operation")
    private String operation;

    @ColumnInfo(name = "payload")
    private String payload;

    @ColumnInfo(name = "timestamp")
    private long timestamp;

    @ColumnInfo(name = "retry_count", defaultValue = "0")
    private int retryCount = 0;

    public SyncQueueItem() {
    }

    @Ignore
    public SyncQueueItem(String entityType, String entityId, String operation, String payload) {
        this.entityType = entityType;
        this.entityId = entityId;
        this.operation = operation;
        this.payload = payload;
        this.timestamp = System.currentTimeMillis();
        this.retryCount = 0;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public String getEntityId() {
        return entityId;
    }

    public void setEntityId(String entityId) {
        this.entityId = entityId;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(int retryCount) {
        this.retryCount = retryCount;
    }
}
