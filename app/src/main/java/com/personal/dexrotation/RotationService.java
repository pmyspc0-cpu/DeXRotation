package com.personal.dexrotation;

import android.accessibilityservice.AccessibilityService;
import android.hardware.display.DisplayManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Toast;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.List;

public class RotationService extends AccessibilityService {
    static RotationService instance;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int step=-1, displayId=-1, scrolls=0;
    private boolean portrait;
    private long deadline, lastAction;
    private final Runnable tick = this::advance;
    private static final String SETTINGS="com.android.settings";
    private static final String[][] PATH={
        {"연결된 기기", "connected devices"},
        {"samsung dex", "삼성 dex", "삼성 덱스"},
        {"연결된 디스플레이", "연결된 화면", "connected display", "connected displays"},
        {"디스플레이 회전", "화면 회전", "display rotation", "screen rotation"}
    };
    @Override protected void onServiceConnected(){instance=this;}
    @Override public void onDestroy(){handler.removeCallbacks(tick);instance=null;super.onDestroy();}
    @Override public void onInterrupt(){abort("화면 전환이 중단되었습니다.");}
    @Override public void onAccessibilityEvent(AccessibilityEvent event){ }
    boolean begin(boolean toPortrait,int id){
        if(step>=0)return false;
        portrait=toPortrait;displayId=id;step=0;scrolls=0;lastAction=SystemClock.uptimeMillis();
        deadline=lastAction+22000;handler.postDelayed(tick,500);return true;
    }
    void abort(String message){if(step<0)return;step=-1;handler.removeCallbacks(tick);Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    private void next(){handler.removeCallbacks(tick);handler.postDelayed(tick,400);}
    private void advance(){
        if(step<0)return;
        long now=SystemClock.uptimeMillis();
        Display d=getSystemService(DisplayManager.class).getDisplay(displayId);
        if(d==null || d.getState()==Display.STATE_OFF){abort("외부 화면 연결이 끊겼습니다.");return;}
        if(now>deadline){abort("전환을 확인하지 못했습니다. 삼성 설정에서 직접 확인해 주세요.");return;}
        if(now-lastAction<650){next();return;}
        if(step==5){
            DisplayMetrics m=new DisplayMetrics();d.getRealMetrics(m);
            if((m.heightPixels>m.widthPixels)==portrait){
                AccessibilityNodeInfo root=phoneRoot();
                if(root!=null && SETTINGS.contentEquals(root.getPackageName())) performGlobalAction(GLOBAL_ACTION_HOME);
                abort(portrait?"DeX 세로 모드 (270° 선택)":"DeX 가로 모드 (0° 선택)");return;
            }
            next();return;
        }
        AccessibilityNodeInfo root=phoneRoot();
        if(root==null || !SETTINGS.contentEquals(root.getPackageName())){next();return;}
        if(step<3 && find(root,PATH[3])!=null) {step=3;scrolls=0;}
        else if(step<2 && find(root,PATH[2])!=null) {step=2;scrolls=0;}
        String[] choices=step<4?PATH[step]:(portrait?new String[]{"270°","270도","270 degrees"}:new String[]{"0°","0도","0 degrees"});
        AccessibilityNodeInfo node=find(root,choices);
        if(step==4 && !(find(root,new String[]{"0°","0도","0 degrees"})!=null
                && find(root,new String[]{"90°","90도","90 degrees"})!=null
                && find(root,new String[]{"180°","180도","180 degrees"})!=null
                && find(root,new String[]{"270°","270도","270 degrees"})!=null)){
            next();return;
        }
        if(node!=null && click(node)){
            step++;scrolls=0;lastAction=now;next();return;
        }
        if(step<4 && scrolls<4 && now-lastAction>1200){
            AccessibilityNodeInfo s=findScrollable(root);
            if(s!=null && s.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)){scrolls++;lastAction=now;}
        }
        next();
    }
    private AccessibilityNodeInfo phoneRoot(){
        List<AccessibilityWindowInfo> windows=getWindowsOnAllDisplays().get(Display.DEFAULT_DISPLAY);
        if(windows==null)return null;
        for(AccessibilityWindowInfo w:windows){
            if(w.isActive() && w.getRoot()!=null)return w.getRoot();
        }
        return null;
    }
    private static String normalize(CharSequence s){return s==null?"":s.toString().trim().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");}
    private static boolean matches(CharSequence s,String[] labels){String n=normalize(s);for(String label:labels)if(n.equals(normalize(label)))return true;return false;}
    private static AccessibilityNodeInfo find(AccessibilityNodeInfo root,String[] labels){
        ArrayDeque<AccessibilityNodeInfo> q=new ArrayDeque<>();q.add(root);
        while(!q.isEmpty()){
            AccessibilityNodeInfo n=q.remove();
            if(n.isVisibleToUser() && n.isEnabled() && (matches(n.getText(),labels)||matches(n.getContentDescription(),labels)))return n;
            for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo c=n.getChild(i);if(c!=null)q.add(c);}
        }return null;
    }
    private static AccessibilityNodeInfo findScrollable(AccessibilityNodeInfo root){
        ArrayDeque<AccessibilityNodeInfo> q=new ArrayDeque<>();q.add(root);
        while(!q.isEmpty()){AccessibilityNodeInfo n=q.remove();if(n.isVisibleToUser()&&n.isScrollable())return n;
            for(int i=0;i<n.getChildCount();i++){AccessibilityNodeInfo c=n.getChild(i);if(c!=null)q.add(c);}}
        return null;
    }
    private static boolean click(AccessibilityNodeInfo node){
        for(int i=0;i<5 && node!=null;i++,node=node.getParent()){
            if(node.isVisibleToUser() && node.isEnabled() && node.isClickable() && node.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true;
        }return false;
    }
}