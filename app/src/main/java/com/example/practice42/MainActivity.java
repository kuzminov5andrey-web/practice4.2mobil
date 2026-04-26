package com.example.practice42;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.bumptech.glide.Glide;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;

public class MainActivity extends AppCompatActivity {

    private TextView tvCounter, tvWorkStatus;
    private ImageView ivRandomDog;
    private Handler handler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvCounter = findViewById(R.id.tvCounter);
        tvWorkStatus = findViewById(R.id.tvWorkStatus);
        ivRandomDog = findViewById(R.id.ivRandomDog);

        Button btnThreadBlocking = findViewById(R.id.btnThreadBlocking);
        Button btnThreadNonBlocking = findViewById(R.id.btnThreadNonBlocking);
        Button btnStartHandler = findViewById(R.id.btnStartHandler);
        Button btnStartWorkManager = findViewById(R.id.btnStartWorkManager);
        Button btnLoadImage = findViewById(R.id.btnLoadImage);

        // --- ЧАСТЬ 1: THREAD ---

        // Блокировка главного потока (ANR)
        btnThreadBlocking.setOnClickListener(v -> {
            try {
                Log.d("ThreadTest", "Запуск блокирующей операции в UI потоке");
                Thread.sleep(10000); // Спим 10 секунд
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        });

        // Запуск в фоновом потоке
        btnThreadNonBlocking.setOnClickListener(v -> {
            new Thread(() -> {
                try {
                    Log.d("ThreadTest", "Запуск операции в новом потоке");
                    Thread.sleep(5000);
                    Log.d("ThreadTest", "Операция в потоке завершена");
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }).start();
        });

        // --- ЧАСТЬ 2: HANDLER ---

        handler = new Handler(Looper.getMainLooper()) {
            @Override
            public void handleMessage(@NonNull Message msg) {
                int count = msg.getData().getInt("count");
                tvCounter.setText("Счетчик: " + count);
            }
        };

        btnStartHandler.setOnClickListener(v -> {
            new Thread(() -> {
                for (int i = 0; i <= 50; i++) {
                    try {
                        Thread.sleep(1000);
                        Message message = handler.obtainMessage();
                        Bundle bundle = new Bundle();
                        bundle.putInt("count", i);
                        message.setData(bundle);
                        handler.sendMessage(message);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }).start();
        });

        // --- ЧАСТЬ 3: WORKMANAGER ---

        btnStartWorkManager.setOnClickListener(v -> {
            WorkManager workManager = WorkManager.getInstance(this);

            // 1. Создание задач
            OneTimeWorkRequest work1 = createWork("Задача 1");
            OneTimeWorkRequest work2 = createWork("Задача 2");
            OneTimeWorkRequest work3 = createWork("Задача 3");
            OneTimeWorkRequest workParallel1 = createWork("Параллельная 1");
            OneTimeWorkRequest workParallel2 = createWork("Параллельная 2");

            // 2. Последовательный запуск (3 задачи)
            workManager.beginWith(work1)
                    .then(work2)
                    .then(work3)
                    .enqueue();

            // 3. Параллельный запуск (2 задачи)
            workManager.enqueue(Arrays.asList(workParallel1, workParallel2));

            // Получение результата последней последовательной задачи
            workManager.getWorkInfoByIdLiveData(work3.getId()).observe(this, workInfo -> {
                if (workInfo != null && workInfo.getState() == WorkInfo.State.SUCCEEDED) {
                    String result = workInfo.getOutputData().getString(MyWorker.KEY_WORK_OUTPUT);
                    tvWorkStatus.setText("Статус WorkManager: " + result);
                } else {
                    tvWorkStatus.setText("Статус WorkManager: " + workInfo.getState().name());
                }
            });
        });

        // --- ДОП ЗАДАНИЕ: API ---

        btnLoadImage.setOnClickListener(v -> loadImageFromApi());
    }

    private OneTimeWorkRequest createWork(String name) {
        Data inputData = new Data.Builder()
                .putString(MyWorker.KEY_WORK_INPUT, name)
                .build();

        return new OneTimeWorkRequest.Builder(MyWorker.class)
                .setInputData(inputData)
                .build();
    }

    private void loadImageFromApi() {
        new Thread(() -> {
            try {
                URL url = new URL("https://random.dog/woof.json");
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder result = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    result.append(line);
                }
                JSONObject jsonObject = new JSONObject(result.toString());
                String imageUrl = jsonObject.getString("url");

                runOnUiThread(() -> {
                    Glide.with(MainActivity.this)
                            .load(imageUrl)
                            .into(ivRandomDog);
                });

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Ошибка загрузки", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }
}
