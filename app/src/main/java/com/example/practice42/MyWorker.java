package com.example.practice42;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class MyWorker extends Worker {
    public static final String KEY_WORK_INPUT = "key_input";
    public static final String KEY_WORK_OUTPUT = "key_output";

    public MyWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        String inputData = getInputData().getString(KEY_WORK_INPUT);
        Log.d("MyWorker", "Задача запущена: " + inputData);

        try {
            // Имитация долгой операции
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            e.printStackTrace();
            return Result.failure();
        }

        Data outputData = new Data.Builder()
                .putString(KEY_WORK_OUTPUT, "Результат для " + inputData)
                .build();

        Log.d("MyWorker", "Задача завершена: " + inputData);
        return Result.success(outputData);
    }
}
