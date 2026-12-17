package com.fit3.gallery;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.zip.CRC32;

/** Companion app: choose a photo with Android's system picker, convert to F3I1 RGB565, send to /user/NNN.f3i. */
public final class MainActivity extends Activity {
    private static final int PICK_PHOTO = 10, REQ_BT = 11;
    private static final UUID SPP = UUID.fromString("db764ac8-4b08-7f25-aafe-59d03c27bae3");
    private Spinner devices, slot;
    private TextView status, selectedName;
    private ImageView preview;
    private ProgressBar progress;
    private Uri selectedPhoto;
    private byte[] selectedF3i;
    private final List<BluetoothDevice> paired = new ArrayList<>();
    private BluetoothAdapter adapter;

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private TextView text(String s, int size, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size);
        if (bold) t.setTypeface(null, 1); return t;
    }
    private Button button(String s, Runnable r) {
        Button b = new Button(this); b.setText(s); b.setOnClickListener(v -> r.run()); return b;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        adapter = BluetoothAdapter.getDefaultAdapter();
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(18), dp(20), dp(18)); root.setBackgroundColor(0xfff1f5f7);
        TextView title = text("Fit3 Gallery", 27, true); title.setTextColor(0xff10232d);
        root.addView(title);
        TextView subtitle = text("اختار صورة من Samsung Gallery وابعتها لساعتك", 15, false);
        subtitle.setTextColor(0xff52636d); root.addView(subtitle);
        devices = new Spinner(this); root.addView(labelled("الساعة المقترنة", devices));
        LinearLayout slotRow = new LinearLayout(this); slotRow.setGravity(Gravity.CENTER_VERTICAL);
        slot = new Spinner(this);
        List<String> slots = new ArrayList<>(); for(int i=1;i<=12;i++) slots.add(String.format(java.util.Locale.US,"الصورة %02d",i));
        slot.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, slots));
        slotRow.addView(slot, new LinearLayout.LayoutParams(-1, dp(48)));
        root.addView(labelled("مكان الصورة على الساعة", slotRow));
        preview = new ImageView(this); preview.setBackgroundColor(0xff101827); preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, dp(300)); pp.topMargin=dp(12); pp.bottomMargin=dp(8); root.addView(preview,pp);
        selectedName = text("لم يتم اختيار صورة", 13, false); selectedName.setTextColor(0xff52636d); root.addView(selectedName);
        root.addView(button("اختيار صورة", () -> pickPhoto()));
        Button send = button("إرسال الصورة إلى الساعة", () -> sendPhoto()); send.setTextColor(0xffffffff); send.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff087f78)); root.addView(send);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); progress.setMax(100); progress.setProgress(0); root.addView(progress);
        status = text("جاهز. اقفل Galaxy Wearable قبل الاتصال.", 13, false); status.setTextColor(0xff52636d); status.setPadding(0,dp(8),0,0); root.addView(status);
        TextView note = text("مهم: ابعت الصور بالترتيب من 1 بدون تخطي أرقام. الساعة تعرض حتى 12 صورة.", 12, false);
        note.setTextColor(0xff8a5b20); note.setPadding(0,dp(10),0,0); root.addView(note);
        setContentView(root);
        askBluetoothPermission(); refreshPaired();
    }
    private View labelled(String label, View v) {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        TextView t = text(label,13,true); t.setTextColor(0xff263943); box.addView(t); box.addView(v);
        return box;
    }
    private void askBluetoothPermission() {
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},REQ_BT);
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g) {
        super.onRequestPermissionsResult(r,p,g); if(r==REQ_BT) refreshPaired();
    }
    private void refreshPaired() {
        paired.clear(); List<String> names=new ArrayList<>();
        try {
            if(adapter!=null) {
                Set<BluetoothDevice> set=adapter.getBondedDevices();
                if(set!=null) for(BluetoothDevice d:set) {
                    paired.add(d); String n=d.getName(); if(n==null)n="Bluetooth device";
                    names.add(n+"  ("+d.getAddress()+")");
                }
            }
        } catch(SecurityException e) { status.setText("اسمح بصلاحية Bluetooth ثم أعد فتح التطبيق."); }
        if(names.isEmpty()) names.add("مفيش ساعة مقترنة — اقترن بالساعة من إعدادات Bluetooth");
        devices.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names));
        int ix=0; for(int i=0;i<paired.size();i++){String n=paired.get(i).getName();if(n!=null&&(n.contains("Fit3")||n.contains("Galaxy Fit"))){ix=i;break;}}
        if(!paired.isEmpty()) devices.setSelection(ix);
    }
    private void pickPhoto() {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("image/*");
        startActivityForResult(i,PICK_PHOTO);
    }
    @Override protected void onActivityResult(int req,int res,Intent data) {
        super.onActivityResult(req,res,data);
        if(req!=PICK_PHOTO||res!=RESULT_OK||data==null||data.getData()==null)return;
        selectedPhoto=data.getData();
        try {
            Bitmap src=decodeSampled(selectedPhoto, 1024, 1608);
            if(src==null)throw new IOException("تعذر قراءة الصورة");
            Bitmap thumb=Bitmap.createScaledBitmap(src,256,402,true); preview.setImageBitmap(thumb);
            selectedName.setText("الصورة جاهزة للتحويل والإرسال");
            selectedF3i=toF3i(src); if(src!=thumb)thumb.recycle(); src.recycle();
            status.setText("تم تجهيز الصورة. اضغط إرسال الصورة إلى الساعة.");
        } catch(Exception e){selectedF3i=null;status.setText("تعذر تجهيز الصورة: "+e.getMessage());}
    }

    private Bitmap decodeSampled(Uri uri, int maxW, int maxH) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= maxW && bounds.outHeight / (sample * 2) >= maxH) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        opts.inPreferredConfig = Bitmap.Config.RGB_565;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(in, null, opts);
        }
    }
    private byte[] toF3i(Bitmap src) throws IOException {
        Bitmap out=Bitmap.createBitmap(256,402,Bitmap.Config.RGB_565);
        Canvas c=new Canvas(out); c.drawColor(0xff000000);
        float scale=Math.max(256f/src.getWidth(),402f/src.getHeight());
        int w=Math.round(src.getWidth()*scale),h=Math.round(src.getHeight()*scale);
        int left=(256-w)/2,top=(402-h)/2;
        Paint p=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.DITHER_FLAG);
        c.drawBitmap(src,null,new Rect(left,top,left+w,top+h),p);
        ByteArrayOutputStream b=new ByteArrayOutputStream(8+256*402*2);
        b.write(new byte[]{'F','3','I','1',0,1,(byte)0x92,1}); // 256 x 402, little-endian
        int[] row=new int[256];
        for(int y=0;y<402;y++){
            out.getPixels(row,0,256,0,y,256,1);
            for(int x=0;x<256;x++){
                int v=row[x], r=(v>>16)&255,g=(v>>8)&255,bl=v&255;
                int rgb=((r>>3)<<11)|((g>>2)<<5)|(bl>>3);
                b.write(rgb&255); b.write((rgb>>8)&255);
            }
        }
        out.recycle(); return b.toByteArray();
    }
    private void sendPhoto() {
        if(selectedF3i==null){status.setText("اختار صورة الأول.");return;}
        int ix=devices.getSelectedItemPosition();
        if(ix<0||ix>=paired.size()){status.setText("اقترن بالساعة من إعدادات Bluetooth الأول.");return;}
        final BluetoothDevice dev=paired.get(ix); final byte[] payload=selectedF3i;
        final int number=slot.getSelectedItemPosition()+1;
        new Thread(()->{
            runOnUiThread(()->{progress.setProgress(0);status.setText("جاري الاتصال بالساعة…");});
            try { transfer(dev,String.format(java.util.Locale.US,"/user/%03d.f3i",number),payload); runOnUiThread(()->status.setText("تم إرسال الصورة "+number+" بنجاح. افتح Fit3 Gallery على الساعة.")); }
            catch(Exception e){runOnUiThread(()->status.setText("فشل الإرسال: "+e.getMessage()+" — اقفل Galaxy Wearable وحاول تاني."));}
        }).start();
    }
    private void transfer(BluetoothDevice dev,String path,byte[] data)throws Exception {
        if(adapter!=null)try{adapter.cancelDiscovery();}catch(SecurityException ignored){}
        BluetoothSocket sock=null; Exception last=null;
        for(int attempt=0;attempt<2;attempt++){
            try {
                sock=attempt==0?dev.createRfcommSocketToServiceRecord(SPP):dev.createInsecureRfcommSocketToServiceRecord(SPP);
                sock.connect(); break;
            } catch(Exception e){last=e;if(sock!=null)try{sock.close();}catch(Exception ignored){}sock=null;}
        }
        if(sock==null)throw last==null?new IOException("تعذر الاتصال"):last;
        try(BluetoothSocket s=sock){
            InputStream in=s.getInputStream(); OutputStream out=s.getOutputStream();
            drain(in); send(out,"300"); expect(in,"300"); send(out,"33bin,"+path+","+data.length); expect(in,"330");
            byte[] frame=new byte[39604];
            for(int off=0;off<data.length;off+=39600){
                int n=Math.min(39600,data.length-off);System.arraycopy(data,off,frame,0,n);
                CRC32 crc=new CRC32();crc.update(data,off,n);long v=crc.getValue();
                frame[n]=(byte)v;frame[n+1]=(byte)(v>>>8);frame[n+2]=(byte)(v>>>16);frame[n+3]=(byte)(v>>>24);
                out.write(frame,0,n+4);out.flush();expect(in,"310");
                final int pct=(int)((off+n)*100L/data.length);runOnUiThread(()->progress.setProgress(pct));
            }
            send(out,"32");expect(in,"320");Thread.sleep(250);send(out,"34");expect(in,"340");
        }
    }
    private void drain(InputStream in)throws IOException { while(in.available()>0)in.skip(in.available()); }
    private void send(OutputStream o,String s)throws IOException{o.write(s.getBytes(StandardCharsets.US_ASCII));o.flush();}
    private void expect(InputStream in,String wanted)throws IOException{
        byte[] b=new byte[wanted.length()];int n=0;long end=System.currentTimeMillis()+30000;
        while(n<b.length&&System.currentTimeMillis()<end){if(in.available()>0){int r=in.read(b,n,b.length-n);if(r<0)break;n+=r;}else try{Thread.sleep(5);}catch(InterruptedException e){throw new IOException("توقفت العملية");}}
        if(n!=b.length||!wanted.equals(new String(b,StandardCharsets.US_ASCII)))throw new IOException("الساعة لم تؤكد نقل الملف ("+wanted+")");
    }
}
