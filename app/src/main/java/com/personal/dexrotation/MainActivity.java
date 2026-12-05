package com.personal.dexrotation;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;
import java.util.Locale;
import java.util.ArrayList;
import java.util.Comparator;

public class MainActivity extends Activity {
    private static final String PKG="com.android.settings";
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        PackageManager pm=getPackageManager();
        ArrayList<ActivityInfo> candidates=new ArrayList<>();
        try {
            PackageInfo pkg=pm.getPackageInfo(PKG,PackageManager.GET_ACTIVITIES);
            if(pkg.activities!=null) for(ActivityInfo a:pkg.activities){
                if(!a.exported || !a.enabled || (a.permission!=null && checkSelfPermission(a.permission)!=PackageManager.PERMISSION_GRANTED)) continue;
                if(score(a,pm)>0) candidates.add(a);
            }
        } catch(Exception ignored){}
        candidates.sort(Comparator.comparingInt((ActivityInfo a)->score(a,pm)).reversed());
        for(ActivityInfo a:candidates){
            try {
                startActivity(new Intent().setComponent(new ComponentName(PKG,a.name)));
                finish();return;
            } catch(Exception ignored){}
        }
        Toast.makeText(this,"연결된 기기 → Samsung DeX → 연결된 디스플레이 → 디스플레이 회전",Toast.LENGTH_LONG).show();
        try {startActivity(new Intent(Settings.ACTION_SETTINGS));} catch(Exception ignored){}
        finish();
    }
    private int score(ActivityInfo a,PackageManager pm){
        String name=a.name.toLowerCase(Locale.ROOT);
        String label=String.valueOf(a.loadLabel(pm)).toLowerCase(Locale.ROOT).trim();
        if(label.equals("연결된 디스플레이") || label.equals("connected display") || label.equals("connected displays"))return 100;
        if(name.endsWith("$connecteddisplaysettingsactivity") || name.endsWith("$connecteddisplayactivity"))return 90;
        if(label.equals("samsung dex") || label.equals("삼성 덱스"))return 80;
        if(name.endsWith("$dexmodeactivity") || name.endsWith("$dexsettingsactivity"))return 70;
        if(label.equals("연결된 기기") || label.equals("connected devices"))return 50;
        return 0;
    }
}