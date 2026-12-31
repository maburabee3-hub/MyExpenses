package com.example.myexpenses;


import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


@Database(entities = {Category.class, Expense.class}, version = 1, exportSchema = false)
public abstract class ExpenseDatabase extends RoomDatabase {

    public abstract CategoryDao categoryDao();
    public abstract ExpenseDao expenseDao();

    public static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static volatile ExpenseDatabase instance;

    public static ExpenseDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (ExpenseDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            ExpenseDatabase.class,
                            "expenses.db"
                    ).build();
                }
            }
        }
        return instance;
    }
}
