package dev.falkovska;

import android.os.Bundle;
import android.os.Handler;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;

import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private float currentBattery = 100f;
    private boolean isRecording = false;
    private long currentFilter = 0;

    private AppDatabase db;
    private Handler handler = new Handler();
    private TextView tvLevel, tvStats;
    private LineChart chart;
    private Button btnStartStop;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = AppDatabase.getInstance(this);
        tvLevel = findViewById(R.id.tvLevel);
        tvStats = findViewById(R.id.tvStats);
        chart = findViewById(R.id.chart);
        btnStartStop = findViewById(R.id.btnStartStop);

        // Видалення старих даних (>24 год)
        new Thread(() -> {
            long dayAgo = System.currentTimeMillis() - (24 * 60 * 60 * 1000);
            db.batteryDao().deleteOldData(dayAgo);
        }).start();

        btnStartStop.setOnClickListener(v -> {
            isRecording = !isRecording;
            btnStartStop.setText(isRecording ? "Стоп" : "Старт");
            if (isRecording) handler.post(recordRunnable);
        });

        findViewById(R.id.btnClear).setOnClickListener(v -> new Thread(() -> {
            db.batteryDao().deleteAll();
            runOnUiThread(() -> {
                chart.clear();
                tvStats.setText("Дані видалено");
            });
        }).start());

        findViewById(R.id.btnAll).setOnClickListener(v -> {
            currentFilter = 0;
            updateChart();
        });

        findViewById(R.id.btnHour).setOnClickListener(v -> {
            currentFilter = System.currentTimeMillis() - (3600 * 1000);
            updateChart();
        });

        findViewById(R.id.btnExport).setOnClickListener(v -> exportToCSV());
    }

    private Runnable recordRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isRecording) return;
            currentBattery -= (Math.random() * 1.5);
            if (currentBattery < 0) currentBattery = 0;

            new Thread(() -> {
                BatteryEntity record = new BatteryEntity();
                record.timestamp = System.currentTimeMillis();
                record.level = currentBattery;
                db.batteryDao().insert(record);
                updateChart();
            }).start();
            handler.postDelayed(this, 3000);
        }
    };

    private void updateChart() {
        new Thread(() -> {
            List<BatteryEntity> dataList = (currentFilter == 0) ?
                    db.batteryDao().getAllData() : db.batteryDao().getDataFromTime(currentFilter);

            if (dataList.isEmpty()) return;

            ArrayList<Entry> entries = new ArrayList<>();
            float min = 100, max = 0, sum = 0;

            for (int i = 0; i < dataList.size(); i++) {
                float val = dataList.get(i).level;
                entries.add(new Entry(i, val));
                if (val < min) min = val;
                if (val > max) max = val;
                sum += val;
            }

            final float fMin = min, fMax = max, fAvg = sum / dataList.size();
            final int fCount = dataList.size();
            final int fMinutes = (int) (currentBattery * 2);

            LineDataSet set = new LineDataSet(entries, "Заряд %");
            LineData lineData = new LineData(set);

            runOnUiThread(() -> {
                chart.setData(lineData);
                chart.invalidate();
                tvStats.setText(String.format("Мін: %.1f%% | Макс: %.1f%% | Сер: %.1f%% | К-сть: %d", fMin, fMax, fAvg, fCount));
                tvLevel.setText(String.format("Заряд: %.1f%% (Час: ~%d хв)", currentBattery, fMinutes));
            });
        }).start();
    }

    private void exportToCSV() {
        new Thread(() -> {
            try {
                List<BatteryEntity> dataList = db.batteryDao().getAllData();
                if (dataList.isEmpty()) return;

                File file = new File(getExternalFilesDir(null), "battery_history.csv");
                FileWriter writer = new FileWriter(file);
                writer.append("ID,Timestamp,Level\n");
                for (BatteryEntity b : dataList) {
                    writer.append(b.id + "," + b.timestamp + "," + b.level + "\n");
                }
                writer.flush();
                writer.close();
                runOnUiThread(() -> Toast.makeText(this, "CSV збережено", Toast.LENGTH_SHORT).show());
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
}