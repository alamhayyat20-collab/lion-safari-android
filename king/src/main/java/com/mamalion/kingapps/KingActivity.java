package com.mamalion.kingapps;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONException;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static com.mamalion.kingapps.OperationStore.Branch;
import static com.mamalion.kingapps.OperationStore.Order;
import static com.mamalion.kingapps.OperationStore.Stage;

public final class KingActivity extends Activity {
    private static final int INK = 0xff183429;
    private static final int DEEP = 0xff102c24;
    private static final int GREEN = 0xff17644e;
    private static final int MOSS = 0xffe2ede4;
    private static final int BACK = 0xfff4f5ee;
    private static final int PAPER = 0xffffffff;
    private static final int QUIET = 0xff52665b;
    private static final int GOLD = 0xfff3d796;
    private static final String[] WATCH_PACKAGES = {
            "com.alamhayyat.safariwatch.mamalion",
            "com.alamhayyat.safariwatch.cctv",
            "com.alamhayyat.safariwatch"
    };

    private enum Page {
        DASHBOARD("Utama"), COUNTER("Kaunter"), WORKER("Pekerja"), CUSTOMER("Pelanggan");
        final String label;
        Page(String label) { this.label = label; }
    }

    private OperationStore store;
    private Page page = Page.DASHBOARD;
    private Branch branch = Branch.MAMA_LION;
    private String customerCode = "";
    private AlertDialog dialog;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        try {
            store = new OperationStore(getSharedPreferences("king-operations", MODE_PRIVATE));
        } catch (JSONException invalid) {
            notifyUser("Rekod pada peranti ini tidak dapat dibaca.");
        }
        if (saved != null) {
            branch = Branch.valueOf(saved.getString("branch", branch.name()));
            page = Page.valueOf(saved.getString("page", page.name()));
        }
        render();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("branch", branch.name());
        state.putString("page", page.name());
    }

    @Override
    protected void onDestroy() {
        if (dialog != null) {
            dialog.dismiss();
        }
        super.onDestroy();
    }

    private void render() {
        LinearLayout root = column();
        root.setBackgroundColor(DEEP);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            }
            return insets;
        });
        setContentView(root);
        root.requestApplyInsets();

        LinearLayout top = row();
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(18), dp(12), dp(18), dp(12));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.mama_lion_icon);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        top.addView(logo, new LinearLayout.LayoutParams(dp(40), dp(40)));
        TextView brand = text("King Apps", 23, PAPER, true);
        brand.setPadding(dp(11), 0, dp(8), 0);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(text("Ujian setempat", 12, GOLD, true));
        root.addView(top);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BACK);
        LinearLayout content = column();
        content.setPadding(dp(16), dp(16), dp(16), dp(18));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        if (store == null) {
            content.addView(text("Rekod operasi tidak dapat dibaca.", 18, INK, true));
            return;
        }

        LinearLayout branches = row();
        for (Branch site : Branch.values()) {
            addButton(branches, site.label, site == branch, () -> {
                branch = site;
                customerCode = "";
                render();
            });
        }
        content.addView(branches, new LinearLayout.LayoutParams(-1, -2));

        switch (page) {
            case DASHBOARD -> dashboard(content);
            case COUNTER -> counter(content);
            case WORKER -> worker(content);
            case CUSTOMER -> customer(content);
        }

        LinearLayout nav = row();
        nav.setPadding(dp(8), dp(6), dp(8), dp(6));
        for (Page view : Page.values()) {
            Button button = button(view.label, view == page ? GOLD : DEEP, view == page ? DEEP : PAPER, () -> {
                page = view;
                customerCode = "";
                render();
            });
            button.setTextSize(12);
            button.setPadding(dp(2), 0, dp(2), 0);
            addWeighted(nav, button);
        }
        root.addView(nav);
    }

    private void dashboard(LinearLayout content) {
        heading(content, "Operasi cawangan");
        List<Order> orders = store.orders(branch);
        LinearLayout metrics = row();
        addMetric(metrics, "Menunggu", count(orders, Stage.WAITING));
        addMetric(metrics, "Dalam bay", count(orders, Stage.WASHING) + count(orders, Stage.DRYING));
        addMetric(metrics, "Sedia diambil", count(orders, Stage.READY));
        content.addView(metrics, new LinearLayout.LayoutParams(-1, -2));

        heading(content, "Status bay");
        for (int first = 1; first <= OperationStore.BAY_COUNT; first += 2) {
            LinearLayout bays = row();
            for (int bay = first; bay < first + 2; bay++) {
                int number = bay;
                Order active = orders.stream().filter(order -> order.bay() == number && order.stage().usesBay())
                        .findFirst().orElse(null);
                LinearLayout card = card();
                card.addView(text("Bay " + bay, 16, INK, true));
                card.addView(text(active == null ? "Kosong" : active.stage().label, 14, GREEN, true));
                if (active != null) {
                    card.addView(text(active.plate() + " · " + time(active.updatedAt()), 13, QUIET, false));
                }
                addWeighted(bays, card);
            }
            content.addView(bays);
        }

        heading(content, "Perlu tindakan");
        long tasks = store.tasks(branch).stream().filter(task -> !task.done()).count();
        content.addView(text(tasks + " tugasan belum selesai", 15, QUIET, false));
        content.addView(button("Buka tugasan pekerja", MOSS, INK, () -> {
            page = Page.WORKER;
            render();
        }));
        heading(content, "Rangkaian aplikasi");
        content.addView(button("Buka Safari Watch", GREEN, PAPER, this::openWatch));
    }

    private void counter(LinearLayout content) {
        heading(content, "Kaunter");
        content.addView(button("Daftar kenderaan", GREEN, PAPER, this::register));
        heading(content, "Giliran dan serahan");
        List<Order> orders = store.orders(branch);
        if (orders.isEmpty()) {
            content.addView(text("Belum ada kenderaan didaftarkan.", 15, QUIET, false));
        }
        for (Order order : orders) {
            LinearLayout card = orderCard(content, order, true);
            if (order.stage() == Stage.READY) {
                card.addView(button("Serah kenderaan", GREEN, PAPER, () -> advance(order, order.bay())));
            }
        }
    }

    private void worker(LinearLayout content) {
        heading(content, "Pekerja");
        List<Order> queue = store.orders(branch).stream()
                .filter(order -> order.stage() == Stage.WAITING || order.stage().usesBay()).collect(java.util.stream.Collectors.toList());
        if (queue.isEmpty()) {
            content.addView(text("Tiada kenderaan menunggu kerja.", 15, QUIET, false));
        }
        for (Order order : queue) {
            LinearLayout card = orderCard(content, order, false);
            switch (order.stage()) {
                case WAITING -> card.addView(button("Pilih bay dan mula cuci", GREEN, PAPER, () -> pickBay(order)));
                case WASHING -> card.addView(button("Mula pengeringan", GREEN, PAPER, () -> advance(order, order.bay())));
                case DRYING -> card.addView(button("Tanda siap", GREEN, PAPER, () -> advance(order, order.bay())));
                default -> { }
            }
        }

        heading(content, "Tugasan syif");
        content.addView(button("Tambah tugasan", MOSS, INK, this::newTask));
        for (OperationStore.Task task : store.tasks(branch)) {
            LinearLayout card = card();
            card.addView(text(task.title(), 16, INK, true));
            card.addView(text(task.assignee() + (task.done() ? " · Selesai" : " · Belum selesai"), 14, QUIET, false));
            if (!task.done()) {
                card.addView(button("Tanda selesai", MOSS, INK, () ->
                        mutate(() -> store.completeTask(branch, task.id()))));
            }
            content.addView(card);
        }
    }

    private void customer(LinearLayout content) {
        heading(content, "Semak status kenderaan");
        content.addView(text("Masukkan kod daripada kaunter. Semakan ujian hanya pada peranti ini.", 15, QUIET, false));
        EditText code = field("Kod tempahan", 8, InputType.TYPE_CLASS_TEXT);
        code.setText(customerCode);
        content.addView(code);
        content.addView(button("Semak status", GREEN, PAPER, () -> {
            customerCode = value(code).toLowerCase(Locale.ROOT);
            if (customerCode.length() != 8) {
                code.setError("Isi kod lapan aksara.");
                return;
            }
            render();
        }));

        if (!customerCode.isEmpty()) {
            Order found = store.orders(branch).stream().filter(order -> order.code().equals(customerCode))
                    .findFirst().orElse(null);
            LinearLayout result = card();
            if (found == null) {
                result.addView(text("Kod tidak ditemui untuk " + branch.label + ".", 16, INK, true));
            } else {
                result.addView(text(found.stage().label, 19, GREEN, true));
                result.addView(text(found.service() + " · Dikemas kini " + time(found.updatedAt()), 14, QUIET, false));
            }
            content.addView(result);
        }
    }

    private void openWatch() {
        for (String packageName : WATCH_PACKAGES) {
            Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
            if (launch != null) {
                try {
                    startActivity(launch);
                    return;
                } catch (ActivityNotFoundException | SecurityException unavailable) {
                    // Try another compatible installation.
                }
            }
        }
        new AlertDialog.Builder(this).setTitle("Safari Watch")
                .setMessage("Pasang Safari Watch pada peranti ini untuk membuka paparan kamera.")
                .setPositiveButton("Tutup", null).show();
    }

    private void register() {
        EditText plate = field("Nombor plat", 24, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        EditText service = field("Nama servis", 80, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        form("Daftar kenderaan", plate, service, () -> {
            String normalized = value(plate).replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
            String code = store.register(branch, normalized, value(service));
            new AlertDialog.Builder(this).setTitle("Kenderaan didaftarkan")
                    .setMessage("Kod semakan pelanggan\n" + code.toUpperCase(Locale.ROOT))
                    .setPositiveButton("Tutup", null).show();
        });
    }

    private void newTask() {
        EditText task = field("Tugasan", 120, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        EditText assignee = field("Nama staf", 60, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        form("Tambah tugasan syif", task, assignee, () -> store.addTask(branch, value(task), value(assignee)));
    }

    private void pickBay(Order order) {
        List<Integer> bays = store.availableBays(branch);
        if (bays.isEmpty()) {
            notifyUser("Semua bay sedang digunakan.");
            return;
        }
        String[] labels = bays.stream().map(bay -> "Bay " + bay).toArray(String[]::new);
        new AlertDialog.Builder(this).setTitle("Pilih bay")
                .setItems(labels, (selection, index) -> advance(order, bays.get(index)))
                .setNegativeButton("Batal", null).show();
    }

    private void advance(Order order, int bay) {
        mutate(() -> store.advance(branch, order.code(), order.stage(), bay));
    }

    private interface Change {
        void run() throws JSONException;
    }

    private void mutate(Change change) {
        try {
            change.run();
            render();
        } catch (IllegalArgumentException | IllegalStateException failure) {
            notifyUser(failure.getMessage());
        } catch (JSONException failure) {
            notifyUser("Rekod tidak dapat dikemas kini.");
        }
    }

    private void form(String title, EditText first, EditText second, Change change) {
        LinearLayout fields = column();
        fields.setPadding(dp(20), dp(6), dp(20), 0);
        fields.addView(first);
        fields.addView(second);
        dialog = new AlertDialog.Builder(this).setTitle(title).setView(fields)
                .setNegativeButton("Batal", null).setPositiveButton("Simpan", null).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            try {
                change.run();
                dialog.dismiss();
                render();
            } catch (IllegalArgumentException | IllegalStateException failure) {
                notifyUser(failure.getMessage());
            } catch (JSONException failure) {
                notifyUser("Rekod tidak dapat disimpan.");
            }
        });
    }

    private LinearLayout orderCard(LinearLayout content, Order order, boolean showCode) {
        LinearLayout panel = card();
        panel.addView(text(order.plate(), 18, INK, true));
        String bay = order.stage().usesBay() ? " · Bay " + order.bay() : "";
        panel.addView(text(order.stage().label + bay + " · " + time(order.updatedAt()), 14, GREEN, true));
        panel.addView(text(order.service() + (showCode ? " · Kod " + order.code().toUpperCase(Locale.ROOT) : ""),
                14, QUIET, false));
        content.addView(panel);
        return panel;
    }

    private void addMetric(LinearLayout row, String label, long count) {
        LinearLayout panel = card();
        panel.addView(text(Long.toString(count), 27, GREEN, true));
        panel.addView(text(label, 12, QUIET, false));
        addWeighted(row, panel);
    }

    private long count(List<Order> orders, Stage stage) {
        return orders.stream().filter(order -> order.stage() == stage).count();
    }

    private String time(long millis) {
        return DateFormat.getTimeInstance(DateFormat.SHORT, Locale.forLanguageTag("ms-MY")).format(new Date(millis));
    }

    private void heading(LinearLayout parent, String label) {
        TextView heading = text(label, 21, INK, true);
        heading.setPadding(0, dp(15), 0, dp(7));
        parent.addView(heading);
    }

    private LinearLayout card() {
        LinearLayout card = column();
        card.setBackground(background(PAPER, 14));
        card.setPadding(dp(11), dp(10), dp(11), dp(10));
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.bottomMargin = dp(7);
        card.setLayoutParams(size);
        return card;
    }

    private void addButton(LinearLayout row, String label, boolean selected, Runnable action) {
        addWeighted(row, button(label, selected ? GREEN : MOSS, selected ? PAPER : INK, action));
    }

    private void addWeighted(LinearLayout row, View view) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
        params.setMargins(dp(3), dp(3), dp(3), dp(4));
        row.addView(view, params);
    }

    private LinearLayout column() {
        LinearLayout result = new LinearLayout(this);
        result.setOrientation(LinearLayout.VERTICAL);
        return result;
    }

    private LinearLayout row() {
        return new LinearLayout(this);
    }

    private Button button(String title, int fill, int color, Runnable action) {
        Button view = new Button(this);
        view.setText(title);
        view.setAllCaps(false);
        view.setTextColor(color);
        view.setMinHeight(dp(48));
        view.setMinimumHeight(dp(48));
        view.setBackground(new android.graphics.drawable.RippleDrawable(
                ColorStateList.valueOf(0x24000000), background(fill, 11), background(PAPER, 11)));
        view.setOnClickListener(ignored -> action.run());
        return view;
    }

    private EditText field(String hint, int maxLength, int type) {
        EditText view = new EditText(this);
        view.setHint(hint);
        view.setInputType(type);
        view.setSingleLine();
        view.setFilters(new InputFilter[] {new InputFilter.LengthFilter(maxLength)});
        return view;
    }

    private String value(EditText input) {
        return input.getText().toString().trim();
    }

    private void notifyUser(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private TextView text(String label, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(label);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return view;
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable value = new GradientDrawable();
        value.setColor(color);
        value.setCornerRadius(dp(radius));
        return value;
    }

    private int dp(int size) {
        return Math.round(size * getResources().getDisplayMetrics().density);
    }
}
