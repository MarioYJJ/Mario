package com.mario.slidealbum;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.media.ExifInterface;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    static class Item {
        long id; Uri uri; String name, bucket, relPath; long date, size, duration;
        boolean video, favorite;
    }
    static class Act { int type; int index; long id; Act(int t,int i,long d){type=t;index=i;id=d;} }
    // type 0 keep 1 delete-mark 2 favorite 3 move
    final List<Item> all = new ArrayList<>();
    List<Item> list = new ArrayList<>();
    final LinkedHashSet<Long> pendingDelete = new LinkedHashSet<>();
    final Set<Long> processed = new HashSet<>();
    final Deque<Act> undoStack = new ArrayDeque<>();
    final Map<String,String> bucketPath = new LinkedHashMap<>();
    int idx = 0; String filter = "全部";
    boolean videoMode = false;
    FrameLayout cardWrap, mediaWrap; ImageView img, bgImg;
    TextureView texView; MediaPlayer mp; boolean mpReady=false, wantPlay=false, muted=false, videoDone=false;
    SeekBar seekBar; TextView timeLab; ImageView muteBtn, playBtn; LinearLayout videoBar, chipBar;
    Button modePhotoBtn, modeVideoBtn;
    final Handler uiHandler = new Handler(Looper.getMainLooper());
    final Runnable progressTick = new Runnable(){ public void run(){
        if(mp!=null&&mpReady){ try{
            int pos=mp.getCurrentPosition(), dur=mp.getDuration();
            if(dur>0){ seekBar.setMax(dur); seekBar.setProgress(pos);
                timeLab.setText(fmtDur(pos)+" / "+fmtDur(dur)); }
        }catch(Exception e){} }
        uiHandler.postDelayed(this,250); } };
    final List<Button> filterChips=new ArrayList<>(); TextView info, progress, badge, labKeep, labDel, labFav, labPrev, emptyTxt;
    LinearLayout albumBar; SharedPreferences sp;
    TextView mediaTitle, mediaIndex;
    ProgressBar organizedProgress;
    static final int INK=0xFF101820, WHITE=0xFFF4F7F8, SUB=0xFFC1CBD1;
    static final int ICE=0xFFE0F3F2, KEEP=0xFFC4ECD6, FAV=0xFFFFE0A3, DELETE=0xFFFFBEBE;
    static final int CARD=0xFF101722;
    float downX, downY; boolean dragging, animating; VelocityTracker velocity;
    static final int REQ_PERM=1, REQ_TRASH=2, REQ_WRITE=3;
    Uri pendingMoveUri; String pendingMovePath; long pendingMoveId;
    Bitmap curBmp, bgBmp;
    final LinkedHashMap<Long,Bitmap> bmpCache=new LinkedHashMap<Long,Bitmap>(8,0.75f,true){
        protected boolean removeEldestEntry(Map.Entry<Long,Bitmap> e){
            if(size()>4){ if(e.getValue()!=curBmp&&!e.getValue().isRecycled()) e.getValue().recycle(); return true; }
            return false; } };

    int dp(int v){ return Math.round(v*getResources().getDisplayMetrics().density); }
    TextView tv(String s,int size,int color){ TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); return t; }
    void singleLine(TextView t){ t.setSingleLine(true); t.setEllipsize(TextUtils.TruncateAt.END); }
    GradientDrawable glass(int color,int radius){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{color, (color & 0x00FFFFFF) | (Math.max(0, Color.alpha(color)-12)<<24)});
        g.setCornerRadius(dp(radius));
        g.setStroke(Math.max(1,dp(1)),0x32FFFFFF); return g;
    }
    GradientDrawable solid(int color,int radius){
        GradientDrawable g=new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(radius)); return g;
    }
    Drawable touchGlass(int color,int radius){
        return new RippleDrawable(ColorStateList.valueOf(0x25FFFFFF),glass(color,radius),solid(Color.WHITE,radius));
    }
    Drawable selectedGlass(int radius){
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFFF3F9F8,0xFFD0E7E5});
        g.setCornerRadius(dp(radius));
        return new RippleDrawable(ColorStateList.valueOf(0x170F2C31),g,solid(Color.WHITE,radius));
    }
    Drawable transparentTouch(int radius){
        return new RippleDrawable(ColorStateList.valueOf(0x22FFFFFF),null,solid(Color.WHITE,radius));
    }
    Button btn(String s){ Button b=new Button(this); b.setText(s); b.setTextColor(WHITE);
        b.setBackground(touchGlass(0x24FFFFFF,16)); b.setAllCaps(false); b.setStateListAnimator(null);
        b.setMinWidth(0); b.setMinimumWidth(0); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setGravity(Gravity.CENTER); b.setIncludeFontPadding(false); b.setLetterSpacing(0f); singleLine(b); return b; }
    Drawable icon(int res,int tint,int sizeDp){ Drawable d=getDrawable(res).mutate();
        d.setTint(tint); int sz=dp(sizeDp); d.setBounds(0,0,sz,sz); return d; }
    void setBtnIcon(Button b,int res,int tint){
        b.setCompoundDrawables(icon(res,tint,18),null,null,null); b.setCompoundDrawablePadding(dp(6)); }
    void tintBtnIcon(Button b,int tint){ Drawable d=b.getCompoundDrawables()[0];
        if(d!=null) d.setTint(tint); }
    ImageButton iconButton(int res,String description){ ImageButton b=new ImageButton(this);
        b.setImageResource(res); b.setImageTintList(ColorStateList.valueOf(WHITE)); b.setBackground(touchGlass(0x26FFFFFF,17));
        b.setPadding(dp(13),dp(13),dp(13),dp(13)); b.setScaleType(ImageView.ScaleType.FIT_CENTER);
        b.setContentDescription(description); b.setStateListAnimator(null); return b; }
    Button actionButton(String text,int res,int tint,int surface,String description){
        Button b=btn(text); b.setTextSize(13); b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        b.setTextColor(tint); b.setBackground(touchGlass(surface,17));
        b.setCompoundDrawables(null,icon(res,tint,23),null,null);
        b.setCompoundDrawablePadding(dp(5)); b.setPadding(dp(2),dp(9),dp(2),dp(8));
        b.setContentDescription(description); return b;
    }
    void styleDialog(AlertDialog dlg){
        if(dlg.getWindow()!=null){
            dlg.getWindow().setBackgroundDrawable(glass(0xFF202B36,24));
            dlg.getWindow().setDimAmount(.66f);
        }
        for(int which:new int[]{DialogInterface.BUTTON_POSITIVE,DialogInterface.BUTTON_NEGATIVE,DialogInterface.BUTTON_NEUTRAL}){
            Button b=dlg.getButton(which); if(b!=null){ b.setAllCaps(false); b.setTextColor(which==DialogInterface.BUTTON_POSITIVE?ICE:SUB); }
        }
    }
    void setPlayIcon(int res){ if(playBtn!=null) playBtn.setImageResource(res); }

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        sp = getSharedPreferences("slide", MODE_PRIVATE);
        for(String s: sp.getStringSet("processed", new HashSet<String>())) try{ processed.add(Long.parseLong(s)); }catch(Exception e){}
        for(String s: sp.getStringSet("pending", new HashSet<String>())) try{ pendingDelete.add(Long.parseLong(s)); }catch(Exception e){}
        videoMode = sp.getBoolean("videoMode", false);
        buildUI();
        if(hasPerm()) load(); else requestPerm();
    }
    boolean hasPerm(){
        if(Build.VERSION.SDK_INT>=33)
            return checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES)==PackageManager.PERMISSION_GRANTED;
        return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)==PackageManager.PERMISSION_GRANTED;
    }
    void requestPerm(){
        if(Build.VERSION.SDK_INT>=33)
            requestPermissions(new String[]{Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO}, REQ_PERM);
        else requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, REQ_PERM);
    }
    @Override public void onRequestPermissionsResult(int rc,String[] p,int[] r){
        if(rc==REQ_PERM){ if(hasPerm()) load(); else showPermDenied(); }
    }
    void showPermDenied(){
        emptyTxt.setVisibility(View.VISIBLE);
        emptyTxt.setText("允许访问相册\n\n点击这里重新授权");
        progress.setText("等待相册访问权限");
        emptyTxt.setOnClickListener(v->requestPerm());
    }

    void buildUI(){
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        FrameLayout rootF=new FrameLayout(this);
        bgImg=new ImageView(this); bgImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bgImg.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xFF33495B,0xFF18282F,0xFF111924}));
        rootF.addView(bgImg,new FrameLayout.LayoutParams(-1,-1));
        View shade=new View(this);
        android.graphics.drawable.GradientDrawable sg=new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xB3121C28,0x75121B26,0xE6111924});
        shade.setBackground(sg); rootF.addView(shade,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(40),dp(16),dp(18));
        rootF.setOnApplyWindowInsetsListener((v,insets)->{
            root.setPadding(dp(16)+insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop()+dp(8),
                dp(16)+insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom()+dp(10));
            return insets;
        });
        rootF.addView(root,new FrameLayout.LayoutParams(-1,-1));
        // Top: editorial title, compact progress, safe 48dp toolbar.
        LinearLayout top=new LinearLayout(this); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titleBox=new LinearLayout(this); titleBox.setOrientation(LinearLayout.VERTICAL);
        TextView title=tv("滑滑相册",26,WHITE); title.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        title.setLetterSpacing(.025f); singleLine(title);
        progress=tv("正在读取相册…",12,SUB); singleLine(progress);
        progress.setPadding(0,dp(3),dp(8),0);
        organizedProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        organizedProgress.setMax(100); organizedProgress.setProgressTintList(ColorStateList.valueOf(ICE));
        organizedProgress.setProgressBackgroundTintList(ColorStateList.valueOf(0x28FFFFFF));
        LinearLayout.LayoutParams progLp=new LinearLayout.LayoutParams(dp(112),dp(4)); progLp.topMargin=dp(5);
        titleBox.addView(title); titleBox.addView(progress); titleBox.addView(organizedProgress,progLp);
        top.addView(titleBox,new LinearLayout.LayoutParams(0,-2,1));
        ImageButton bTrash=iconButton(R.drawable.ic_trash,"待删列表"); badge=tv("",11,INK); badge.setTypeface(Typeface.DEFAULT_BOLD);
        FrameLayout tf=new FrameLayout(this); tf.addView(bTrash,new FrameLayout.LayoutParams(dp(48),dp(48)));
        badge.setVisibility(View.GONE); badge.setBackground(solid(DELETE,10)); badge.setPadding(dp(6),dp(1),dp(6),dp(1));
        tf.addView(badge,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END));
        bTrash.setOnClickListener(v->{ if(!animating) showTrash(); });
        top.addView(tf);
        ImageButton bSet=iconButton(R.drawable.ic_sliders,"设置"); bSet.setOnClickListener(v->{ if(!animating) showSettings(); });
        LinearLayout.LayoutParams sp2=new LinearLayout.LayoutParams(dp(48),dp(48)); sp2.leftMargin=dp(8); top.addView(bSet,sp2);
        root.addView(top);
        // mode segmented control: 照片 / 视频
        LinearLayout modeBar=new LinearLayout(this); modeBar.setOrientation(LinearLayout.HORIZONTAL);
        modeBar.setBackground(glass(0x22FFFFFF,20)); modeBar.setPadding(dp(4),dp(4),dp(4),dp(4));
        modePhotoBtn=btn("照片"); modeVideoBtn=btn("视频");
        setBtnIcon(modePhotoBtn,R.drawable.ic_image,Color.WHITE);
        setBtnIcon(modeVideoBtn,R.drawable.ic_film,Color.WHITE);
        for(Button mb:new Button[]{modePhotoBtn,modeVideoBtn}){
            mb.setTextSize(14); mb.setPadding(dp(12),0,dp(12),0);
            modeBar.addView(mb,new LinearLayout.LayoutParams(0,dp(48),1));
        }
        modePhotoBtn.setOnClickListener(v->setMode(false));
        modeVideoBtn.setOnClickListener(v->setMode(true));
        LinearLayout.LayoutParams ml=new LinearLayout.LayoutParams(-1,-2); ml.topMargin=dp(12); root.addView(modeBar,ml);
        // filter chips glass capsule
        HorizontalScrollView fsv=new HorizontalScrollView(this); fsv.setHorizontalScrollBarEnabled(false);
        chipBar=new LinearLayout(this); chipBar.setOrientation(LinearLayout.HORIZONTAL);
        chipBar.setGravity(Gravity.CENTER_VERTICAL); chipBar.setPadding(0,0,dp(2),0);
        fsv.addView(chipBar);
        LinearLayout.LayoutParams fl=new LinearLayout.LayoutParams(-1,-2); fl.topMargin=dp(6); root.addView(fsv,fl);
        rebuildChips(); updateModeBtns();
        // card
        cardWrap=new FrameLayout(this);
        cardWrap.setBackground(solid(CARD,26));
        cardWrap.setElevation(dp(5));
        cardWrap.setClipToOutline(true);
        cardWrap.setOutlineProvider(new ViewOutlineProvider(){
            public void getOutline(View v,Outline o){ o.setRoundRect(0,0,v.getWidth(),v.getHeight(),dp(26)); }});
        mediaWrap=new FrameLayout(this); mediaWrap.setBackgroundColor(CARD);
        cardWrap.addView(mediaWrap, new FrameLayout.LayoutParams(-1,-1));
        img=new ImageView(this); img.setScaleType(ImageView.ScaleType.FIT_CENTER); img.setBackgroundColor(CARD);
        mediaWrap.addView(img, new FrameLayout.LayoutParams(-1,-1));
        texView=new TextureView(this); texView.setVisibility(View.GONE);
        mediaWrap.addView(texView, new FrameLayout.LayoutParams(-1,-1));
        texView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener(){
            public void onSurfaceTextureAvailable(SurfaceTexture st,int w,int h){ if(wantPlay) startPlayer(); }
            public void onSurfaceTextureSizeChanged(SurfaceTexture st,int w,int h){ adjustTexture(); }
            public boolean onSurfaceTextureDestroyed(SurfaceTexture st){ stopVideo(); return true; }
            public void onSurfaceTextureUpdated(SurfaceTexture st){}
        });
        labKeep=label("← 保留",KEEP,Gravity.TOP|Gravity.END);
        labDel=label("待删 →",DELETE,Gravity.TOP|Gravity.START);
        labFav=label("↑ 收藏",FAV,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        labPrev=label("↓ 上一张",ICE,Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        playBtn=new ImageView(this); playBtn.setImageResource(R.drawable.ic_play);
        playBtn.setPadding(dp(22),dp(22),dp(22),dp(22));
        playBtn.setScaleType(ImageView.ScaleType.FIT_CENTER);
        playBtn.setBackground(glass(0xA023303E,36));
        cardWrap.addView(playBtn,new FrameLayout.LayoutParams(dp(72),dp(72),Gravity.CENTER));
        playBtn.setClickable(false);
        // in-card video controls: progress + time + mute (glass bar)
        videoBar=new LinearLayout(this); videoBar.setOrientation(LinearLayout.HORIZONTAL);
        videoBar.setGravity(Gravity.CENTER_VERTICAL);
        videoBar.setBackground(glass(0xDA202B36,18)); videoBar.setPadding(dp(12),dp(2),dp(4),dp(2));
        timeLab=tv("0:00 / 0:00",12,Color.WHITE);
        seekBar=new SeekBar(this);
        seekBar.setProgressTintList(ColorStateList.valueOf(ICE)); seekBar.setThumbTintList(ColorStateList.valueOf(ICE));
        seekBar.setProgressBackgroundTintList(ColorStateList.valueOf(0x48FFFFFF));
        seekBar.setContentDescription("视频播放进度");
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar sb,int prog,boolean fromUser){
                if(fromUser&&mp!=null&&mpReady){ try{ mp.seekTo(prog); videoDone=false; }catch(Exception e){} } }
            public void onStartTrackingTouch(SeekBar sb){}
            public void onStopTrackingTouch(SeekBar sb){}
        });
        muteBtn=new ImageView(this); muteBtn.setImageResource(R.drawable.ic_volume);
        muteBtn.setPadding(dp(12),dp(12),dp(12),dp(12)); muteBtn.setContentDescription("静音或取消静音");
        muteBtn.setScaleType(ImageView.ScaleType.FIT_CENTER);
        muteBtn.setOnClickListener(v->{ muted=!muted;
            muteBtn.setImageResource(muted?R.drawable.ic_volume_off:R.drawable.ic_volume);
            if(mp!=null){ try{ mp.setVolume(muted?0:1,muted?0:1); }catch(Exception e){} } });
        videoBar.addView(timeLab);
        videoBar.addView(seekBar,new LinearLayout.LayoutParams(0,-2,1));
        videoBar.addView(muteBtn,new LinearLayout.LayoutParams(dp(48),dp(48)));
        FrameLayout.LayoutParams vbl=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        vbl.setMargins(dp(12),0,dp(12),dp(12));
        cardWrap.addView(videoBar,vbl);
        videoBar.setVisibility(View.GONE);
        emptyTxt=tv("正在读取相册…",16,SUB); emptyTxt.setGravity(Gravity.CENTER); emptyTxt.setVisibility(View.VISIBLE); emptyTxt.setPadding(dp(20),0,dp(20),0);
        cardWrap.addView(emptyTxt,new FrameLayout.LayoutParams(-1,-1));
        GradientDrawable frame=solid(Color.TRANSPARENT,26); frame.setStroke(Math.max(1,dp(1)),0x45FFFFFF);
        cardWrap.setForeground(frame);
        LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(-1,0,1); cl.topMargin=dp(8); cl.bottomMargin=dp(8);
        root.addView(cardWrap,cl);
        // Metadata: left-aligned album, right-aligned position, separate low-emphasis details.
        LinearLayout meta=new LinearLayout(this); meta.setOrientation(LinearLayout.VERTICAL);
        meta.setPadding(dp(12),dp(8),dp(12),dp(8)); meta.setBackground(glass(0x19FFFFFF,16));
        LinearLayout metaRow=new LinearLayout(this); metaRow.setGravity(Gravity.CENTER_VERTICAL);
        mediaTitle=tv("相册",14,WHITE); mediaTitle.setTypeface(Typeface.DEFAULT_BOLD); singleLine(mediaTitle);
        mediaIndex=tv("—",12,ICE); singleLine(mediaIndex);
        metaRow.addView(mediaTitle,new LinearLayout.LayoutParams(0,-2,1));
        metaRow.addView(mediaIndex); meta.addView(metaRow);
        info=tv("",12,SUB); singleLine(info); info.setPadding(0,dp(3),0,0); meta.addView(info);
        root.addView(meta);
        TextView hint=tv("← 保留   ↑ 收藏   → 待删   ↓ 上一张",11,SUB);
        hint.setGravity(Gravity.CENTER); hint.setPadding(0,dp(5),0,dp(2)); root.addView(hint);
        // albums glass capsules
        HorizontalScrollView hsv=new HorizontalScrollView(this); hsv.setHorizontalScrollBarEnabled(false);
        albumBar=new LinearLayout(this); albumBar.setOrientation(LinearLayout.HORIZONTAL);
        hsv.addView(albumBar);
        LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(-1,-2); hl.topMargin=dp(4); root.addView(hsv,hl);
        // floating glass bottom bar
        LinearLayout bot=new LinearLayout(this); bot.setOrientation(LinearLayout.HORIZONTAL);
        bot.setBackground(glass(0x32DAE9F5,23)); bot.setPadding(dp(5),dp(5),dp(5),dp(5));
        bot.setElevation(dp(4));
        Button bUndo=actionButton("撤销",R.drawable.ic_undo,WHITE,0x18FFFFFF,"撤销上一步");
        Button bKeep=actionButton("保留",R.drawable.ic_check,KEEP,0x303DDC99,"保留当前文件");
        Button bFav=actionButton("收藏",R.drawable.ic_heart,FAV,0x30E8B452,"收藏当前文件");
        Button bDel=actionButton("待删",R.drawable.ic_x,DELETE,0x30F77C87,"加入待删列表");
        for(Button bb:new Button[]{bUndo,bKeep,bFav,bDel}){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(60),1);
            lp.leftMargin=dp(3); lp.rightMargin=dp(3); bot.addView(bb,lp);
        }
        bUndo.setOnClickListener(v->{ if(!animating) undo(); });
        bKeep.setOnClickListener(v->animateOut(-1,0,()->doKeep()));
        bFav.setOnClickListener(v->animateOut(0,-1,()->doFavorite()));
        bDel.setOnClickListener(v->animateOut(1,0,()->doDeleteMark()));
        LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(-1,-2); blp.topMargin=dp(7); root.addView(bot,blp);
        setContentView(rootF); rootF.requestApplyInsets();
        cardWrap.setOnTouchListener((v,e)->onTouch(e));
        updateChips();
    }
    void updateChips(){
        for(Button c:filterChips){
            boolean sel=filter.equals(c.getTag());
            c.setBackground(sel?selectedGlass(15):touchGlass(0x16FFFFFF,15));
            c.setTextColor(sel?INK:SUB);
            c.setTypeface(sel?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        }
    }
    void rebuildChips(){
        chipBar.removeAllViews(); filterChips.clear();
        String[] fs = videoMode? new String[]{"全部","未整理","大文件"}
                               : new String[]{"全部","未整理","截图","大文件"};
        boolean valid=false; for(String f:fs) if(f.equals(filter)) valid=true;
        if(!valid) filter="全部";
        for(String f:fs){
            Button c=btn(f); c.setTextSize(14); c.setTag(f);
            c.setPadding(dp(14),0,dp(14),0);
            c.setOnClickListener(v->{ if(!animating){ filter=f; applyFilter(); } });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(48)); lp.rightMargin=dp(6);
            filterChips.add(c); chipBar.addView(c,lp);
        }
        updateChips();
    }
    void updateModeBtns(){
        modePhotoBtn.setBackground(videoMode?transparentTouch(16):selectedGlass(16));
        modePhotoBtn.setTextColor(videoMode?SUB:INK);
        modePhotoBtn.setTypeface(videoMode?Typeface.DEFAULT:Typeface.DEFAULT_BOLD);
        modeVideoBtn.setBackground(videoMode?selectedGlass(16):transparentTouch(16));
        modeVideoBtn.setTextColor(videoMode?INK:SUB);
        modeVideoBtn.setTypeface(videoMode?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        tintBtnIcon(modePhotoBtn,videoMode?SUB:INK);
        tintBtnIcon(modeVideoBtn,videoMode?INK:SUB);
    }
    void setMode(boolean video){
        if(video==videoMode||animating) return;
        stopVideo(); videoMode=video;
        sp.edit().putBoolean("videoMode",video).apply();
        undoStack.clear();
        rebuildChips(); updateModeBtns(); applyFilter();
    }
    // ---------- in-card video ----------
    void togglePlay(){
        Item it=cur(); if(it==null||!it.video) return;
        if(mp!=null&&mpReady){
            try{
                if(mp.isPlaying()){ mp.pause(); setPlayIcon(R.drawable.ic_play); playBtn.setVisibility(View.VISIBLE); }
                else { if(videoDone){ mp.seekTo(0); videoDone=false; }
                    mp.start(); playBtn.setVisibility(View.GONE); }
            }catch(Exception e){}
            return;
        }
        wantPlay=true; setPlayIcon(R.drawable.ic_loading); playBtn.setVisibility(View.VISIBLE);
        texView.setVisibility(View.VISIBLE);
        if(texView.isAvailable()) startPlayer();
    }
    void startPlayer(){
        Item it=cur(); if(it==null||!it.video||mp!=null) return;
        try{
            mp=new MediaPlayer(); mpReady=false; videoDone=false;
            mp.setDataSource(this,it.uri);
            mp.setSurface(new Surface(texView.getSurfaceTexture()));
            mp.setOnPreparedListener(m->{
                mpReady=true; adjustTexture();
                try{ m.setVolume(muted?0:1,muted?0:1); }catch(Exception e){}
                if(wantPlay){ m.start(); playBtn.setVisibility(View.GONE); }
                uiHandler.removeCallbacks(progressTick); uiHandler.post(progressTick);
            });
            mp.setOnCompletionListener(m->{ videoDone=true;
                setPlayIcon(R.drawable.ic_replay); playBtn.setVisibility(View.VISIBLE); });
            mp.setOnErrorListener((m,w,e)->{ toast("这个视频播不了"); stopVideo();
                setPlayIcon(R.drawable.ic_play); playBtn.setVisibility(View.VISIBLE); return true; });
            mp.prepareAsync();
        }catch(Exception e){ toast("这个视频播不了"); stopVideo();
            setPlayIcon(R.drawable.ic_play); playBtn.setVisibility(View.VISIBLE); }
    }
    void adjustTexture(){
        if(mp==null||texView.getWidth()==0) return;
        int vw,vh; try{ vw=mp.getVideoWidth(); vh=mp.getVideoHeight(); }catch(Exception e){ return; }
        if(vw<=0||vh<=0) return;
        float viewW=texView.getWidth(), viewH=texView.getHeight();
        float scale=Math.min(viewW/vw,viewH/vh);
        float sx=vw*scale/viewW, sy=vh*scale/viewH;
        Matrix m=new Matrix();
        m.setScale(sx,sy,viewW/2f,viewH/2f);
        texView.setTransform(m);
    }
    void stopVideo(){
        wantPlay=false; mpReady=false; videoDone=false;
        uiHandler.removeCallbacks(progressTick);
        if(mp!=null){ try{ mp.stop(); }catch(Exception e){}
            try{ mp.release(); }catch(Exception e){} mp=null; }
        if(texView!=null) texView.setVisibility(View.GONE);
        if(playBtn!=null) setPlayIcon(R.drawable.ic_play);
    }
    @Override protected void onPause(){ super.onPause();
        if(mp!=null&&mpReady){ try{ if(mp.isPlaying()){ mp.pause();
            setPlayIcon(R.drawable.ic_play); playBtn.setVisibility(View.VISIBLE); } }catch(Exception e){} } }
    TextView label(String s,int color,int grav){
        TextView t=tv(s,18,INK); t.setTypeface(Typeface.DEFAULT_BOLD); t.setAlpha(0);
        t.setBackground(solid(color,16));
        t.setPadding(dp(18),dp(8),dp(18),dp(8));
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2,grav);
        lp.setMargins(dp(16),dp(16),dp(16),dp(16));
        cardWrap.addView(t,lp); return t;
    }
    void toast(String s){ Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); }
    Item cur(){ return (idx>=0&&idx<list.size())?list.get(idx):null; }

    // ---------- data ----------
    void load(){
        new Thread(()->{
            List<Item> tmp=new ArrayList<>();
            query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,false,tmp);
            query(MediaStore.Video.Media.EXTERNAL_CONTENT_URI,true,tmp);
            Collections.sort(tmp,(a,b)->Long.compare(b.date,a.date));
            runOnUiThread(()->{ all.clear(); all.addAll(tmp);
                pendingDelete.retainAll(idsOf(all));
                buildAlbums(); applyFilter(); });
        }).start();
    }
    Set<Long> idsOf(List<Item> l){ Set<Long> s=new HashSet<>(); for(Item i:l)s.add(i.id); return s; }
    void query(Uri base,boolean video,List<Item> out){
        String[] cols={MediaStore.MediaColumns._ID,MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_ADDED,MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
            Build.VERSION.SDK_INT>=29?MediaStore.MediaColumns.RELATIVE_PATH:MediaStore.MediaColumns.DATA,
            video?MediaStore.Video.Media.DURATION:MediaStore.MediaColumns.MIME_TYPE,
            Build.VERSION.SDK_INT>=30?MediaStore.MediaColumns.IS_FAVORITE:MediaStore.MediaColumns.MIME_TYPE};
        try(Cursor c=getContentResolver().query(base,cols,null,null,MediaStore.MediaColumns.DATE_ADDED+" DESC")){
            if(c==null) return;
            while(c.moveToNext()){
                Item it=new Item(); it.video=video; it.id=c.getLong(0);
                it.uri=ContentUris.withAppendedId(base,it.id);
                it.name=c.getString(1); it.date=c.getLong(2); it.size=c.getLong(3);
                it.bucket=c.getString(4); if(it.bucket==null) it.bucket="其他";
                it.relPath=c.getString(5);
                if(video) it.duration=c.getLong(6);
                if(Build.VERSION.SDK_INT>=30) it.favorite=c.getInt(7)!=0;
                out.add(it);
                if(it.relPath!=null&&!bucketPath.containsKey(it.bucket)) bucketPath.put(it.bucket,it.relPath);
            }
        }catch(Exception e){}
    }
    void buildAlbums(){
        albumBar.removeAllViews();
        Button add=btn("新相册"); setBtnIcon(add,R.drawable.ic_plus,ICE); add.setPadding(dp(12),0,dp(12),0);
        add.setTextSize(13); add.setTextColor(ICE); add.setOnClickListener(v->{ if(!animating) newAlbum(); });
        albumBar.addView(add,new LinearLayout.LayoutParams(-2,dp(48)));
        for(String name: bucketPath.keySet()){
            Button b=btn(name); setBtnIcon(b,R.drawable.ic_folder,SUB); b.setPadding(dp(12),0,dp(12),0);
            b.setTextSize(13); b.setMaxWidth(dp(176)); b.setContentDescription("移至相册 "+name);
            b.setOnClickListener(v->{ if(!animating) moveToAlbum(name,bucketPath.get(name)); });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(48)); lp.leftMargin=dp(6);
            albumBar.addView(b,lp);
        }
    }
    void applyFilter(){
        list=new ArrayList<>();
        for(Item it:all){
            if(it.video!=videoMode) continue;
            if(pendingDelete.contains(it.id)) continue;
            boolean ok;
            switch(filter){
                case "截图": ok=it.bucket.toLowerCase().contains("screenshot")||it.bucket.contains("截图"); break;
                case "大文件": ok=it.size>10L*1024*1024; break;
                case "未整理": ok=!processed.contains(it.id); break;
                default: ok=true;
            }
            if(ok) list.add(it);
        }
        idx=0;
        // skip processed in 全部 view to resume where left off
        if(filter.equals("全部")) while(idx<list.size()&&processed.contains(list.get(idx).id)) idx++;
        if(idx>=list.size()) idx=Math.max(0,list.size()-1);
        show();
    }
    void showFilter(){
        String[] opts=videoMode?new String[]{"全部","未整理","大文件"}
                               :new String[]{"全部","未整理","截图","大文件"};
        new AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle("筛选").setItems(opts,(d,w)->{ filter=opts[w]; applyFilter(); }).show();
    }
    void show(){
        stopVideo();
        resetCard();
        int done=0,total=0;
        for(Item i:all){ if(i.video!=videoMode) continue; total++;
            if(processed.contains(i.id)) done++; }
        int pct=total==0?0:done*100/total;
        updateChips();
        progress.setText("已整理 "+done+" / "+total+" · "+pct+"%");
        organizedProgress.setProgress(pct);
        badge.setText(pendingDelete.isEmpty()?"":String.valueOf(pendingDelete.size()));
        badge.setVisibility(pendingDelete.isEmpty()?View.GONE:View.VISIBLE);
        Item it=cur();
        if(it==null){
            img.setTag(null); img.setImageBitmap(null); bgImg.setImageBitmap(null); playBtn.setVisibility(View.GONE);
            videoBar.setVisibility(View.GONE);
            emptyTxt.setVisibility(View.VISIBLE);
            emptyTxt.setText(total==0?(videoMode?"相册里没有视频":"相册里没有照片"):"这一类都整理完了");
            emptyTxt.setOnClickListener(null); mediaTitle.setText("暂无文件"); mediaIndex.setText("—"); info.setText("可切换照片、视频或其他筛选"); return;
        }
        emptyTxt.setVisibility(View.GONE);
        setPlayIcon(R.drawable.ic_play);
        playBtn.setVisibility(it.video?View.VISIBLE:View.GONE);
        videoBar.setVisibility(it.video?View.VISIBLE:View.GONE);
        if(it.video){ seekBar.setMax((int)Math.max(1,it.duration)); seekBar.setProgress(0);
            timeLab.setText("0:00 / "+fmtDur(it.duration)); }
        String date=new SimpleDateFormat("yyyy-MM-dd",Locale.CHINA).format(new Date(it.date*1000));
        mediaTitle.setText(it.bucket+(it.favorite?" · 已收藏":""));
        mediaIndex.setText((idx+1)+" / "+list.size());
        info.setText(date+"  ·  "+fmtSize(it.size)+(it.video?"  ·  "+fmtDur(it.duration):""));
        // Never leave the previous file displayed while the next file decodes.
        img.setImageBitmap(null); curBmp=null; loadThumb(it,img);
    }
    String fmtSize(long s){ if(s>1024*1024) return String.format(Locale.CHINA,"%.1fMB",s/1048576f);
        return (s/1024)+"KB"; }
    String fmtDur(long ms){ long sec=ms/1000; return (sec/60)+":"+String.format("%02d",sec%60); }
    void loadThumb(Item it,ImageView target){ loadImage(it,target,target==img); }
    void loadImage(Item it,ImageView target,boolean hi){
        target.setTag(it.id);
        if(hi){
            Bitmap cached;
            synchronized(bmpCache){ cached=bmpCache.get(it.id); }
            if(cached!=null&&!cached.isRecycled()){ setMain(it,cached); preload(); return; }
            // quick thumbnail first so card is never blank, then swap HD
            new Thread(()->{
                Bitmap th=null;
                try{ if(Build.VERSION.SDK_INT>=29)
                    th=getContentResolver().loadThumbnail(it.uri,new Size(540,540),null); }catch(Exception e){}
                final Bitmap fth=th;
                if(fth!=null) runOnUiThread(()->{
                    if(target.getTag()!=null&&target.getTag().equals(it.id)&&curBmp==null) target.setImageBitmap(fth); });
            }).start();
        }
        new Thread(()->{
            Bitmap bmp=decode(it,hi);
            if(bmp==null) return;
            if(hi) synchronized(bmpCache){ bmpCache.put(it.id,bmp); }
            runOnUiThread(()->{
                if(target.getTag()==null||!target.getTag().equals(it.id)) return;
                if(hi){ setMain(it,bmp); preload(); }
                else target.setImageBitmap(bmp);
            });
        }).start();
    }
    void setMain(Item it,Bitmap bmp){
        curBmp=bmp; img.setImageBitmap(bmp);
        new Thread(()->{ Bitmap bl=blur(bmp);
            runOnUiThread(()->{ if(cur()!=null&&cur().id==it.id){
                Bitmap old=bgBmp; bgBmp=bl; bgImg.setImageBitmap(bl);
                if(old!=null&&old!=bl&&!old.isRecycled()) old.recycle(); } });
        }).start();
    }
    void preload(){
        for(int d:new int[]{1,-1}){
            int i=idx+d; if(i<0||i>=list.size()) continue;
            Item n=list.get(i);
            synchronized(bmpCache){ if(bmpCache.containsKey(n.id)) continue; }
            new Thread(()->{ Bitmap b=decode(n,true);
                if(b!=null) synchronized(bmpCache){ bmpCache.put(n.id,b); } }).start();
        }
    }
    Bitmap decode(Item it,boolean hi){
        try{
            if(it.video){
                if(Build.VERSION.SDK_INT>=29)
                    return getContentResolver().loadThumbnail(it.uri,
                        hi?new Size(1080,1920):new Size(360,360),null);
                return null;
            }
            int targetW=hi?Math.min(getResources().getDisplayMetrics().widthPixels,1440):360;
            BitmapFactory.Options bo=new BitmapFactory.Options(); bo.inJustDecodeBounds=true;
            try(InputStream in=getContentResolver().openInputStream(it.uri)){
                BitmapFactory.decodeStream(in,null,bo); }
            int sample=1;
            while(bo.outWidth/(sample*2)>=targetW||bo.outHeight/(sample*2)>=targetW*2) sample*=2;
            BitmapFactory.Options o=new BitmapFactory.Options(); o.inSampleSize=sample;
            Bitmap bmp;
            try(InputStream in=getContentResolver().openInputStream(it.uri)){
                bmp=BitmapFactory.decodeStream(in,null,o); }
            if(bmp==null) return null;
            // apply EXIF rotation (loadThumbnail did this for us before)
            try(InputStream in=getContentResolver().openInputStream(it.uri)){
                int ori=new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,1);
                int deg=ori==6?90:ori==3?180:ori==8?270:0;
                if(deg!=0){ Matrix m=new Matrix(); m.postRotate(deg);
                    Bitmap r=Bitmap.createBitmap(bmp,0,0,bmp.getWidth(),bmp.getHeight(),m,true);
                    if(r!=bmp) bmp.recycle(); bmp=r; }
            }catch(Exception e){}
            return bmp;
        }catch(Exception e){ return null; }
    }
    Bitmap blur(Bitmap src){
        try{
            int w=48, h=Math.max(1,48*src.getHeight()/Math.max(1,src.getWidth()));
            Bitmap small=Bitmap.createScaledBitmap(src,w,h,true);
            Bitmap out=small.copy(Bitmap.Config.ARGB_8888,true);
            int[] px=new int[w*h]; out.getPixels(px,0,w,0,0,w,h);
            for(int pass=0;pass<2;pass++){
                int[] cp=px.clone();
                for(int y=0;y<h;y++) for(int x=0;x<w;x++){
                    int r=0,g=0,b=0,n=0;
                    for(int dy=-2;dy<=2;dy++) for(int dx=-2;dx<=2;dx++){
                        int xx=x+dx, yy=y+dy;
                        if(xx<0||yy<0||xx>=w||yy>=h) continue;
                        int c=cp[yy*w+xx]; r+=Color.red(c); g+=Color.green(c); b+=Color.blue(c); n++;
                    }
                    px[y*w+x]=Color.rgb(r/n,g/n,b/n);
                }
            }
            out.setPixels(px,0,w,0,0,w,h); return out;
        }catch(Exception e){ return src; }
    }
    void saveState(){
        Set<String> p=new HashSet<>(); for(Long l:processed)p.add(String.valueOf(l));
        Set<String> d=new HashSet<>(); for(Long l:pendingDelete)d.add(String.valueOf(l));
        sp.edit().putStringSet("processed",p).putStringSet("pending",d).apply();
    }

    // ---------- actions ----------
    void doKeep(){ Item it=cur(); if(it==null)return;
        undoStack.push(new Act(0,idx,it.id)); processed.add(it.id); saveState();
        if(idx<list.size()-1) idx++; show(); }
    void doDeleteMark(){ Item it=cur(); if(it==null)return;
        undoStack.push(new Act(1,idx,it.id)); pendingDelete.add(it.id); processed.add(it.id); saveState();
        list.remove(idx); if(idx>=list.size()) idx=Math.max(0,list.size()-1); show();
        toast("已加入待删，点右上垃圾桶复查"); }
    void doPrev(){ if(idx>0){ idx--; show(); } }
    void doFavorite(){ Item it=cur(); if(it==null)return;
        undoStack.push(new Act(2,idx,it.id));
        if(Build.VERSION.SDK_INT>=30){
            ContentValues cv=new ContentValues(); cv.put(MediaStore.MediaColumns.IS_FAVORITE, it.favorite?0:1);
            try{ getContentResolver().update(it.uri,cv,null,null); it.favorite=!it.favorite;
                toast(it.favorite?"已收藏":"已取消收藏"); }
            catch(android.app.RecoverableSecurityException e){
                try{ startIntentSenderForResult(e.getUserAction().getActionIntent().getIntentSender(),REQ_WRITE,null,0,0,0); }
                catch(Exception ex){ toast("收藏需要系统授权"); } }
            catch(Exception e){ toast("收藏失败"); }
        } else toast("收藏需要 Android 11 以上");
        processed.add(it.id); saveState();
        if(idx<list.size()-1) idx++; show();
    }
    void undo(){
        if(undoStack.isEmpty()){ toast("没有可撤销的"); return; }
        Act a=undoStack.pop();
        if(a.type==1){ pendingDelete.remove(a.id); applyFilterKeepIndex(a); }
        else { processed.remove(a.id); idx=Math.min(a.index,Math.max(0,list.size()-1)); }
        saveState(); show();
    }
    void applyFilterKeepIndex(Act a){
        String f=filter; applyFilter();
        for(int i=0;i<list.size();i++) if(list.get(i).id==a.id){ idx=i; break; }
    }
    // ---------- gesture ----------
    // 左滑保留 · 上滑收藏 · 右滑删除 · 下滑上一张
    void endVelocity(){ if(velocity!=null){ velocity.recycle(); velocity=null; } }
    void allowParentIntercept(boolean allow){
        ViewParent parent=cardWrap.getParent();
        if(parent!=null) parent.requestDisallowInterceptTouchEvent(!allow);
    }
    boolean onTouch(MotionEvent e){
        if(cur()==null||animating) return true;
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                downX=e.getX(); downY=e.getY(); dragging=true;
                mediaWrap.animate().cancel();
                endVelocity(); velocity=VelocityTracker.obtain(); velocity.addMovement(e);
                allowParentIntercept(false);
                return true;
            case MotionEvent.ACTION_MOVE: {
                if(!dragging) return true;
                if(velocity!=null) velocity.addMovement(e);
                float dx=e.getX()-downX, dy=e.getY()-downY;
                mediaWrap.setTranslationX(dx); mediaWrap.setTranslationY(dy);
                mediaWrap.setRotation(dx/40f);
                float th=dp(70);
                boolean vertical=Math.abs(dy)*1.25f>=Math.abs(dx);
                labKeep.setAlpha(vertical?0:clamp(-dx/th)); labDel.setAlpha(vertical?0:clamp(dx/th));
                labFav.setAlpha(vertical?clamp(-dy/th):0); labPrev.setAlpha(vertical?clamp(dy/th):0);
                return true;
            }
            case MotionEvent.ACTION_UP: {
                if(!dragging){ endVelocity(); allowParentIntercept(true); resetCard(); return true; }
                dragging=false; allowParentIntercept(true);
                float dx=e.getX()-downX, dy=e.getY()-downY;
                float vx=0, vy=0;
                if(velocity!=null){ velocity.addMovement(e);
                    velocity.computeCurrentVelocity(1000);
                    vx=velocity.getXVelocity(); vy=velocity.getYVelocity(); }
                endVelocity();
                if(Math.abs(dx)<dp(12)&&Math.abs(dy)<dp(12)){
                    resetCard();
                    Item it=cur(); if(it!=null&&it.video) togglePlay();
                    return true;
                }
                float th=dp(70), fling=dp(650), minDisp=dp(24);
                boolean vertical=Math.abs(dy)*1.25f>=Math.abs(dx); // 方向宽容：偏斜上滑也算上滑
                if(vertical){
                    if(dy<-th||(dy<-minDisp&&vy<-fling)) animateOut(0,-1,()->doFavorite());
                    else if(dy>th||(dy>minDisp&&vy>fling)) animateOut(0,1,()->doPrev());
                    else resetCard();
                } else {
                    if(dx<-th||(dx<-minDisp&&vx<-fling)) animateOut(-1,0,()->doKeep());
                    else if(dx>th||(dx>minDisp&&vx>fling)) animateOut(1,0,()->doDeleteMark());
                    else resetCard();
                }
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_POINTER_DOWN:
                dragging=false; endVelocity(); allowParentIntercept(true);
                resetCard();
                return true;
        }
        return false;
    }
    float clamp(float v){ return Math.max(0,Math.min(1,v)); }
    void resetCard(){
        mediaWrap.animate().translationX(0).translationY(0).rotation(0).setDuration(180).start();
        labKeep.setAlpha(0); labDel.setAlpha(0); labFav.setAlpha(0); labPrev.setAlpha(0);
    }
    void animateOut(int dirX,int dirY,Runnable then){
        if(animating||cur()==null) return;
        animating=true;
        labKeep.setAlpha(0); labDel.setAlpha(0); labFav.setAlpha(0); labPrev.setAlpha(0);
        stopVideo();
        mediaWrap.animate().translationX(dirX*cardWrap.getWidth()).translationY(dirY*cardWrap.getHeight())
            .rotation(dirX*12).setDuration(200)
            .withEndAction(()->{ mediaWrap.setTranslationX(0); mediaWrap.setTranslationY(0);
                mediaWrap.setRotation(0); animating=false; then.run(); })
            .start();
    }
    // ---------- trash review ----------
    void showTrash(){
        if(pendingDelete.isEmpty()){ toast("待删列表是空的"); return; }
        List<Item> items=new ArrayList<>();
        for(Item i:all) if(pendingDelete.contains(i.id)) items.add(i);
        GridView gv=new GridView(this); gv.setNumColumns(3); gv.setPadding(dp(8),dp(8),dp(8),dp(8)); gv.setHorizontalSpacing(dp(6)); gv.setVerticalSpacing(dp(6));
        BaseAdapter ad=new BaseAdapter(){
            public int getCount(){return items.size();}
            public Object getItem(int p){return items.get(p);}
            public long getItemId(int p){return items.get(p).id;}
            public View getView(int p,View v,ViewGroup parent){
                ImageView iv=v instanceof ImageView?(ImageView)v:new ImageView(MainActivity.this);
                iv.setLayoutParams(new GridView.LayoutParams(-1,dp(110)));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setBackground(glass(0x33FFFFFF,16)); iv.setClipToOutline(true);
                iv.setOutlineProvider(new ViewOutlineProvider(){
                    public void getOutline(View vv,Outline o){ o.setRoundRect(0,0,vv.getWidth(),vv.getHeight(),dp(16)); }});
                loadThumb(items.get(p),iv); return iv;
            }
        };
        gv.setAdapter(ad);
        AlertDialog dlg=new AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("待删 "+items.size()+" 项 · 点选可恢复")
            .setView(gv)
            .setNegativeButton("取消",null)
            .setPositiveButton("确认删除", (d,w)->confirmTrash(items))
            .create();
        gv.setOnItemClickListener((parent,v,p,id)->{
            pendingDelete.remove(items.get(p).id); items.remove(p); saveState();
            ad.notifyDataSetChanged(); dlg.setTitle("待删 "+items.size()+" 项 · 点选可恢复");
            applyFilter();
        });
        dlg.show(); styleDialog(dlg);
        dlg.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(DELETE);
    }
    void confirmTrash(List<Item> items){
        if(items.isEmpty()) return;
        List<Uri> uris=new ArrayList<>(); for(Item i:items) uris.add(i.uri);
        if(Build.VERSION.SDK_INT>=30){
            try{
                PendingIntent pi=MediaStore.createTrashRequest(getContentResolver(),uris,true);
                startIntentSenderForResult(pi.getIntentSender(),REQ_TRASH,null,0,0,0);
            }catch(Exception e){ toast("无法发起删除："+e.getMessage()); }
        } else {
            int n=0;
            for(Uri u:uris){ try{ n+=getContentResolver().delete(u,null,null); }catch(Exception e){} }
            pendingDelete.clear(); saveState(); load(); toast("已删除 "+n+" 张");
        }
    }
    @Override protected void onActivityResult(int rc,int result,Intent data){
        super.onActivityResult(rc,result,data);
        if(rc==REQ_TRASH){
            if(result==RESULT_OK){ pendingDelete.clear(); saveState(); toast("已移入回收站"); }
            else toast("已取消删除");
            load();
        } else if(rc==REQ_WRITE){
            if(result==RESULT_OK&&pendingMoveUri!=null) doMove(pendingMoveUri,pendingMovePath,pendingMoveId);
            pendingMoveUri=null;
        }
    }
    // ---------- albums ----------
    void newAlbum(){
        EditText et=new EditText(this); et.setHint("相册名字"); et.setTextColor(Color.WHITE);
        et.setHintTextColor(0x8CFFFFFF); et.setBackground(glass(0x26FFFFFF,16));
        et.setPadding(dp(16),dp(12),dp(16),dp(12));
        AlertDialog dlg=new AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle("新建相册并移入当前文件").setView(et)
            .setNegativeButton("取消",null)
            .setPositiveButton("创建",(d,w)->{
                String name=et.getText().toString().trim();
                if(name.isEmpty()){ toast("名字不能为空"); return; }
                Item curIt=cur();
                moveToAlbum(name,(curIt!=null&&curIt.video?"Movies/":"Pictures/")+name+"/");
            }).show(); styleDialog(dlg);
    }
    void moveToAlbum(String name,String path){
        Item it=cur(); if(it==null){ toast("没有当前照片"); return; }
        if(path==null) path="Pictures/"+name+"/";
        if(Build.VERSION.SDK_INT>=30){
            pendingMoveUri=it.uri; pendingMovePath=path; pendingMoveId=it.id;
            try{
                PendingIntent pi=MediaStore.createWriteRequest(getContentResolver(),
                    Collections.singletonList(it.uri));
                startIntentSenderForResult(pi.getIntentSender(),REQ_WRITE,null,0,0,0);
            }catch(Exception e){ doMove(it.uri,path,it.id); }
        } else doMove(it.uri,path,it.id);
    }
    void doMove(Uri uri,String path,long id){
        if(Build.VERSION.SDK_INT<29){ toast("移动相册需要 Android 10 以上"); return; }
        ContentValues cv=new ContentValues(); cv.put(MediaStore.MediaColumns.RELATIVE_PATH,path);
        try{
            int n=getContentResolver().update(uri,cv,null,null);
            if(n>0){ toast("已移到相册"); processed.add(id); saveState(); load(); }
            else toast("移动失败");
        }catch(Exception e){ toast("移动失败："+e.getMessage()); }
    }
    void showSettings(){
        AlertDialog dlg=new AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert).setTitle("滑滑相册 · 设置")
            .setItems(new String[]{"重置整理进度","清空待删列表","关于"},(d,w)->{
                if(w==0){ processed.clear(); undoStack.clear(); saveState(); applyFilter(); toast("进度已重置"); }
                else if(w==1){ pendingDelete.clear(); saveState(); applyFilter(); toast("待删已清空"); }
                else toast("滑滑相册 v1.0.6 · 自己用的相册整理工具");
            }).show(); styleDialog(dlg);
    }
}
