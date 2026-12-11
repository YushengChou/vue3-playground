package com.vue3playground.tools;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;
import android.net.Uri;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "MockLocation")
public class MockLocationPlugin extends Plugin {
    private static final String PROVIDER = LocationManager.GPS_PROVIDER;
    private LocationManager locationManager;
    private boolean providerAdded = false;

    @Override
    public void load() {
        locationManager = (LocationManager) getContext().getSystemService(Context.LOCATION_SERVICE);
    }

    @PluginMethod
    public void getStatus(PluginCall call) {
        JSObject result = new JSObject();
        boolean selected = isMockLocationAppSelected();
        result.put("available", true);
        result.put("isSelectedMockApp", selected);
        result.put("message", selected
                ? "已取得模擬位置權限"
                : "請先在「開發人員選項 > 選取模擬位置資訊應用程式」選擇本 App");
        call.resolve(result);
    }

    @PluginMethod
    public void setLocation(PluginCall call) {
        Double latitude = call.getDouble("latitude");
        Double longitude = call.getDouble("longitude");
        if (latitude == null || longitude == null || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
            call.reject("請提供有效的緯度（-90 至 90）與經度（-180 至 180）");
            return;
        }

        try {
            ensureTestProvider();
            Location location = new Location(PROVIDER);
            location.setLatitude(latitude);
            location.setLongitude(longitude);
            location.setAltitude(call.getDouble("altitude", 0d));
            location.setAccuracy(call.getFloat("accuracy", 3f));
            location.setSpeed(call.getFloat("speed", 0f));
            location.setBearing(call.getFloat("bearing", 0f));
            location.setTime(System.currentTimeMillis());
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
            }
            locationManager.setTestProviderLocation(PROVIDER, location);
            call.resolve();
        } catch (SecurityException exception) {
            call.reject("沒有模擬位置權限。請至開發人員選項，把本 App 設為「模擬位置資訊應用程式」。", exception);
        } catch (Exception exception) {
            call.reject("無法寫入模擬位置：" + exception.getMessage(), exception);
        }
    }

    @PluginMethod
    public void stop(PluginCall call) {
        try {
            if (providerAdded) {
                locationManager.setTestProviderEnabled(PROVIDER, false);
                locationManager.removeTestProvider(PROVIDER);
                providerAdded = false;
            }
            call.resolve();
        } catch (SecurityException exception) {
            call.reject("無法停止模擬位置：缺少模擬位置權限。", exception);
        } catch (Exception exception) {
            call.reject("無法停止模擬位置：" + exception.getMessage(), exception);
        }
    }

    @PluginMethod
    public void startFloatingController(PluginCall call) {
        Double latitude = call.getDouble("latitude");
        Double longitude = call.getDouble("longitude");
        if (latitude == null || longitude == null) { call.reject("請先設定有效座標"); return; }
        if (!Settings.canDrawOverlays(getContext())) {
            Intent settings = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getContext().getPackageName()));
            settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(settings);
            JSObject result = new JSObject(); result.put("needsOverlayPermission", true); call.resolve(result); return;
        }
        Intent intent = new Intent(getContext(), FloatingJoystickService.class);
        intent.putExtra(FloatingJoystickService.EXTRA_LATITUDE, latitude);
        intent.putExtra(FloatingJoystickService.EXTRA_LONGITUDE, longitude);
        intent.putExtra(FloatingJoystickService.EXTRA_SPEED, call.getFloat("speed", 8f));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) getContext().startForegroundService(intent);
        else getContext().startService(intent);
        JSObject result = new JSObject(); result.put("started", true); call.resolve(result);
    }

    @PluginMethod
    public void stopFloatingController(PluginCall call) {
        getContext().stopService(new Intent(getContext(), FloatingJoystickService.class));
        call.resolve();
    }

    @SuppressWarnings("deprecation")
    private void ensureTestProvider() {
        if (providerAdded) return;
        locationManager.addTestProvider(PROVIDER, false, true, false, false, true, true, true,
                android.location.Criteria.POWER_LOW, android.location.Criteria.ACCURACY_FINE);
        locationManager.setTestProviderEnabled(PROVIDER, true);
        providerAdded = true;
    }

    private boolean isMockLocationAppSelected() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false;
        AppOpsManager appOps = (AppOpsManager) getContext().getSystemService(Context.APP_OPS_SERVICE);
        if (appOps == null) return false;
        return appOps.checkOpNoThrow(AppOpsManager.OPSTR_MOCK_LOCATION,
                android.os.Process.myUid(), getContext().getPackageName()) == AppOpsManager.MODE_ALLOWED;
    }
}
