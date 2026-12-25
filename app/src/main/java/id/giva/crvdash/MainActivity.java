package id.giva.crvdash;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity implements LocationListener {
    private static final int CARD = 0xFF0C0F14, ACCENT = 0xFF0078AA, GREY = 0xFF8C96A5;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final long start = SystemClock.elapsedRealtime();
    private TextView clock, speed, trip, stats;
    private MapView map;
    private Marker me;
    private LocationManager gps;
    private Location last;
    private float meters, maxKmh;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            clock.setText(new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()));
            long sec = (SystemClock.elapsedRealtime() - start) / 1000;
            float avg = sec > 0 ? meters / sec * 3.6f : 0;
            stats.setText(String.format(Locale.getDefault(),
                    "Rata-rata %.0f  |  Maks %.0f  |  %d mnt", avg, maxKmh, sec / 60));
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        Configuration.getInstance().setUserAgentValue(getPackageName());

        LinearLayout root = box(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        LinearLayout top = box(LinearLayout.HORIZONTAL);
        root.addView(top, weighted(-1, 0, 3));

        LinearLayout left = card(LinearLayout.VERTICAL);
        clock = text("--:--", 16, Color.WHITE);
        speed = text("0", 64, Color.WHITE);
        trip = text("km/jam  |  0,0 km", 14, GREY);
        ImageView car = new ImageView(this);
        car.setImageResource(R.drawable.mobil);
        stats = text("", 12, GREY);
        left.addView(clock);
        left.addView(speed);
        left.addView(trip);
        left.addView(car, weighted(-1, 0, 1));
        left.addView(stats);
        top.addView(left, weighted(0, -1, 2));

        FrameLayout right = new FrameLayout(this);
        map = new MapView(this);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.getController().setZoom(17.0);
        map.getController().setCenter(new GeoPoint(-6.2, 106.82));
        // Membalik warna peta supaya gelap
        map.getOverlayManager().getTilesOverlay().setColorFilter(new ColorMatrixColorFilter(new float[]{
                -1, 0, 0, 0, 255,  0, -1, 0, 0, 255,  0, 0, -1, 0, 255,  0, 0, 0, 1, 0}));
        me = new Marker(map);
        me.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        right.addView(map);
        TextView credit = text("© OpenStreetMap contributors", 10, Color.WHITE);
        right.addView(credit, new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.START));
        right.addView(button("Buka Maps", v -> open(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")))),
                new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END));
        top.addView(right, weighted(0, -1, 3));

        LinearLayout music = card(LinearLayout.HORIZONTAL);
        addMusic(music, "⏮", KeyEvent.KEYCODE_MEDIA_PREVIOUS);
        addMusic(music, "⏯", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
        addMusic(music, "⏭", KeyEvent.KEYCODE_MEDIA_NEXT);
        music.addView(button("Pilih lagu", v -> open(Intent.makeMainSelectorActivity(
                Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC))), weighted(0, -1, 1));
        root.addView(music, weighted(-1, 0, 1));
        setContentView(root);

        gps = (LocationManager) getSystemService(LOCATION_SERVICE);
        if (!hasLocation()) requestPermissions(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
    }

    private boolean hasLocation() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override protected void onResume() {
        super.onResume();
        map.onResume();
        handler.post(tick);
        if (hasLocation() && gps.getAllProviders().contains(LocationManager.GPS_PROVIDER))
            gps.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this);
    }

    @Override protected void onPause() {
        super.onPause();
        map.onPause();
        handler.removeCallbacks(tick);
        gps.removeUpdates(this);
        last = null;
    }

    @Override public void onLocationChanged(Location now) {
        if (now.getAccuracy() > 30) return;
        float kmh = now.hasSpeed() ? now.getSpeed() * 3.6f : 0;
        if (kmh < 3) kmh = 0;
        if (last != null && kmh > 0) meters += last.distanceTo(now);
        last = now;
        maxKmh = Math.max(maxKmh, kmh);
        speed.setText(String.valueOf(Math.round(kmh)));
        trip.setText(String.format(Locale.getDefault(), "km/jam  |  %.1f km", meters / 1000));
        GeoPoint point = new GeoPoint(now.getLatitude(), now.getLongitude());
        me.setPosition(point);
        if (!map.getOverlays().contains(me)) map.getOverlays().add(me);
        map.getController().setCenter(point);
        map.invalidate();
    }

    @Override public void onProviderEnabled(String provider) { }
    @Override public void onProviderDisabled(String provider) { }
    @Override public void onStatusChanged(String provider, int status, Bundle extras) { }

    private void addMusic(LinearLayout parent, String label, int key) {
        parent.addView(button(label, v -> {
            AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
            audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
            audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        }), weighted(0, -1, 1));
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, "Aplikasi tidak ditemukan", Toast.LENGTH_SHORT).show();
        }
    }

    private LinearLayout box(int orientation) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(orientation);
        return l;
    }

    private LinearLayout card(int orientation) {
        LinearLayout l = box(orientation);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(32);
        l.setBackground(bg);
        l.setPadding(24, 12, 24, 12);
        return l;
    }

    private TextView text(String value, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private Button button(String label, View.OnClickListener click) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(20);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        b.setOnClickListener(click);
        return b;
    }

    private LinearLayout.LayoutParams weighted(int w, int h, float weight) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h, weight);
        p.setMargins(8, 8, 8, 8);
        return p;
    }
}
