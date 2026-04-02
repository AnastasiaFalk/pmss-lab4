package dev.falkovska;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "battery_table")
public class BatteryEntity {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public long timestamp; // Час запису
    public float level;    // Значення (0-100)
    public String type = "Battery Level"; // Тип вимірювання
}