package com.personal.dexrotation;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Display;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        RotationService service = RotationService.instance;
        if (service == null) {
            new AlertDialog.Builder(this).setTitle("최초 1회 설정")
                .setMessage("설치된 앱에서 ‘DeX 화면 전환’ 접근성 서비스를 직접 켜 주세요. 이 앱은 아이콘을 눌렀을 때만 삼성 설정 화면을 조작하며 인터넷 권한을 사용하지 않습니다.")
                .setPositiveButton("접근성 설정", (d,w) -> {startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));finish();})
                .setNegativeButton("취소", (d,w)->finish()).setOnCancelListener(d->finish()).show();
            return;
        }
        DisplayManager dm = getSystemService(DisplayManager.class);
        Display external = null;
        for (Display display: dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)) {
            if (display.getDisplayId()==Display.DEFAULT_DISPLAY || display.getState()==Display.STATE_OFF) continue;
            if (external != null) {message("외부 화면이 여러 개라 전환하지 않습니다.");return;}
            external=display;
        }
        if(external==null){message("DeX 외부 화면을 연결해 주세요.");return;}
        DisplayMetrics metrics = new DisplayMetrics(); external.getRealMetrics(metrics);
        boolean toPortrait = metrics.widthPixels >= metrics.heightPixels;
        Intent settings = new Intent(Settings.ACTION_SETTINGS);
        settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            if (service.begin(toPortrait, external.getDisplayId())) {
                startActivity(settings);
            } else {Toast.makeText(this,"이미 전환 중입니다.",Toast.LENGTH_SHORT).show();}
        } catch(Exception e) { service.abort("설정 화면을 열 수 없습니다."); }
        finish();
    }
    private void message(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();finish();}
}