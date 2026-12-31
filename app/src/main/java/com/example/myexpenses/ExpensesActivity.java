package com.example.myexpenses;

import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.myexpenses.databinding.ActivityExpensesBinding;

import java.util.List;

public class ExpensesActivity extends AppCompatActivity {

    public static final String EXTRA_CATEGORY_ID = "category_id";
    public static final String EXTRA_CATEGORY_NAME = "category_name";
    public static final String EXTRA_CATEGORY_BUDGET = "category_budget";

    private ActivityExpensesBinding binding;
    private int categoryId;
    private String categoryName;
    private double categoryBudget;

    private ExpenseDao expenseDao;
    private ExpenseAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityExpensesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        categoryId = getIntent().getIntExtra(EXTRA_CATEGORY_ID, -1);
        categoryName = getIntent().getStringExtra(EXTRA_CATEGORY_NAME);
        categoryBudget = getIntent().getDoubleExtra(EXTRA_CATEGORY_BUDGET, 0);

        if (categoryId == -1) {
            finish();
            return;
        }

        expenseDao = ExpenseDatabase.getInstance(this).expenseDao();

        if (categoryName != null) {
            binding.toolbarExpenses.setTitle(categoryName);
        } else {
            binding.toolbarExpenses.setTitle("المصاريف");
        }

        binding.toolbarExpenses.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        adapter = new ExpenseAdapter(new ExpenseAdapter.OnExpenseLongClickListener() {
            @Override
            public void onLongClick(Expense item) {
                confirmDeleteExpense(item);
            }
        });

        binding.rvExpenses.setLayoutManager(new LinearLayoutManager(this));
        binding.rvExpenses.setAdapter(adapter);

        expenseDao.getByCategory(categoryId).observe(this, new Observer<List<Expense>>() {
            @Override
            public void onChanged(List<Expense> list) {
                showExpenses(list);
            }
        });

        binding.btnAddExpense.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addExpense();
            }
        });
    }

    private void showExpenses(List<Expense> list) {
        adapter.setExpenses(list);

        int count = 0;
        if (list != null) {
            count = list.size();
        }

        binding.tvExpensesHeader.setText("المصاريف (" + count + ")");

        if (count == 0) {
            binding.layoutEmptyExpenses.setVisibility(View.VISIBLE);
            binding.rvExpenses.setVisibility(View.GONE);
        } else {
            binding.layoutEmptyExpenses.setVisibility(View.GONE);
            binding.rvExpenses.setVisibility(View.VISIBLE);
        }

        double spent = 0;
        if (list != null) {
            for (Expense e : list) {
                spent += e.amount;
            }
        }
        updateBudgetSummary(spent);
    }

    private void updateBudgetSummary(double spent) {
        binding.tvCategorySpentRatio.setText(formatNumber(spent) + " / " + formatNumber(categoryBudget));

        double ratio = 0;
        if (categoryBudget > 0) {
            ratio = spent / categoryBudget;
        }

        int percent = (int) Math.min(100, Math.round(ratio * 100));
        binding.progressCategoryDetail.setProgress(percent);

        if (spent > categoryBudget) {
            int errorColor = ContextCompat.getColor(this, R.color.red);
            binding.tvCategorySpentRatio.setTextColor(errorColor);
            binding.tvCategoryBudgetState.setTextColor(errorColor);
            binding.progressCategoryDetail.setProgressTintList(ColorStateList.valueOf(errorColor));
            binding.tvCategoryBudgetState.setText("تجاوزت الميزانية بـ " + formatNumber(spent - categoryBudget));
        } else if (ratio >= 0.80) {
            int warningColor = ContextCompat.getColor(this, R.color.orange);
            binding.tvCategorySpentRatio.setTextColor(warningColor);
            binding.tvCategoryBudgetState.setTextColor(warningColor);
            binding.progressCategoryDetail.setProgressTintList(ColorStateList.valueOf(warningColor));
            binding.tvCategoryBudgetState.setText("اقتربت من الحد • متبقي " + formatNumber(categoryBudget - spent));
        } else if (spent == 0) {
            binding.tvCategorySpentRatio.setTextColor(ContextCompat.getColor(this, R.color.navy));
            binding.tvCategoryBudgetState.setTextColor(ContextCompat.getColor(this, R.color.gray));
            binding.progressCategoryDetail.setProgressTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.primary)));
            binding.tvCategoryBudgetState.setText("لا مصاريف بعد");
        } else {
            int successColor = ContextCompat.getColor(this, R.color.green);
            binding.tvCategorySpentRatio.setTextColor(ContextCompat.getColor(this, R.color.navy));
            binding.tvCategoryBudgetState.setTextColor(successColor);
            binding.progressCategoryDetail.setProgressTintList(ColorStateList.valueOf(successColor));
            binding.tvCategoryBudgetState.setText("متبقي " + formatNumber(categoryBudget - spent));
        }
    }

    private void addExpense() {
        binding.etExpenseTitle.setError(null);
        binding.etExpenseAmount.setError(null);

        String title = binding.etExpenseTitle.getText().toString().trim();
        String amountText = binding.etExpenseAmount.getText().toString().trim();

        if (title.isEmpty()) {
            binding.etExpenseTitle.setError("أدخل وصف المصروف");
            return;
        }
        if (amountText.isEmpty()) {
            binding.etExpenseAmount.setError("أدخل المبلغ");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            binding.etExpenseAmount.setError("رقم غير صالح");
            return;
        }

        if (amount <= 0) {
            binding.etExpenseAmount.setError("أكبر من صفر");
            return;
        }

        final Expense expense = new Expense(categoryId, title, amount, System.currentTimeMillis());
        ExpenseDatabase.IO.execute(new Runnable() {
            @Override
            public void run() {
                expenseDao.insert(expense);
            }
        });

        binding.etExpenseTitle.setText("");
        binding.etExpenseAmount.setText("");
        Toast.makeText(this, "تمت إضافة المصروف", Toast.LENGTH_SHORT).show();
    }

    private void confirmDeleteExpense(final Expense item) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("حذف المصروف؟")
                .setMessage("هل أنت متأكد من حذف «" + item.title + "» بقيمة " + formatNumber(item.amount) + "؟")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        ExpenseDatabase.IO.execute(new Runnable() {
                            @Override
                            public void run() {
                                expenseDao.delete(item);
                            }
                        });
                        Toast.makeText(ExpensesActivity.this, "تم حذف المصروف", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(ContextCompat.getColor(this, R.color.red));
    }

    private String formatNumber(double value) {
        double rounded = Math.round(value * 100.0) / 100.0;
        if (rounded == (long) rounded) {
            return String.valueOf((long) rounded);
        }
        return String.valueOf(rounded);
    }
}