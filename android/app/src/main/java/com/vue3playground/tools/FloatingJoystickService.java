package com.vue3playground.tools;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import androidx.core.app.NotificationCompat;

public class FloatingJoystickService extends Service {
    public static final String EXTRA_LATITUDE = "latitude", EXTRA_LONGITUDE = "longitude", EXTRA_SPEED = "speed";
    private static final int NOTIFICATION_ID = 441;
    private static final String CHANNEL_ID = "mock_location_controller";
    private WindowManager windowManager; private View overlay; private WindowManager.LayoutParams overlayParams; private LocationManager locationManager;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private double latitude, longitude; private float speedKmh = 8f, bearing; private boolean moving, providerAdded;
    private final Runnable ticker = new Runnable() { public void run() { if (moving) { moveAndInject(); } handler.postDelayed(this, 500); } };

    @Override public void onCreate() { super.onCreate(); locationManager = (LocationManager) getSystemService(LOCATION_SERVICE); createChannel(); startForeground(NOTIFICATION_ID, notification()); handler.post(ticker); }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) { latitude = intent.getDoubleExtra(EXTRA_LATITUDE, latitude); longitude = intent.getDoubleExtra(EXTRA_LONGITUDE, longitude); speedKmh = intent.getFloatExtra(EXTRA_SPEED, speedKmh); }
        if (overlay == null) showOverlay(); inject(); return START_STICKY;
    }
    @Override public void onDestroy() { handler.removeCallbacks(ticker); if (overlay != null) windowManager.removeView(overlay); try { if (providerAdded) { locationManager.setTestProviderEnabled(LocationManager.GPS_PROVIDER, false); locationManager.removeTestProvider(LocationManager.GPS_PROVIDER); } } catch (Exception ignored) {} super.onDestroy(); }
    @Override public android.os.IBinder onBind(Intent intent) { return null; }

    private Notification notification() { return new NotificationCompat.Builder(this, CHANNEL_ID).setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentTitle("位置模擬器執行中").setContentText("懸浮搖桿可在背景持續控制模擬位置").setOngoing(true).build(); }
    private void createChannel() { if (Build.VERSION.SDK_INT >= 26) ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(new NotificationChannel(CHANNEL_ID, "位置模擬器", NotificationManager.IMPORTANCE_LOW)); }
    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density); }
    private GradientDrawable shape(int color, int radius) { GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }
    private TextView text(String value, int size) { TextView view = new TextView(this); view.setText(value); view.setTextColor(Color.WHITE); view.setTextSize(size); view.setGravity(Gravity.CENTER); return view; }
    private void showOverlay() {
        windowManager = (WindowManager)getSystemService(WINDOW_SERVICE);
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(10),dp(10),dp(10),dp(8)); root.setBackground(shape(Color.rgb(30,41,59), 20));
        TextView title = text("≡  拖曳移動", 12); title.setTypeface(null, 1); root.addView(title, new LinearLayout.LayoutParams(dp(145),dp(26)));
        FloatingStick stick = new FloatingStick(this); root.addView(stick, new LinearLayout.LayoutParams(dp(145),dp(116)));
        TextView speedLabel = text("時速 " + Math.round(speedKmh) + " km/h", 12); root.addView(speedLabel, new LinearLayout.LayoutParams(dp(145),dp(22)));
        SeekBar speed = new SeekBar(this); speed.setMax(119); speed.setProgress(Math.max(0, Math.round(speedKmh)-1)); speed.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){ public void onProgressChanged(SeekBar bar,int value,boolean user){ speedKmh=value+1; speedLabel.setText("時速 "+Math.round(speedKmh)+" km/h"); } public void onStartTrackingTouch(SeekBar bar){} public void onStopTrackingTouch(SeekBar bar){} }); root.addView(speed, new LinearLayout.LayoutParams(dp(145),dp(28)));
        Button stop = new Button(this); stop.setText("停止"); stop.setTextSize(11); stop.setOnClickListener(v -> stopSelf()); root.addView(stop, new LinearLayout.LayoutParams(dp(145),dp(36)));
        int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
        overlayParams = new WindowManager.LayoutParams(dp(165), WindowManager.LayoutParams.WRAP_CONTENT, type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT); overlayParams.gravity = Gravity.TOP|Gravity.END; overlayParams.x=dp(16); overlayParams.y=dp(110); windowManager.addView(root, overlayParams); overlay=root;
        title.setOnTouchListener(new View.OnTouchListener() { float downX, downY; int startX, startY; public boolean onTouch(View view, MotionEvent event) { if (event.getAction()==MotionEvent.ACTION_DOWN) { downX=event.getRawX(); downY=event.getRawY(); startX=overlayParams.x; startY=overlayParams.y; return true; } if (event.getAction()==MotionEvent.ACTION_MOVE) { overlayParams.x=startX-(int)(event.getRawX()-downX); overlayParams.y=startY+(int)(event.getRawY()-downY); windowManager.updateViewLayout(overlay,overlayParams); return true; } return true; } });
    }
    @SuppressWarnings("deprecation") private void ensureProvider() { if (providerAdded) return; locationManager.addTestProvider(LocationManager.GPS_PROVIDER,false,true,false,false,true,true,true,Criteria.POWER_LOW,Criteria.ACCURACY_FINE); locationManager.setTestProviderEnabled(LocationManager.GPS_PROVIDER,true); providerAdded=true; }
    private void inject() { try { ensureProvider(); Location location=new Location(LocationManager.GPS_PROVIDER); location.setLatitude(latitude); location.setLongitude(longitude); location.setAccuracy(3f); location.setSpeed(speedKmh/3.6f); location.setBearing(bearing); location.setTime(System.currentTimeMillis()); location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos()); locationManager.setTestProviderLocation(LocationManager.GPS_PROVIDER,location); } catch(Exception ignored) {} }
    private void moveAndInject() { double distance=speedKmh/3.6*0.5, radius=6371000d, angular=distance/radius, theta=Math.toRadians(bearing), lat=Math.toRadians(latitude), lon=Math.toRadians(longitude); double nextLat=Math.asin(Math.sin(lat)*Math.cos(angular)+Math.cos(lat)*Math.sin(angular)*Math.cos(theta)); double nextLon=lon+Math.atan2(Math.sin(theta)*Math.sin(angular)*Math.cos(lat),Math.cos(angular)-Math.sin(lat)*Math.sin(nextLat)); latitude=Math.toDegrees(nextLat); longitude=(Math.toDegrees(nextLon)+540)%360-180; inject(); }
    private class FloatingStick extends View { private float x,y; private final Paint paint=new Paint(1); FloatingStick(Context c){super(c);}
        protected void onDraw(Canvas c){ float cx=getWidth()/2f,cy=getHeight()/2f,r=Math.min(cx,cy)-dp(8); paint.setColor(Color.rgb(79,70,229)); c.drawCircle(cx,cy,r,paint); paint.setColor(Color.WHITE); c.drawCircle(cx+x,cy+y,dp(25),paint); paint.setColor(Color.rgb(79,70,229)); paint.setTextAlign(Paint.Align.CENTER); paint.setTextSize(dp(20)); c.drawText("▲",cx+x,cy+y+dp(7),paint); }
        public boolean onTouchEvent(android.view.MotionEvent e){ float cx=getWidth()/2f,cy=getHeight()/2f,dx=e.getX()-cx,dy=e.getY()-cy,max=Math.min(cx,cy)-dp(34),len=(float)Math.hypot(dx,dy); if(e.getAction()==MotionEvent.ACTION_UP||e.getAction()==MotionEvent.ACTION_CANCEL){x=y=0;moving=false;invalidate();return true;} float ratio=len>max?max/len:1;x=dx*ratio;y=dy*ratio;bearing=(float)((Math.toDegrees(Math.atan2(x,-y))+360)%360);moving=true;invalidate();return true; }
    }
}
