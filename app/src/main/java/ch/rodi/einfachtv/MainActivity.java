package ch.rodi.einfachtv;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Einfach TV: ein schlichter Startbildschirm für Android TV / Google TV.
 * Grosse Kacheln, Favoriten zuerst, Uhr oben rechts, keine Werbung.
 */
public class MainActivity extends Activity {

    private static final String PREFS = "einfachtv";
    private static final String KEY_FAVS = "favoriten";
    private static final String SETTINGS_ID = "__einstellungen";
    private static final String[] DEFAULT_FAVS = {
            "com.netflix.ninja",
            "com.google.android.youtube.tv"
    };

    private static final int BG = 0xFF0E1116;
    private static final int CARD = 0xFF1C2230;
    private static final int CARD_FAV = 0xFF23304A;
    private static final int ACCENT = 0xFFFFFFFF;
    private static final int GREY = 0xFF9AA3B2;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Tile> tiles = new ArrayList<>();
    private GridView grid;
    private TextView clock;
    private TextView date;
    private TileAdapter adapter;
    private View lastSelected;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            handler.postDelayed(this, 15000);
        }
    };

    static class Tile {
        String id;
        String label;
        Drawable image;
        boolean isBanner;
        boolean favorite;
        Intent intent;
    }

    static class Holder {
        GradientDrawable bg;
        ImageView image;
        TextView label;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(56), dp(32), dp(56), dp(16));
        root.setClipChildren(false);

        // Kopfzeile: Titel links, Uhr rechts
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("Start");
        title.setTextColor(ACCENT);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 34);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout clockBox = new LinearLayout(this);
        clockBox.setOrientation(LinearLayout.VERTICAL);
        clockBox.setGravity(Gravity.END);
        clock = new TextView(this);
        clock.setTextColor(ACCENT);
        clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 40);
        clock.setGravity(Gravity.END);
        date = new TextView(this);
        date.setTextColor(GREY);
        date.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        date.setGravity(Gravity.END);
        clockBox.addView(clock);
        clockBox.addView(date);
        header.addView(clockBox);
        root.addView(header);

        TextView hint = new TextView(this);
        hint.setText("OK = öffnen   ·   OK lange drücken = Favorit an/aus");
        hint.setTextColor(GREY);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        hint.setPadding(0, dp(8), 0, dp(20));
        root.addView(hint);

        grid = new GridView(this);
        grid.setNumColumns(4);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setHorizontalSpacing(dp(28));
        grid.setVerticalSpacing(dp(28));
        grid.setSelector(new ColorDrawable(Color.TRANSPARENT));
        grid.setClipChildren(false);
        grid.setClipToPadding(false);
        grid.setPadding(dp(12), dp(12), dp(12), dp(40));
        grid.setVerticalScrollBarEnabled(false);
        root.addView(grid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        adapter = new TileAdapter();
        grid.setAdapter(adapter);

        grid.setOnItemClickListener((parent, view, position, id) -> launch(tiles.get(position)));
        grid.setOnItemLongClickListener((parent, view, position, id) -> {
            toggleFavorite(tiles.get(position));
            return true;
        });
        grid.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                highlight(view);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                highlight(null);
            }
        });

        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTiles(null);
        handler.removeCallbacks(tick);
        handler.post(tick);
        grid.requestFocus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    @Override
    public void onBackPressed() {
        // Startbildschirm: Zurück-Taste schliesst nichts
    }

    // ---------- Apps laden ----------

    private void loadTiles(String selectId) {
        PackageManager pm = getPackageManager();
        Map<String, Tile> found = new LinkedHashMap<>();

        Intent tvApps = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        Intent phoneApps = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> all = new ArrayList<>(pm.queryIntentActivities(tvApps, 0));
        all.addAll(pm.queryIntentActivities(phoneApps, 0));

        for (ResolveInfo ri : all) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || found.containsKey(pkg)) continue;

            Tile t = new Tile();
            t.id = pkg;
            t.label = String.valueOf(ri.loadLabel(pm));

            Intent launch = pm.getLeanbackLaunchIntentForPackage(pkg);
            if (launch == null) launch = pm.getLaunchIntentForPackage(pkg);
            if (launch == null) {
                launch = new Intent(Intent.ACTION_MAIN).setClassName(pkg, ri.activityInfo.name);
            }
            t.intent = launch;

            Drawable banner = ri.activityInfo.loadBanner(pm);
            if (banner == null) banner = ri.activityInfo.applicationInfo.loadBanner(pm);
            if (banner != null) {
                t.image = banner;
                t.isBanner = true;
            } else {
                t.image = ri.loadIcon(pm);
            }
            found.put(pkg, t);
        }

        // Kachel für die Einstellungen
        Tile settings = new Tile();
        settings.id = SETTINGS_ID;
        settings.label = "Einstellungen";
        settings.intent = new Intent(Settings.ACTION_SETTINGS);
        ResolveInfo sri = pm.resolveActivity(settings.intent, 0);
        settings.image = sri != null ? sri.loadIcon(pm) : getDrawable(android.R.drawable.ic_menu_preferences);
        found.put(SETTINGS_ID, settings);

        final List<String> favs = getFavorites();
        for (Tile t : found.values()) t.favorite = favs.contains(t.id);

        final Collator collator = Collator.getInstance(Locale.GERMAN);
        List<Tile> sorted = new ArrayList<>(found.values());
        Collections.sort(sorted, (a, b) -> {
            if (a.favorite && b.favorite) return favs.indexOf(a.id) - favs.indexOf(b.id);
            if (a.favorite != b.favorite) return a.favorite ? -1 : 1;
            // Einstellungen immer ans Ende der übrigen Apps
            if (a.id.equals(SETTINGS_ID)) return 1;
            if (b.id.equals(SETTINGS_ID)) return -1;
            return collator.compare(a.label, b.label);
        });

        tiles.clear();
        tiles.addAll(sorted);
        lastSelected = null;
        adapter.notifyDataSetChanged();

        if (selectId != null) {
            for (int i = 0; i < tiles.size(); i++) {
                if (tiles.get(i).id.equals(selectId)) {
                    grid.setSelection(i);
                    break;
                }
            }
        }
        grid.post(() -> highlight(grid.getSelectedView()));
    }

    // ---------- Favoriten ----------

    private List<String> getFavorites() {
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        String raw = p.getString(KEY_FAVS, null);
        if (raw == null) return new ArrayList<>(Arrays.asList(DEFAULT_FAVS));
        List<String> list = new ArrayList<>();
        for (String s : raw.split(",")) if (!s.isEmpty()) list.add(s);
        return list;
    }

    private void toggleFavorite(Tile t) {
        List<String> favs = getFavorites();
        if (favs.contains(t.id)) {
            favs.remove(t.id);
            toast(t.label + " ist kein Favorit mehr");
        } else {
            favs.add(t.id);
            toast(t.label + " ist jetzt Favorit");
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(KEY_FAVS, TextUtils.join(",", favs)).apply();
        loadTiles(t.id);
    }

    // ---------- Anzeige ----------

    private void launch(Tile t) {
        try {
            Intent i = new Intent(t.intent);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            toast(t.label + " konnte nicht geöffnet werden");
        }
    }

    private void highlight(View v) {
        if (lastSelected != null && lastSelected != v) setLook(lastSelected, false);
        if (v != null) setLook(v, true);
        lastSelected = v;
    }

    private void setLook(View v, boolean selected) {
        Object tag = v.getTag();
        if (!(tag instanceof Holder)) return;
        Holder h = (Holder) tag;
        h.bg.setStroke(dp(3), selected ? ACCENT : Color.TRANSPARENT);
        v.animate().scaleX(selected ? 1.08f : 1f).scaleY(selected ? 1.08f : 1f).setDuration(120).start();
        v.setElevation(selected ? dp(8) : 0);
    }

    private void updateClock() {
        Date now = new Date();
        clock.setText(new SimpleDateFormat("HH:mm", Locale.GERMAN).format(now));
        date.setText(new SimpleDateFormat("EEEE, d. MMMM", Locale.GERMAN).format(now));
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics()));
    }

    private class TileAdapter extends BaseAdapter {
        @Override public int getCount() { return tiles.size(); }
        @Override public Object getItem(int position) { return tiles.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout card;
            Holder h;
            if (convertView == null) {
                card = new LinearLayout(MainActivity.this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setLayoutParams(new AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(150)));
                card.setPadding(dp(10), dp(10), dp(10), dp(8));

                h = new Holder();
                h.bg = new GradientDrawable();
                h.bg.setCornerRadius(dp(16));
                card.setBackground(h.bg);

                h.image = new ImageView(MainActivity.this);
                h.image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                card.addView(h.image, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

                h.label = new TextView(MainActivity.this);
                h.label.setTextColor(ACCENT);
                h.label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
                h.label.setGravity(Gravity.CENTER);
                h.label.setSingleLine(true);
                h.label.setEllipsize(TextUtils.TruncateAt.END);
                h.label.setPadding(0, dp(6), 0, 0);
                card.addView(h.label);

                card.setTag(h);
            } else {
                card = (LinearLayout) convertView;
                h = (Holder) card.getTag();
            }

            Tile t = tiles.get(position);
            h.bg.setColor(t.favorite ? CARD_FAV : CARD);
            h.bg.setStroke(dp(3), Color.TRANSPARENT);
            card.setScaleX(1f);
            card.setScaleY(1f);
            card.setElevation(0);

            h.image.setImageDrawable(t.image);
            int pad = t.isBanner ? 0 : dp(14);
            h.image.setPadding(pad, pad, pad, pad);
            h.label.setText(t.favorite ? "★ " + t.label : t.label);
            return card;
        }
    }
}
