package ru.local.fooddiary;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int PAPER = Color.rgb(246, 247, 241);
    private static final int INK = Color.rgb(26, 48, 41);
    private static final int MUTED = Color.rgb(81, 103, 93);
    private static final int GREEN = Color.rgb(36, 87, 70);
    private static final int PALE = Color.rgb(231, 240, 218);
    private static final int WHITE = Color.WHITE;
    private static final Locale RU = new Locale("ru", "RU");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM uuuu", RU);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("LLLL uuuu", RU);
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("d MMM", RU);

    private final ArrayList<Diary.Entry> entries = new ArrayList<>();
    private SharedPreferences prefs;
    private LocalDate day = LocalDate.now();
    private int period;
    private LinearLayout content;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("diary", MODE_PRIVATE);
        if (state != null) {
            day = LocalDate.parse(state.getString("day"));
            period = state.getInt("period");
        }
        loadEntries();
        showDiary();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("day", day.toString());
        state.putInt("period", period);
    }

    private void loadEntries() {
        try {
            JSONArray array = new JSONArray(prefs.getString("entries", "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                entries.add(new Diary.Entry(LocalDate.parse(item.getString("date")),
                        item.getString("name"), item.getDouble("calories"), item.getDouble("protein"),
                        item.getDouble("fat"), item.getDouble("carbs")));
            }
        } catch (JSONException | java.time.DateTimeException error) {
            Toast.makeText(this, "Не удалось прочитать все записи", Toast.LENGTH_LONG).show();
        }
    }

    private void saveEntries() {
        JSONArray array = new JSONArray();
        try {
            for (Diary.Entry entry : entries) {
                JSONObject item = new JSONObject();
                item.put("date", entry.date.toString());
                item.put("name", entry.name);
                item.put("calories", entry.calories);
                item.put("protein", entry.protein);
                item.put("fat", entry.fat);
                item.put("carbs", entry.carbs);
                array.put(item);
            }
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
        prefs.edit().putString("entries", array.toString()).apply();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(this);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        return shape;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return view;
    }

    private TextView action(String value, int fill, int color, Runnable listener) {
        TextView view = label(value, 15, color, true);
        styleAction(view, fill, listener);
        return view;
    }

    private void styleAction(TextView view, int fill, Runnable listener) {
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(dp(48));
        view.setPadding(dp(10), dp(6), dp(10), dp(6));
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x27000000),
                background(fill, 14), null));
        view.setOnClickListener(v -> listener.run());
        view.setFocusable(true);
        view.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host,
                    android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName("android.widget.Button");
            }
        });
    }

    private void weight(LinearLayout row, View view, int margin) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
        params.rightMargin = dp(margin);
        row.addView(view, params);
    }

    private void space(LinearLayout parent, int size) {
        parent.addView(new View(this), new LinearLayout.LayoutParams(1, dp(size)));
    }

    private LinearLayout card(LinearLayout parent, int fill) {
        LinearLayout card = column();
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(background(fill, 20));
        parent.addView(card, new LinearLayout.LayoutParams(-1, -2));
        return card;
    }

    private static String number(double value) {
        NumberFormat format = NumberFormat.getNumberInstance(RU);
        format.setMaximumFractionDigits(2);
        return format.format(value);
    }

    private static String inputNumber(double value) {
        return java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    private String range() {
        LocalDate start = Diary.start(day, period);
        if (period == 0) return day.format(DATE);
        if (period == 2) {
            String title = start.format(MONTH);
            return title.substring(0, 1).toUpperCase(RU) + title.substring(1);
        }
        return start.format(SHORT) + " – " + start.plusDays(6).format(SHORT) + " " + start.plusDays(6).getYear();
    }

    private void showDiary() {
        Diary.Summary summary = Diary.summarize(entries, day, period);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(PAPER);
        scroll.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().setStatusBarColor(PAPER);
        getWindow().setNavigationBarColor(PAPER);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            }
            return insets;
        });
        content = column();
        content.setPadding(dp(18), dp(14), dp(18), dp(22));
        scroll.addView(content);
        setContentView(scroll);

        LinearLayout header = row();
        weight(header, label("Дневник КБЖУ", 26, INK, true), 8);
        header.addView(action("Профиль", WHITE, GREEN, this::showProfile));
        content.addView(header);
        space(content, 16);

        LinearLayout tabs = row();
        String[] periods = {"День", "Неделя", "Месяц"};
        for (int i = 0; i < periods.length; i++) {
            final int choice = i;
            TextView tab = action(periods[i], period == i ? GREEN : WHITE,
                    period == i ? WHITE : GREEN, () -> {
                        period = choice;
                        showDiary();
                    });
            tab.setSelected(period == i);
            weight(tabs, tab, i == 2 ? 0 : 6);
        }
        content.addView(tabs);
        space(content, 8);
        LinearLayout calendar = row();
        for (int direction : new int[]{-1, 0, 1}) {
            if (direction == 0) {
                TextView date = action(range(), PAPER, INK, () -> pickDate(day, picked -> {
                    day = picked;
                    showDiary();
                }));
                date.setContentDescription("Выбрать дату. " + range());
                weight(calendar, date, 0);
            } else {
                TextView arrow = action(direction < 0 ? "‹" : "›", WHITE, GREEN, () -> {
                    day = Diary.shift(day, period, direction);
                    showDiary();
                });
                arrow.setTextSize(25);
                arrow.setContentDescription(direction < 0 ? "Предыдущий период" : "Следующий период");
                calendar.addView(arrow, new LinearLayout.LayoutParams(dp(48), -2));
            }
        }
        content.addView(calendar);
        space(content, 12);
        showSummary(summary);
        space(content, 14);
        content.addView(action("+ Добавить еду", GREEN, WHITE, () -> showEntry(null)));
        space(content, 18);
        content.addView(label("Записи", 21, INK, true));
        space(content, 8);
        if (summary.entries.isEmpty()) {
            card(content, WHITE).addView(label("За этот период записей пока нет.", 15, MUTED, false));
        }
        for (Diary.Entry entry : summary.entries) {
            LinearLayout item = card(content, WHITE);
            LinearLayout title = row();
            weight(title, label(entry.name, 17, INK, true), 6);
            title.addView(label(number(entry.calories) + " ккал", 15, GREEN, true));
            item.addView(title);
            space(item, 4);
            String macros = "Б " + number(entry.protein) + " г   Ж " + number(entry.fat)
                    + " г   У " + number(entry.carbs) + " г";
            item.addView(label(period == 0 ? macros : entry.date.format(SHORT) + "  ·  " + macros,
                    14, MUTED, false));
            item.setOnClickListener(v -> showEntry(entry));
            item.setFocusable(true);
            space(content, 8);
        }
    }

    private void showSummary(Diary.Summary summary) {
        LinearLayout totals = card(content, GREEN);
        totals.addView(label("Потребление", 15, PALE, true));
        totals.addView(label(number(summary.calories) + " ккал", 36, WHITE, true));
        space(totals, 8);
        LinearLayout macros = row();
        String[] names = {"Белки", "Жиры", "Углеводы"};
        double[] values = {summary.protein, summary.fat, summary.carbs};
        for (int i = 0; i < names.length; i++) {
            LinearLayout stat = column();
            stat.addView(label(names[i], 13, PALE, false));
            stat.addView(label(number(values[i]) + " г", 17, WHITE, true));
            weight(macros, stat, i == 2 ? 0 : 4);
        }
        totals.addView(macros);
        space(content, 10);
        LinearLayout balance = card(content, PALE);
        balance.addView(label("Баланс калорий", 15, GREEN, true));
        double expense = Double.parseDouble(prefs.getString("expense", "0"));
        if (expense <= 0) {
            balance.addView(label("Укажите суточный расход в профиле.", 15, INK, false));
        } else if (summary.loggedDays == 0) {
            balance.addView(label("Добавьте еду, чтобы увидеть баланс.", 15, INK, false));
            balance.addView(label("Расход " + number(expense) + " ккал/день", 14, MUTED, false));
        } else {
            double difference = summary.balance(expense);
            if (Math.abs(difference) < 0.005) difference = 0;
            String value = difference == 0 ? "Равновесие" :
                    (difference < 0 ? "Дефицит " : "Профицит ") + number(Math.abs(difference)) + " ккал";
            balance.addView(label(value, 23, INK, true));
            balance.addView(label("Расход " + number(expense) + " ккал/день  ×  " + summary.loggedDays
                    + (period == 0 ? "" : " · учтены дни с записями"), 14, MUTED, false));
        }
    }

    private void pickDate(LocalDate value, java.util.function.Consumer<LocalDate> selected) {
        new DatePickerDialog(this, (picker, year, month, date) ->
                selected.accept(LocalDate.of(year, month + 1, date)),
                value.getYear(), value.getMonthValue() - 1, value.getDayOfMonth()).show();
    }

    private LinearLayout form() {
        LinearLayout layout = column();
        layout.setPadding(dp(22), dp(8), dp(22), dp(8));
        return layout;
    }

    private ScrollView formScroll(LinearLayout form) {
        ScrollView scroll = new ScrollView(this);
        scroll.addView(form);
        return scroll;
    }

    private EditText field(LinearLayout form, String title, String value, boolean numeric) {
        TextView caption = label(title, 14, MUTED, true);
        form.addView(caption);
        EditText input = new EditText(this);
        input.setId(View.generateViewId());
        caption.setLabelFor(input.getId());
        input.setSingleLine(true);
        input.setTextColor(INK);
        input.setTextSize(16);
        input.setInputType(numeric ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (numeric) {
            input.setKeyListener(android.text.method.DigitsKeyListener.getInstance("0123456789,."));
            input.setRawInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        }
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(numeric ? 12 : 100)});
        input.setText(value);
        form.addView(input);
        space(form, 6);
        return input;
    }

    private double read(EditText input, boolean positive) {
        try {
            double value = Double.parseDouble(input.getText().toString().trim().replace(',', '.'));
            if (Double.isFinite(value) && (positive ? value > 0 : value >= 0)) return value;
        } catch (NumberFormatException ignored) {
            // Show validation beside the field.
        }
        input.setError(positive ? "Введите число больше нуля" : "Введите число от нуля");
        return Double.NaN;
    }

    private void showProfile() {
        LinearLayout form = form();
        EditText mass = field(form, "Масса тела, кг", prefs.getString("mass", ""), true);
        EditText height = field(form, "Рост, см", prefs.getString("height", ""), true);
        EditText expense = field(form, "Примерный суточный расход, ккал", prefs.getString("expense", ""), true);
        form.addView(label("Баланс — потребление минус расход. Для недель и месяцев учитываются дни с записями. Текущий расход применяется ко всем периодам.", 14, MUTED, false));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Профиль").setView(formScroll(form))
                .setNegativeButton("Отмена", null).setPositiveButton("Сохранить", null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            EditText[] fields = {mass, height, expense};
            String[] keys = {"mass", "height", "expense"};
            SharedPreferences.Editor editor = prefs.edit();
            for (int i = 0; i < fields.length; i++) {
                if (fields[i].length() == 0) {
                    editor.remove(keys[i]);
                    continue;
                }
                double value = read(fields[i], true);
                if (Double.isNaN(value)) return;
                editor.putString(keys[i], inputNumber(value));
            }
            editor.apply();
            dialog.dismiss();
            showDiary();
        });
    }

    private void showEntry(Diary.Entry entry) {
        LinearLayout form = form();
        LocalDate[] date = {entry == null ? day : entry.date};
        TextView dateButton = label(date[0].format(DATE), 15, GREEN, true);
        styleAction(dateButton, PALE, () -> pickDate(date[0], picked -> {
            date[0] = picked;
            dateButton.setText(picked.format(DATE));
        }));
        form.addView(dateButton);
        space(form, 8);
        EditText name = field(form, "Название блюда или продукта", entry == null ? "" : entry.name, false);
        form.addView(label("Укажите КБЖУ за съеденную порцию.", 14, MUTED, false));
        space(form, 8);
        EditText calories = field(form, "Калории, ккал", entry == null ? "" : inputNumber(entry.calories), true);
        EditText protein = field(form, "Белки, г", entry == null ? "" : inputNumber(entry.protein), true);
        EditText fat = field(form, "Жиры, г", entry == null ? "" : inputNumber(entry.fat), true);
        EditText carbs = field(form, "Углеводы, г", entry == null ? "" : inputNumber(entry.carbs), true);
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(entry == null ? "Добавить еду" : "Изменить запись")
                .setView(formScroll(form)).setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", null);
        if (entry != null) builder.setNeutralButton("Удалить", null);
        AlertDialog dialog = builder.create();
        dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                | android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = name.getText().toString().trim();
            if (title.isEmpty()) {
                name.setError("Введите название");
                return;
            }
            double kcal = read(calories, false);
            double p = read(protein, false);
            double f = read(fat, false);
            double c = read(carbs, false);
            if (Double.isNaN(kcal + p + f + c)) return;
            Diary.Entry updated = new Diary.Entry(date[0], title, kcal, p, f, c);
            if (entry == null) entries.add(0, updated);
            else entries.set(entries.indexOf(entry), updated);
            saveEntries();
            day = date[0];
            dialog.dismiss();
            showDiary();
        });
        if (entry != null) {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v ->
                    new AlertDialog.Builder(this).setTitle("Удалить запись?")
                            .setMessage(entry.name).setNegativeButton("Отмена", null)
                            .setPositiveButton("Удалить", (confirm, which) -> {
                                entries.remove(entry);
                                saveEntries();
                                dialog.dismiss();
                                showDiary();
                            }).show());
        }
    }
}
