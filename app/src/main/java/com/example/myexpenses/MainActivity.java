package com.example.myexpenses;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.myexpenses.databinding.ActivityMainBinding;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private CategoryDao categoryDao;
    private CategoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        categoryDao = ExpenseDatabase.getInstance(this).categoryDao();

        adapter = new CategoryAdapter(new CategoryAdapter.OnCategoryListener() {
            @Override
            public void onClick(CategoryTotal item) {
                Intent intent = new Intent(MainActivity.this, ExpensesActivity.class);
                intent.putExtra(ExpensesActivity.EXTRA_CATEGORY_ID, item.id);
                intent.putExtra(ExpensesActivity.EXTRA_CATEGORY_NAME, item.name);
                intent.putExtra(ExpensesActivity.EXTRA_CATEGORY_BUDGET, item.budget);
                startActivity(intent);
            }

            @Override
            public void onLongClick(CategoryTotal item) {
                confirmDeleteCategory(item);
            }
        });

        binding.rvCategories.setLayoutManager(new LinearLayoutManager(this));
        binding.rvCategories.setAdapter(adapter);

        categoryDao.getCategoriesWithTotal().observe(this, new Observer<List<CategoryTotal>>() {
            @Override
            public void onChanged(List<CategoryTotal> list) {
                showCategories(list);
            }
        });

        binding.btnAddCategory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addCategory();
            }
        });
    }

    private void showCategories(List<CategoryTotal> list) {
        adapter.setCategories(list);

        int count = 0;
        if (list != null) {
            count = list.size();
        }

        binding.tvCategoriesHeader.setText("التصنيفات (" + count + ")");

        if (count == 0) {
            binding.layoutEmptyCategories.setVisibility(View.VISIBLE);
            binding.rvCategories.setVisibility(View.GONE);
        } else {
            binding.layoutEmptyCategories.setVisibility(View.GONE);
            binding.rvCategories.setVisibility(View.VISIBLE);
        }

        double grandTotal = 0;
        if (list != null) {
            for (CategoryTotal item : list) {
                grandTotal += item.total;
            }
        }
        binding.tvToolbarTotal.setText("Total: " + formatNumber(grandTotal));
    }

    private void addCategory() {
        binding.etCategoryName.setError(null);
        binding.etCategoryBudget.setError(null);

        String name = binding.etCategoryName.getText().toString().trim();
        String budgetText = binding.etCategoryBudget.getText().toString().trim();

        if (name.isEmpty()) {
            binding.etCategoryName.setError("أدخل اسم التصنيف");
            return;
        }
        if (budgetText.isEmpty()) {
            binding.etCategoryBudget.setError("أدخل الميزانية");
            return;
        }

        double budget;
        try {
            budget = Double.parseDouble(budgetText);
        } catch (NumberFormatException e) {
            binding.etCategoryBudget.setError("رقم غير صالح");
            return;
        }

        if (budget <= 0) {
            binding.etCategoryBudget.setError("أكبر من صفر");
            return;
        }

        final Category newCategory = new Category(name, budget);
        ExpenseDatabase.IO.execute(new Runnable() {
            @Override
            public void run() {
                categoryDao.insert(newCategory);
            }
        });

        binding.etCategoryName.setText("");
        binding.etCategoryBudget.setText("");
        Toast.makeText(this, "تمت إضافة التصنيف " + name, Toast.LENGTH_SHORT).show();
    }

    private void confirmDeleteCategory(final CategoryTotal item) {
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("حذف التصنيف " + item.name + "؟")
                .setMessage("سيؤدي حذف هذا التصنيف إلى حذف جميع مصاريفه المرتبطة به أيضاً. هل تريد المتابعة؟")
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حذف", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        final Category category = new Category(item.name, item.budget);
                        category.id = item.id;
                        ExpenseDatabase.IO.execute(new Runnable() {
                            @Override
                            public void run() {
                                categoryDao.delete(category);
                            }
                        });
                        Toast.makeText(MainActivity.this, "تم حذف التصنيف ومصاريفه", Toast.LENGTH_SHORT).show();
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