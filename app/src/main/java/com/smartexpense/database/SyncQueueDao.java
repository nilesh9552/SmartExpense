package com.smartexpense.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.smartexpense.models.SyncQueueItem;
import java.util.List;

@Dao
public interface SyncQueueDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long enqueue(SyncQueueItem item);

    @Query("SELECT * FROM sync_queue ORDER BY timestamp ASC LIMIT :limit")
    List<SyncQueueItem> getPendingItems(int limit);

    @Query("DELETE FROM sync_queue WHERE id = :id")
    int delete(long id);

    @Query("DELETE FROM sync_queue WHERE entity_id = :entityId")
    int deleteByEntityId(String entityId);

    @Query("UPDATE sync_queue SET retry_count = retry_count + 1 WHERE id = :id")
    void incrementRetry(long id);

    @Query("SELECT COUNT(*) FROM sync_queue")
    int getPendingCount();

    @Query("DELETE FROM sync_queue")
    void clearAll();
}
