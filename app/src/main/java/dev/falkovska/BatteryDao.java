package dev.falkovska;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface BatteryDao {
    @Insert
    void insert(BatteryEntity data);

    @Query("SELECT * FROM battery_table ORDER BY timestamp ASC")
    List<BatteryEntity> getAllData();

    @Query("SELECT * FROM battery_table WHERE timestamp >= :timeFrom ORDER BY timestamp ASC")
    List<BatteryEntity> getDataFromTime(long timeFrom);

    @Query("DELETE FROM battery_table")
    void deleteAll();

    @Query("DELETE FROM battery_table WHERE timestamp < :limit")
    void deleteOldData(long limit);
}