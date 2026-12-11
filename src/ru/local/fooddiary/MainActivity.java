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
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

public final class MainActivity extends Activity {
    private static final int PAPER = 0xff0b0c2a;
    private static final int NAVY = 0xff070720;
    private static final int PANEL = 0xff1d1e39;
    private static final int BORDER = 0xff3a3b57;
    private static final int INK = 0xfffaf8ff;
    private static final int MUTED = 0xffc5c3d4;
    private static final int ACCENT = 0xffdd0f62;
    private static final int PINK_TEXT = 0xffff8cbb;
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

    private void saveEntries(LocalDate addedOn) {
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
        SharedPreferences.Editor editor = prefs.edit().putString("entries", array.toString());
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        Diary.Summary summary = Diary.summarize(entries, today, 0);
        DailyGoals goals = goals();
        if (!goals.achieved(summary)) editor.remove("evening_saved_on");
        else if (today.equals(addedOn) && goals.qualifiesOnSave(summary, today, now)) {
            editor.putString("evening_saved_on", today.toString());
        }
        editor.apply();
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

    private GradientDrawable panel(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setStroke(dp(1), BORDER);
        return shape;
    }

    private GradientDrawable buttonBackground(int fill) {
        int top = fill == ACCENT ? 0xffc71060 : 0xff30314f;
        int bottom = fill == ACCENT ? 0xffa00948 : fill;
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{top, bottom});
        shape.setStroke(dp(1), fill == ACCENT ? ACCENT : BORDER);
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
        view.setBackground(new RippleDrawable(ColorStateList.valueOf(0x30ffffff),
                buttonBackground(fill), null));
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
        card.setBackground(panel(fill));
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
        getWindow().setStatusBarColor(NAVY);
        getWindow().setNavigationBarColor(NAVY);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            }
            return insets;
        });
        content = column();
        content.setPadding(dp(12), dp(12), dp(12), dp(20));
        scroll.addView(content);
        setContentView(scroll);

        LinearLayout header = row();
        header.setBackgroundColor(NAVY);
        header.setPadding(dp(10), 0, 0, 0);
        TextView title = label("Дневник КБЖУ", 24, INK, true);
        android.text.SpannableString logo = new android.text.SpannableString("Дневник КБЖУ");
        logo.setSpan(new android.text.style.ForegroundColorSpan(PINK_TEXT), 8, logo.length(), 0);
        title.setText(logo);
        weight(header, title, 8);
        header.addView(action("Профиль", PANEL, INK, this::showProfile));
        content.addView(header);
        space(content, 16);

        LinearLayout tabs = row();
        String[] periods = {"День", "Неделя", "Месяц"};
        for (int i = 0; i < periods.length; i++) {
            final int choice = i;
            TextView tab = action(periods[i], period == i ? ACCENT : PANEL,
                    WHITE, () -> {
                        period = choice;
                        showDiary();
                    });
            tab.setSelected(period == i);
            weight(tabs, tab, i == 2 ? 0 : 2);
        }
        content.addView(tabs);
        space(content, 8);
        LinearLayout calendar = row();
        for (int direction : new int[]{-1, 0, 1}) {
            if (direction == 0) {
                TextView date = action(range(), PANEL, INK, () -> pickDate(day, picked -> {
                    day = picked;
                    showDiary();
                }));
                date.setContentDescription("Выбрать дату. " + range());
                weight(calendar, date, 0);
            } else {
                TextView arrow = action(direction < 0 ? "‹" : "›", PANEL, INK, () -> {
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
        content.addView(action("+ Добавить еду", ACCENT, WHITE, () -> showEntry(null)));
        space(content, 18);
        section(content, "ЗАПИСИ");
        LinearLayout list = column();
        list.setBackground(panel(PANEL));
        content.addView(list);
        if (summary.entries.isEmpty()) {
            card(list, PANEL).addView(label("За этот период записей пока нет.", 15, MUTED, false));
        }
        for (Diary.Entry entry : summary.entries) {
            if (list.getChildCount() != 0) divider(list);
            LinearLayout item = column();
            item.setPadding(dp(12), dp(12), dp(12), dp(12));
            if (list.getChildCount() % 4 == 2) item.setBackgroundColor(0xff171832);
            list.addView(item);
            LinearLayout itemTitle = row();
            weight(itemTitle, label(entry.name, 17, INK, true), 6);
            itemTitle.addView(label(number(entry.calories) + " ккал", 15, PINK_TEXT, true));
            item.addView(itemTitle);
            space(item, 4);
            String macros = "Б " + number(entry.protein) + " г   Ж " + number(entry.fat)
                    + " г   У " + number(entry.carbs) + " г";
            item.addView(label(period == 0 ? macros : entry.date.format(SHORT) + "  ·  " + macros,
                    14, MUTED, false));
            item.setOnClickListener(v -> showEntry(entry));
            item.setFocusable(true);
        }
    }

    private void showSummary(Diary.Summary summary) {
        DailyGoals goals = goals();
        DailyGoals.Illustration art = period == 0
                ? goals.illustration(summary, day, LocalDateTime.now(),
                        day.toString().equals(prefs.getString("evening_saved_on", "")))
                : DailyGoals.Illustration.NONE;
        section(content, "ПОТРЕБЛЕНИЕ");
        LinearLayout totals = column();
        totals.setBackground(panel(PANEL));
        content.addView(totals);
        showCalories(totals, summary, goals, art);
        divider(totals);
        LinearLayout macros = row();
        macros.setPadding(dp(12), dp(10), dp(12), dp(10));
        String[] names = {"Белки", "Жиры", "Углеводы"};
        double[] values = {summary.protein, summary.fat, summary.carbs};
        for (int i = 0; i < names.length; i++) {
            LinearLayout stat = column();
            stat.addView(label(names[i], 13, MUTED, false));
            stat.addView(label(number(values[i]) + " г", 17, WHITE, true));
            weight(macros, stat, i == 2 ? 0 : 4);
        }
        totals.addView(macros);
        space(content, 10);
        LinearLayout balance = card(content, PANEL);
        balance.addView(label("Баланс калорий", 15, PINK_TEXT, true));
        double expense = goals.expense;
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

    private DailyGoals goals() {
        return new DailyGoals(setting("expense"), setting("goal_deficit"),
                setting("goal_calories"), setting("goal_protein"));
    }

    private double setting(String key) {
        return Double.parseDouble(prefs.getString(key, "0"));
    }

    private void divider(LinearLayout parent) {
        View line = new View(this);
        line.setBackgroundColor(BORDER);
        parent.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
    }

    private void section(LinearLayout parent, String name) {
        LinearLayout strip = row();
        View accent = new View(this);
        accent.setBackgroundColor(ACCENT);
        strip.addView(accent, new LinearLayout.LayoutParams(dp(3), dp(18)));
        TextView heading = label(name, 16, INK, true);
        heading.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        heading.setPadding(dp(8), dp(6), 0, dp(6));
        strip.addView(heading);
        parent.addView(strip);
    }

    private void showCalories(LinearLayout totals, Diary.Summary summary, DailyGoals goals,
            DailyGoals.Illustration art) {
        FrameLayout hero = new FrameLayout(this);
        totals.addView(hero, new LinearLayout.LayoutParams(-1, -2));
        boolean illustrated = art != DailyGoals.Illustration.NONE;
        if (illustrated) {
            boolean surplus = art == DailyGoals.Illustration.SURPLUS;
            ImageView image = new ImageView(this);
            image.setImageResource(surplus ? R.drawable.surplus_illustration : R.drawable.evening_illustration);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            image.setImageAlpha(195);
            image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            hero.addView(image, new FrameLayout.LayoutParams(dp(surplus ? 120 : 150), -1,
                    Gravity.END | Gravity.CENTER_VERTICAL));
        }

        LinearLayout reading = column();
        reading.setGravity(Gravity.CENTER_VERTICAL);
        reading.setMinimumHeight(dp(illustrated ? 198 : 75));
        reading.setPadding(dp(12), dp(10), dp(12), dp(10));
        FrameLayout.LayoutParams readingLayout = new FrameLayout.LayoutParams(-1, -2);
        if (illustrated) readingLayout.setMarginEnd(dp(art == DailyGoals.Illustration.SURPLUS ? 111 : 139));
        hero.addView(reading, readingLayout);
        reading.addView(label(number(summary.calories) + " ккал", 30, WHITE, true));
        if (period == 0) {
            double norm = goals.calories > 0 ? goals.calories : goals.expense;
            if (norm > 0) {
                space(reading, 4);
                reading.addView(label("Норма " + number(norm) + " ккал", 14, MUTED, false));
            }
        }
        if (art == DailyGoals.Illustration.EVENING) {
            space(reading, 5);
            reading.addView(label("Цель выполнена", 14, PINK_TEXT, true));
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
        section(form, "ДНЕВНЫЕ ЦЕЛИ");
        EditText deficit = field(form, "Минимальный дефицит, ккал", prefs.getString("goal_deficit", ""), true);
        EditText calories = field(form, "Предел калорий, ккал", prefs.getString("goal_calories", ""), true);
        EditText protein = field(form, "Минимум белка, г", prefs.getString("goal_protein", ""), true);
        form.addView(label("Если цель по дефициту пустая, засчитывается любой дефицит. Предел калорий и белок необязательны. Для вечерней картинки достаточно одной выполненной цели.", 14, MUTED, false));
        space(form, 10);
        form.addView(label("Баланс — потребление минус расход. Для недель и месяцев учитываются дни с записями. Текущий расход применяется ко всем периодам.", 14, MUTED, false));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Профиль").setView(formScroll(form))
                .setNegativeButton("Отмена", null).setPositiveButton("Сохранить", null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            EditText[] fields = {mass, height, expense, deficit, calories, protein};
            String[] keys = {"mass", "height", "expense", "goal_deficit", "goal_calories", "goal_protein"};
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
            if (!goals().achieved(Diary.summarize(entries, LocalDate.now(), 0))) {
                prefs.edit().remove("evening_saved_on").apply();
            }
            dialog.dismiss();
            showDiary();
        });
    }

    private void showEntry(Diary.Entry entry) {
        LinearLayout form = form();
        LocalDate[] date = {entry == null ? day : entry.date};
        TextView dateButton = label(date[0].format(DATE), 15, INK, true);
        styleAction(dateButton, PANEL, () -> pickDate(date[0], picked -> {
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
            saveEntries(entry == null ? date[0] : null);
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
                                saveEntries(null);
                                dialog.dismiss();
                                showDiary();
                            }).show());
        }
    }
}
