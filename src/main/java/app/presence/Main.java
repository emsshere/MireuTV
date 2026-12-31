package app.presence;
import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.Locale;

public class Main extends Activity {
    int BG=0xff0a0e19;
    static final int PANEL=0xff151b2b,LINE=0xff293145,WHITE=0xfff4f6ff,
        SOFT=0xffb3bed4,MINT=0xff86f1d4,LILAC=0xffc1b6ff,ROSE=0xffffb1bd;
    private static final int POST_REQUEST=54;
    private boolean resumed,waitingForPermission,startWhenResumed;
    private String pendingAccount="";
    Handler h=new Handler(Looper.getMainLooper());
    LinearLayout root,hero,share,head,accountLink;
    LinearLayout[] pages=new LinearLayout[4],tabs=new LinearLayout[4];
    ScrollView[] scrolls=new ScrollView[4];
    TextView[] captions=new TextView[4];
    Glyph[] icons=new Glyph[4];
    TextView title,sub,state,result,access,identity,handle,badge,detail,elapsed,remaining,initial;
    Button settings,toggle,notificationSettings,login,forget,step;
    Switch motion,browse;
    Button usage,browseLine;
    TextView browseInfo;
    ImageView cover;
    ProgressBar bar;
    ImageView logo;
    static final int[] APP_IDS={Policy.NUVIO,Policy.STREMIO};
    static final int[] APP_ICONS={R.drawable.app_nuvio,R.drawable.app_stremio};
    final LinearLayout[] players=new LinearLayout[APP_IDS.length];
    final TextView[] checks=new TextView[APP_IDS.length];
    LinearLayout autoRow;
    Switch autoSwitch;
    TextView detectionHint;
    Dusk sky;
    LinearLayout devices;
    Button[] colors=new Button[3];
    FrameLayout scene;
    int page;
    boolean connected,linked;
    Bitmap shown;
    int dp(int n){return Math.round(getResources().getDisplayMetrics().density*n);}
    GradientDrawable shape(int color,int radius,int border){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));
        if(border!=0)g.setStroke(Math.max(1,dp(1)),border);
        return g;
    }
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    void remote(View v){
        v.setFocusable(true);
        StateListDrawable outline=new StateListDrawable();
        GradientDrawable ring=shape(Color.TRANSPARENT,16,LILAC);
        ring.setStroke(dp(2),0xffc7a6ff);
        outline.addState(new int[]{android.R.attr.state_focused},ring);
        outline.addState(new int[]{},new ColorDrawable(Color.TRANSPARENT));
        v.setForeground(outline);
    }
    void touch(View v,int color,int r,int border){
        remote(v);
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x3086f1d4),shape(color,r,border),shape(WHITE,r,0)));
    }
    LinearLayout box(boolean horizontal){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        if(horizontal)l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    void put(LinearLayout l,View v,int w,int height,float weight,int top){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(w>0?dp(w):w,height>0?dp(height):height,weight);
        lp.topMargin=dp(top);l.addView(v,lp);
    }
    void add(LinearLayout l,View v,int top){put(l,v,-1,-2,0,top);}
    void gap(LinearLayout l,int n){put(l,new Space(this),n,1,0,0);}
    TextView text(String s,int size,int tint,boolean bold){
        TextView t=new TextView(this);t.setTextSize(size);t.setTextColor(tint);t.setText(s);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);t.setIncludeFontPadding(false);
        t.setLineSpacing(dp(2),1);return t;
    }
    TextView label(LinearLayout l,String s,int size,int ink,boolean bold,int top){
        TextView t=text(s,size,ink,bold);add(l,t,top);return t;
    }
    void section(LinearLayout l,String name){
        TextView t=label(l,name,12,SOFT,true,23);t.setLetterSpacing(.12f);t.setAccessibilityHeading(true);
    }
    LinearLayout card(LinearLayout l,int top){
        LinearLayout v=box(false);v.setBackground(shape(PANEL,22,LINE));pad(v,17,17);add(l,v,top);return v;
    }
    Button button(LinearLayout l,String s,int bg,int ink,int top){
        Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(15);
        b.setLetterSpacing(.005f);b.setTypeface(Typeface.DEFAULT_BOLD);b.setTextColor(ink);
        b.setStateListAnimator(null);touch(b,bg,15,0);pad(b,12,12);b.setMinHeight(dp(52));add(l,b,top);return b;
    }
    Glyph glyph(LinearLayout l,int kind,int size,int tint){
        Glyph g=new Glyph(this,kind,tint);put(l,g,size,size,0,0);return g;
    }
    LinearLayout row(LinearLayout l,int kind,String heading,int top){
        LinearLayout r=box(true);add(l,r,top);glyph(r,kind,21,LILAC);gap(r,12);
        put(r,text(heading,16,WHITE,true),0,-2,1,0);return r;
    }
    Switch option(LinearLayout l,int kind,String name,String desc,boolean selected){
        LinearLayout r=row(l,kind,name,0);r.setMinimumHeight(dp(48));
        Switch s=new Switch(this);s.setChecked(selected);s.setContentDescription(name);s.setShowText(false);
        int[][] states={{android.R.attr.state_checked},{}};
        s.setThumbTintList(new ColorStateList(states,new int[]{MINT,0xffc5cde0}));
        s.setTrackTintList(new ColorStateList(states,new int[]{0xff397469,0xff535f78}));
        s.setMinHeight(dp(48));put(r,s,-2,-2,0,0);
        remote(r);s.setFocusable(false);r.setOnClickListener(v->{if(s.isEnabled())s.toggle();});
        label(l,desc,14,SOFT,false,2);return s;
    }
    void divider(LinearLayout l){View line=new View(this);line.setBackgroundColor(LINE);put(l,line,-1,1,0,15);}
    boolean animate(){return motion.isChecked() && android.animation.ValueAnimator.areAnimatorsEnabled();}
    void enter(View v,int delay,int lift){
        v.setTranslationY(dp(lift));v.setAlpha(0f);
        v.animate().translationY(0).alpha(1).setStartDelay(delay).setDuration(320)
            .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }
    void select(int which,boolean transition){
        page=which;
        for(int i=0;i<4;i++){
            boolean here=i==page;
            scrolls[i].animate().cancel();
            scrolls[i].setAlpha(1);scrolls[i].setTranslationY(0);
            scrolls[i].setVisibility(here?View.VISIBLE:View.GONE);
            tabs[i].setSelected(here);
            touch(tabs[i],here?0xff493377:0,17,0);
            captions[i].setTextColor(here?WHITE:SOFT);icons[i].tint(here?WHITE:SOFT);
        }
        if(transition)render();
        if(transition && animate())enter(scrolls[which],0,6);
    }

    Updates updates;
    @SuppressWarnings("deprecation")
    void shell(){
        root=box(true);root.setBackgroundColor(BG);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(false);
        else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        root.setOnApplyWindowInsetsListener((v,in)->{
            int left=in.getSystemWindowInsetLeft(),right=in.getSystemWindowInsetRight();
            int extra=0;
            v.setPadding(left+extra,in.getSystemWindowInsetTop(),right+extra,in.getSystemWindowInsetBottom());
            return in;
        });
        root.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol)v.requestApplyInsets();});
        setContentView(root);
        LinearLayout nav=box(false);nav.setPadding(dp(24),dp(22),dp(14),dp(22));nav.setBackgroundColor(BG==Color.BLACK?BG:0xff101020);
        ScrollView rail=new ScrollView(this);rail.setFillViewport(true);rail.setBackgroundColor(BG==Color.BLACK?BG:0xff101020);rail.addView(nav);put(root,rail,206,-1,0,0);
        head=box(true);add(nav,head,0);
        logo=new ImageView(this);logo.setImageResource(R.drawable.mireu);put(head,logo,40,40,0,0);
        gap(head,6);put(head,text("MireuTV",21,0xffffda8a,true),0,-2,1,0);
        LinearLayout column=box(false);put(root,column,0,-1,1,0);
        updates=new Updates(this,column);
        FrameLayout host=new FrameLayout(this);put(column,host,-1,0,1,0);
        String[] names={"Apps","Activity","Settings","Account"};
        for(int i=0;i<4;i++){
            final int n=i;
            scrolls[i]=new ScrollView(this);scrolls[i].setVerticalScrollBarEnabled(false);
            pages[i]=box(false);pages[i].setPadding(dp(24),dp(22),dp(24),dp(28));
            scrolls[i].addView(pages[i]);host.addView(scrolls[i]);
            tabs[i]=box(true);pad(tabs[i],14,13);add(nav,tabs[i],i==0?25:5);
            icons[i]=glyph(tabs[i],i==0?Glyph.APPS:i,21,SOFT);gap(tabs[i],10);
            captions[i]=text(names[i],15,SOFT,true);put(tabs[i],captions[i],0,-2,1,0);
            tabs[i].setContentDescription(names[i]);tabs[i].setOnClickListener(v->{select(n,true);if(n==2)categories[category].requestFocus();});
        }
        divider(nav);
        LinearLayout join=box(true);pad(join,10,12);add(nav,join,12);touch(join,0xff292344,14,0);
        ImageView discord=new ImageView(this);
        try{discord.setImageDrawable(getPackageManager().getApplicationIcon("com.discord"));}
        catch(android.content.pm.PackageManager.NameNotFoundException e){discord.setImageResource(R.drawable.discord);}
        put(join,discord,26,26,0,0);gap(join,8);put(join,text("Join Discord",14,WHITE,true),0,-2,1,0);
        join.setContentDescription("Join the Mireu Discord server");
        join.setOnClickListener(v->{
            String invite="https://discord.gg/YN63Vszd6J";
            try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(invite)));}
            catch(ActivityNotFoundException e){dialogBuilder().setTitle("Join Discord")
                .setMessage("Open this link on your phone\n"+invite).setPositiveButton("OK",null).show();}
        });
        put(nav,new Space(this),-1,0,1,0);
        badge=text("",13,MINT,true);pad(badge,12,9);add(nav,badge,20);
    }
    void dashboard(){
        LinearLayout home=pages[0];
        if(BG!=Color.BLACK){
            Drawable dragon=getDrawable(R.drawable.mireu).mutate();
            dragon.setTint(0xff9f58ff);dragon.setAlpha(32);
            LayerDrawable backdrop=new LayerDrawable(new Drawable[]{dragon});
            backdrop.setLayerSize(0,dp(254),dp(254));
            backdrop.setLayerGravity(0,Gravity.TOP|Gravity.END);
            scrolls[0].setBackground(backdrop);
        }
        label(home,"Apps",30,WHITE,true,4);
        label(home,"Choose how MireuTV detects and shares your media.",16,SOFT,false,5);
        autoRow=box(true);pad(autoRow,18,14);add(home,autoRow,24);
        glyph(autoRow,Glyph.SPARK,36,LILAC);gap(autoRow,16);
        LinearLayout description=box(false);put(autoRow,description,0,-2,1,0);
        label(description,"Auto Detect",19,WHITE,true,0);
        label(description,"Automatically switch between supported apps.",14,SOFT,false,4);
        autoSwitch=new Switch(this);
        autoSwitch.setShowText(false);autoSwitch.setFocusable(false);autoSwitch.setClickable(false);
        autoSwitch.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        autoSwitch.setThumbTintList(ColorStateList.valueOf(WHITE));
        autoSwitch.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},
            new int[]{0xff9048ed,0xff535f78}));
        gap(autoRow,12);put(autoRow,autoSwitch,-2,-2,0,0);
        autoRow.setOnClickListener(v->{
            choosePlayer(Policy.mode==Policy.AUTO?lastManual():Policy.AUTO);
            autoRow.requestFocus();
        });
        label(home,"Supported apps",19,WHITE,true,24);
        devices=box(false);add(home,devices,0);
        for(int i=0;i<APP_IDS.length;i+=2){
            LinearLayout pair=box(true);add(devices,pair,12);
            appCard(pair,i);gap(pair,14);
            if(i+1<APP_IDS.length)appCard(pair,i+1);
            else put(pair,new Space(this),0,1,1,0);
        }
        LinearLayout info=box(true);pad(info,16,14);add(home,info,20);
        info.setBackground(shape(0xcc211939,16,0xff463364));
        TextView symbol=text("i",15,LILAC,true);symbol.setGravity(Gravity.CENTER);
        symbol.setBackground(shape(Color.TRANSPARENT,14,LILAC));put(info,symbol,24,24,0,0);gap(info,12);
        detectionHint=text("",14,WHITE,false);put(info,detectionHint,0,-2,1,0);
        markPlayer();
        home=pages[1];
        LinearLayout heading=box(true);add(home,heading,0);
        activityHeading=text("",27,WHITE,true);put(heading,activityHeading,0,-2,1,0);
        house=new ImageButton(this);
        house.setId(View.generateViewId());
        house.setImageResource(R.drawable.household_mode);
        pad(house,10,10);put(heading,house,48,48,0,0);
        house.setOnClickListener(v->profileMenu());
        updateHouse();
        LinearLayout column=box(true);column.setGravity(Gravity.TOP);add(home,column,14);
        LinearLayout left=box(false),right=box(false);
        put(column,left,0,-2,1.35f,0);gap(column,14);put(column,right,0,-2,1,0);
        scene=new FrameLayout(this);scene.setBackground(shape(PANEL,25,0));scene.setClipToOutline(true);
        add(left,scene,0);
        sky=new Dusk(this);scene.addView(sky,new FrameLayout.LayoutParams(-1,-1));
        hero=box(false);pad(hero,18,17);scene.addView(hero,new FrameLayout.LayoutParams(-1,-2));
        state=text("",12,WHITE,true);state.setBackground(shape(0x990c1022,18,0));pad(state,11,7);put(hero,state,-2,-2,0,0);
        LinearLayout media=box(true);add(hero,media,58);
        cover=new ImageView(this);cover.setBackground(shape(PANEL,10,0));cover.setClipToOutline(true);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);put(media,cover,58,76,0,0);
        LinearLayout meta=box(false);put(media,meta,0,-2,1,0);
        title=label(meta,"",23,WHITE,true,0);title.setLetterSpacing(-.025f);title.setShadowLayer(dp(4),0,1,0xaa000000);
        sub=label(meta,"",14,0xffd5daf0,false,5);
        bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);bar.setProgressTintList(ColorStateList.valueOf(MINT));bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xff465068));put(hero,bar,-1,8,0,14);
        LinearLayout times=box(true);add(hero,times,4);
        elapsed=text("",12,WHITE,true);remaining=text("",12,SOFT,false);
        put(times,elapsed,0,-2,1,0);put(times,remaining,-2,-2,0,0);
        share=card(right,0);
        row(share,Glyph.SIGNAL,"Discord sharing",0);
        result=label(share,"",14,SOFT,false,8);
        step=button(share,"",LILAC,BG,14);
        step.setOnClickListener(v->{if(Listener.active==null)settings.performClick();else if(Bridge.account.isEmpty())login.performClick();});
        toggle=button(share,"Share on Discord",MINT,BG,14);
        step.setId(View.generateViewId());toggle.setId(View.generateViewId());
        step.setNextFocusUpId(house.getId());
        toggle.setNextFocusUpId(house.getId());
        notificationSettings=button(share,"Sharing notification off • Open settings",0xff273449,MINT,10);
        notificationSettings.setVisibility(View.GONE);
        accountLink=box(true);add(right,accountLink,14);pad(accountLink,15,14);
        touch(accountLink,PANEL,20,LINE);initial=text("",17,LILAC,true);
        initial.setGravity(Gravity.CENTER);initial.setBackground(shape(0xff312e51,22,0));put(accountLink,initial,42,42,0,0);
        gap(accountLink,12);LinearLayout who=box(false);put(accountLink,who,0,-2,1,0);
        handle=label(who,"",15,WHITE,true,0);detail=label(who,"",13,SOFT,false,4);
        glyph(accountLink,Glyph.NEXT,19,SOFT);accountLink.setOnClickListener(v->select(3,true));
        if(!Bridge.available)accountLink.setVisibility(View.GONE);
    }
    void openActivity(){
        select(1,true);
        (toggle.getVisibility()==View.VISIBLE?toggle:step).requestFocus();
    }
    int activityApp;
    TextView activityHeading;
    ImageButton house;
    int houseMode=Integer.MIN_VALUE;
    void updateHouse(){
        int mode=NuvioProfiles.slot(this);
        if(house==null)return;
        boolean nuvio=activityApp==Policy.NUVIO && Bridge.available;
        house.setVisibility(nuvio?View.VISIBLE:View.GONE);
        String heading=Policy.label(activityApp)+" Activity"+(Policy.mode==Policy.AUTO?"  ·  Auto Detect":"");
        if(!heading.contentEquals(activityHeading.getText()))activityHeading.setText(heading);
        if(houseMode==mode)return;
        houseMode=mode;
        boolean on=mode==ProfileGate.ADDON;
        house.setColorFilter(on?MINT:SOFT);
        touch(house,on?0xff19443b:0xff303044,14,on?MINT:LINE);
        house.setContentDescription("Nuvio Household Mode, "+(on?"on":mode==ProfileGate.ALL?"off":"setup required"));
    }
    void appCard(LinearLayout pair,int index){
        int id=APP_IDS[index];
        LinearLayout tile=players[index]=box(true);pad(tile,16,16);
        tile.setMinimumHeight(dp(100));put(pair,tile,0,-2,1,0);
        ImageView icon=new ImageView(this);icon.setImageResource(APP_ICONS[index]);
        put(tile,icon,42,42,0,0);gap(tile,9);
        LinearLayout copy=box(false);put(tile,copy,0,-2,1,0);
        label(copy,Policy.label(id),18,WHITE,true,0);
        label(copy,"Movies & series",14,SOFT,false,5);
        TextView check=checks[index]=text("✓",16,WHITE,true);
        check.setGravity(Gravity.CENTER);check.setBackground(shape(0xff8240dc,7,0xffa66bf9));
        put(tile,check,26,26,0,0);
        ((LinearLayout.LayoutParams)check.getLayoutParams()).gravity=Gravity.TOP;
        tile.setOnClickListener(v->{
            if(Policy.switchForCard(id))choosePlayer(id);
            activityApp=id;
            openActivity();
        });
    }
    int lastManual(){
        int saved=getPreferences(MODE_PRIVATE).getInt("lastManual",Policy.NUVIO);
        for(int id:APP_IDS)if(id==saved)return id;
        return Policy.NUVIO;
    }
    void markPlayer(){
        boolean auto=Policy.mode==Policy.AUTO;
        autoSwitch.setChecked(auto);
        touch(autoRow,auto?0xff271944:PANEL,16,auto?0xffab68ff:LINE);
        autoRow.setContentDescription(auto?"Auto Detect on. Switch to "+Policy.label(lastManual()):"Auto Detect off. Enable automatic switching");
        detectionHint.setText(auto?"Auto Detect follows both apps. Select an app to open Activity.":
            "Only "+Policy.label(Policy.mode)+" is selected. Turn on Auto Detect to follow both apps.");
        for(int i=0;i<players.length;i++){
            boolean included=auto || Policy.mode==APP_IDS[i];
            touch(players[i],included && !auto?0xff29203f:0xee19182a,16,included && !auto?LILAC:0xff403953);
            players[i].setSelected(included);
            checks[i].setVisibility(included?View.VISIBLE:View.INVISIBLE);
            players[i].setContentDescription(Policy.label(APP_IDS[i])+" Activity"+(included?", selected":""));
        }
    }
    void choosePlayer(int mode){
        SharedPreferences.Editor prefs=getPreferences(MODE_PRIVATE).edit();
        if(mode==Policy.AUTO)prefs.putInt("lastManual",Policy.mode);
        Listener.selectPlayer(mode);
        prefs.putInt("playerMode",mode).apply();
        if(mode!=Policy.AUTO)activityApp=mode;
        markPlayer();updateHouse();
    }
    void chooseSky(int choice){
        sky.palette(choice);
        for(int i=0;i<3;i++){
            boolean active=choice==i;
            colors[i].setSelected(active);
            colors[i].setTextColor(active?BG:WHITE);
            touch(colors[i],active?new int[]{LILAC,MINT,0xffffbb9e}[i]:0xff20293d,13,0);
        }
    }
    void browseSettings(){
        if(browse==null)return;
        boolean on=browse.isChecked();
        boolean allowed=on && Browsing.granted(this);
        usage.setVisibility(on?View.VISIBLE:View.GONE);
        browseLine.setVisibility(on?View.VISIBLE:View.GONE);
        browseInfo.setVisibility(on?View.VISIBLE:View.GONE);
        if(!on)return;
        usage.setText(allowed?"Manage usage access":"Allow usage access");
        browseLine.setText(Browsing.LINES[Browsing.line(this)]+"  ▾");
        browseInfo.setText(allowed?"Usage access is enabled. Choose what Discord shows while browsing.":
            "Allow usage access to detect the selected app. App history stays on this TV.");
    }
    void browseOptions(LinearLayout options){

        browse=option(options,Glyph.SIGNAL,"Browsing status",
            "Show browsing for Stremio and for Nuvio when Household Mode is off.",Browsing.enabled(this));
        browseInfo=label(options,"",13,SOFT,false,10);
        usage=button(options,"Allow usage access",0xff273449,MINT,12);
        browseLine=button(options,"",0xff302b49,LILAC,9);
        browse.setOnCheckedChangeListener((v,on)->{
            Browsing.enable(this,on);browseSettings();updateProfiles();Listener.wake();
        });
        usage.setOnClickListener(v->{
            try{startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));}
            catch(ActivityNotFoundException e){startActivity(new Intent(Settings.ACTION_SETTINGS));}
        });
        browseLine.setOnClickListener(v->dialogBuilder()
            .setTitle("Browsing message")
            .setSingleChoiceItems(Browsing.LINES,Browsing.line(this),(d,i)->{
                Browsing.choose(this,i);browseSettings();Listener.wake();d.dismiss();
            }).setNegativeButton("Cancel",null).show());
        browseSettings();
    }
    TextView addonStatus;
    AlertDialog profileDialog;
    CopyPage copyPage;
    AddonServer installing;
    void updateProfiles(){
        updateHouse();
        if(addonStatus!=null){
            String msg=installing!=null && installing.phoneRequestedManifest
                ?(installing.phoneUsedName?"Phone reached TV by local name":"Phone reached TV by IP")+" • Finish in Nuvio"
                :Tracking.status()+" • Playback only";
            if(!msg.contentEquals(addonStatus.getText()))addonStatus.setText(msg);
        }
    }
    void profileMenu(){
        int mode=NuvioProfiles.slot(this);
        AlertDialog dialog=profileDialog=dialogBuilder().create();
        LinearLayout panel=box(false);pad(panel,22,18);panel.setBackgroundColor(PANEL);
        ScrollView scroll=new ScrollView(this);scroll.addView(panel);
        label(panel,"Household Mode?",23,WHITE,true,0);
        label(panel,"On shares movies and series only from profiles with MireuRPC. Browsing stays private. Off allows playback and optional browsing on all profiles.",15,SOFT,false,10);
        label(panel,"Install it on your own profile. Turn off primary addon sharing on other profiles so they don’t inherit it.",15,WHITE,false,10);
        label(panel,"Stremio and Auto Detect keep their current settings.",13,SOFT,false,8);
        Button yes=button(panel,(mode==ProfileGate.ADDON?"✓   ":"")+"On  •  Set up my addon",0xff153d37,MINT,14);
        Button no=button(panel,(mode==ProfileGate.ALL?"✓   ":"")+"Off  •  Share all profiles",0xff222b41,WHITE,6);
        yes.setOnClickListener(v->{
            dialog.dismiss();
            Tracking.select(this,ProfileGate.ADDON);markPlayer();openActivity();
            addonSetup();
        });
        no.setOnClickListener(v->{
            dialog.dismiss();
            if(mode==ProfileGate.ALL){shareAll();return;}
            profileDialog=dialogBuilder().setTitle("Share every Nuvio profile?")
                .setMessage("Anyone using Nuvio on this TV can appear on Discord, including profiles without the addon.")
                .setNegativeButton("Cancel",null).setPositiveButton("Share all",(d,i)->{
                    shareAll();
                }).show();
        });
        dialog.setView(scroll);dialog.show();yes.requestFocus();
    }
    void shareAll(){
        Tracking.select(this,ProfileGate.ALL);markPlayer();openActivity();showBrowsingOptions();
    }
    void showBrowsingOptions(){
        if(browse==null || (browse.isChecked() && Browsing.granted(this)))return;
        profileDialog=dialogBuilder().setTitle("Show Browsing Nuvio?")
            .setMessage("With usage access, Discord can show browsing on every Nuvio profile and in Stremio while sharing. You can change this in Settings.")
            .setNegativeButton("Later",null)
            .setPositiveButton(Browsing.granted(this)?"Enable":"Enable and open usage access",(d,i)->{
                browse.setChecked(true);
                if(!Browsing.granted(this))usage.performClick();
            }).show();
    }
    void addonSetup(){
        String key=Tracking.key(this),url=AddonServer.url(key);
        AlertDialog dialog=profileDialog=dialogBuilder().create();
        LinearLayout panel=box(false);pad(panel,20,14);panel.setBackgroundColor(PANEL);
        ScrollView scroll=new ScrollView(this);scroll.addView(panel);
        label(panel,"Household Mode   •   On",21,MINT,true,0);
        addonStatus=label(panel,"",13,SOFT,false,6);updateProfiles();
        LinearLayout row=box(true);add(panel,row,10);
        ImageView code=new ImageView(this);put(row,code,152,152,0,0);
        code.setContentDescription("Scan to copy the manifest on your phone");
        gap(row,14);
        LinearLayout guide=box(false);put(row,guide,0,-2,1,0);
        label(guide,"1   Scan with your phone",15,WHITE,true,0);
        TextView timer=label(guide,"Preparing QR code…",15,MINT,true,4);
        TextView help=label(guide,"",13,SOFT,false,2);
        label(guide,"2   Open Nuvio Mobile",15,WHITE,true,8);
        label(guide,"On your own profile, open Addons. Paste the copied link and tap Install Addon.",13,SOFT,false,4);
        label(guide,"3   Approve playback tracking if asked",15,WHITE,true,8);
        label(guide,"Keep this open until installed. Then turn on Share on Discord in MireuTV. Keep primary addon sharing off on private profiles.",13,SOFT,false,4);
        label(panel,"If you already installed an old MireuRPC network link, replace only that entry.",13,WHITE,false,8);
        LinearLayout actions=box(true);add(panel,actions,10);
        LinearLayout left=box(false),middle=box(false),right=box(false);
        put(actions,left,0,-2,1,0);gap(actions,8);
        put(actions,middle,0,-2,1,0);gap(actions,8);
        put(actions,right,0,-2,.65f,0);
        Button renew=button(left,"Refresh QR code",0xff153d37,MINT,0);
        Button copy=button(middle,"Copy on TV only",0xff273449,MINT,0);
        copy.setOnClickListener(v->{
            try{
                ClipData clip=ClipData.newPlainText("MireuRPC manifest",url);
                PersistableBundle extras=new PersistableBundle();
                extras.putBoolean("android.content.extra.IS_SENSITIVE",true);
                clip.getDescription().setExtras(extras);
                getSystemService(ClipboardManager.class).setPrimaryClip(clip);
                Toast.makeText(this,"Copied on this TV",Toast.LENGTH_SHORT).show();
            }catch(RuntimeException e){Toast.makeText(this,"Use the phone link instead",Toast.LENGTH_SHORT).show();}
        });
        Button done=button(right,"Done",0xff153d37,MINT,0);
        done.setOnClickListener(v->dialog.dismiss());
        dialog.setOnDismissListener(d->{if(profileDialog==dialog){endCopy();addonStatus=null;}});
        dialog.setView(scroll);dialog.show();
        Window window=dialog.getWindow();
        if(window!=null)window.setLayout(Math.min(dp(740),(int)(getResources().getDisplayMetrics().widthPixels*.94f)),ViewGroup.LayoutParams.WRAP_CONTENT);
        done.requestFocus();scroll.post(()->scroll.scrollTo(0,0));
        renew.setOnClickListener(v->{
            if(dialog.isShowing() && profileDialog==dialog){
                startPhoneSetup(dialog,code,timer,help,key);
                scroll.scrollTo(0,0);
            }
        });
        startPhoneSetup(dialog,code,timer,help,key);
    }
    private Runnable countdown;
    private void startPhoneSetup(AlertDialog dialog,ImageView code,TextView timer,TextView help,String key){
        endCopy();
        code.setImageDrawable(null);
        code.setVisibility(View.INVISIBLE);
        timer.setText("Preparing QR code…");
        help.setText("Stay on this screen while you install.");
        AddonServer receiver=installing=Tracking.beginInstall(this);
        updateProfiles();
        CopyPage page=new CopyPage();copyPage=page;
        Context app=getApplicationContext();
        new Thread(()->{
            boolean displayed=false;
            try{
                java.net.InetAddress ip=PhoneCopy.address(app);
                for(int i=0;i<60 && receiver!=null && receiver.acceptsPhone() && !receiver.failed &&
                        (!receiver.ready || (receiver.bound==null && !receiver.networkFailed));i++)Thread.sleep(25);
                if(receiver==null || !receiver.ready || !receiver.acceptsPhone() || !ip.equals(receiver.bound))return;
                // The QR uses the active LAN address. Local name verification runs independently.
                String link=page.open(ip,key,receiver);
                Bitmap qr=PhoneCopy.qr(link);
                h.post(()->{
                    if(copyPage!=page || !dialog.isShowing() || !receiver.acceptsPhone())return;
                    code.setImageBitmap(qr);
                    code.setVisibility(View.VISIBLE);
                    help.setText("Tap Copy for Nuvio Mobile. You can copy while the network check runs.");
                    countdown=new Runnable(){
                        public void run(){
                            if(copyPage!=page || !dialog.isShowing() || countdown!=this)return;
                            long seconds=(receiver.remainingMillis()+999)/1000;
                            if(!receiver.acceptsPhone() || seconds==0){
                                code.setVisibility(View.INVISIBLE);
                                timer.setText("QR code expired");
                                help.setText("Select Refresh QR code to scan again.");
                                return;
                            }
                            timer.setText(String.format(java.util.Locale.US,"Scan within %d:%02d",seconds/60,seconds%60));
                            h.postDelayed(this,1000);
                        }
                    };
                    countdown.run();
                });
                displayed=true;
                page.serve(receiver.remainingMillis());
            }catch(Exception ignored){
                // The current dialog presents a retry action below.
            }finally{
                page.close();
                boolean expired=displayed && receiver.remainingMillis()==0;
                h.post(()->{
                    if(copyPage!=page || !dialog.isShowing())return;
                    if(countdown!=null)h.removeCallbacks(countdown);
                    countdown=null;
                    if(receiver!=null)receiver.installWindow(false);
                    code.setImageDrawable(null);
                    code.setVisibility(View.INVISIBLE);
                    timer.setText(expired?"QR code expired":"Phone link unavailable");
                    help.setText(expired?"Select Refresh QR code to scan again.":"Check the home network, then select Refresh QR code.");
                });
            }
        },"Mireu phone setup").start();
    }
    void endCopy(){
        if(countdown!=null)h.removeCallbacks(countdown);
        countdown=null;
        if(installing!=null)installing.installWindow(false);
        installing=null;
        if(copyPage!=null)copyPage.close();
        copyPage=null;
    }
    protected void onStop(){
        if(copyPage!=null){
            endCopy();addonStatus=null;
            if(profileDialog!=null)profileDialog.dismiss();
        }
        super.onStop();
    }
    final Button[] categories=new Button[5];
    final LinearLayout[] panels=new LinearLayout[5];
    int category;
    void showCategory(int selected){
        category=selected;
        for(int i=0;i<categories.length;i++){
            boolean here=i==selected;
            panels[i].setVisibility(here?View.VISIBLE:View.GONE);
            categories[i].setSelected(here);
            categories[i].setTextColor(here?MINT:SOFT);
            touch(categories[i],here?0xff153d37:PANEL,14,here?MINT:LINE);
        }
        scrolls[2].scrollTo(0,0);
    }
    void preferences(){
        LinearLayout l=pages[2];
        label(l,"Settings",28,WHITE,true,4);
        LinearLayout strip=box(true);add(l,strip,14);
        String[] names={"Browsing","Appearance","Security","System","About"};
        for(int i=0;i<names.length;i++){
            final int pick=i;
            Button tab=categories[i]=new Button(this);
            tab.setText(names[i]);tab.setTextSize(14);tab.setAllCaps(false);tab.setLetterSpacing(0);
            tab.setMinWidth(0);pad(tab,4,6);
            if(i!=0)gap(strip,8);
            put(strip,tab,0,48,1,0);
            tab.setOnClickListener(v->showCategory(pick));
            tab.setOnFocusChangeListener((v,focused)->{if(focused && category!=pick)showCategory(pick);});
            panels[i]=card(l,14);
        }
        if(Bridge.available)browseOptions(panels[0]);
        else categories[0].setVisibility(View.GONE);
        LinearLayout app=panels[1];
        label(app,"Dashboard sky",16,WHITE,true,1);
        LinearLayout shades=box(true);add(app,shades,12);
        String[] skies={"Dusk","Aurora","Ember"};
        for(int i=0;i<3;i++){
            final int pick=i;
            if(i!=0)gap(shades,8);
            Button b=new Button(this);b.setText(skies[i]);b.setAllCaps(false);b.setTextSize(13);
            b.setLetterSpacing(0);b.setStateListAnimator(null);pad(b,2,6);b.setMinHeight(dp(48));
            b.setOnClickListener(v->{
                getPreferences(MODE_PRIVATE).edit().putInt("sky",pick).apply();chooseSky(pick);
            });
            put(shades,b,0,-2,1,0);colors[i]=b;
        }
        chooseSky(getPreferences(MODE_PRIVATE).getInt("sky",0));
        divider(app);
        Switch oled=option(app,Glyph.IMAGE,"OLED black","Use a black background.",BG==Color.BLACK);
        oled.setOnCheckedChangeListener((v,on)->{
            getPreferences(MODE_PRIVATE).edit().putBoolean("oled",on).apply();
            recreate();
        });
        divider(app);
        motion=option(app,Glyph.SPARK,"Animations","Play the opening animation and page transitions.",getPreferences(MODE_PRIVATE).getBoolean("motion",true));
        motion.setOnCheckedChangeListener((v,on)->getPreferences(MODE_PRIVATE).edit().putBoolean("motion",on).apply());
        LinearLayout security=panels[2];
        row(security,Glyph.SIGNAL,"App Lock",0);
        label(security,"Require a four-digit PIN whenever you open MireuTV. Discord sharing continues while locked.",14,SOFT,false,8);
        lockSetting=button(security,"",0xff273449,MINT,14);
        changePin=button(security,"Change PIN",0xff302b49,LILAC,8);
        lockSetting.setOnClickListener(v->showPin(pins.enabled()?PinScreen.DISABLE:PinScreen.ENABLE));
        changePin.setOnClickListener(v->showPin(PinScreen.CHANGE));
        securityLabels();
        label(security,"Remember your PIN. Clearing app data resets the lock and removes your Discord sign-in and settings.",13,SOFT,false,14);
        LinearLayout system=panels[3];
        button(system,"Check for updates",0xff273449,MINT,0).setOnClickListener(v->updates.check(true));
        button(system,"Check for beta updates",0xff273449,MINT,6).setOnClickListener(v->updates.checkBeta());
        label(system,"Beta checks are manual. Test versions may have bugs.",13,SOFT,false,4);
        LinearLayout notices=row(system,Glyph.BELL,"Notification settings",6);
        notices.setMinimumHeight(dp(48));glyph(notices,Glyph.NEXT,18,SOFT);
        remote(notices);notices.setOnClickListener(v->notificationSettings.performClick());
        section(system,"PLAYBACK ACCESS");
        LinearLayout a=system;
        access=label(a,"",16,WHITE,true,0);
        label(a,"Android grants broad notification access. MireuTV checks media sessions only for your selected apps and ignores notification text.",14,SOFT,false,9);
        settings=button(a,"Manage notification access",0xff273449,MINT,14);
        LinearLayout about=panels[4];
        label(about,"MireuTV  •  0.7.10-tv.1",18,WHITE,true,0);
        section(about,"MEDIA SOURCES");
        label(about,"MireuTV looks up titles and episode details through Cinemeta, IMDb and TVmaze (CC BY-SA). Images may also come from MetaHub.",13,SOFT,false,8);
        if(!Bridge.available)notices.setVisibility(View.GONE);
        showCategory(Bridge.available?0:1);
    }

    private boolean setupRunning;
    private static final String ACCESS_COMMAND="adb shell cmd notification allow_listener app.presence.tv/app.presence.Listener";
    private boolean playbackGranted(){
        try{return getSystemService(NotificationManager.class)
            .isNotificationListenerAccessGranted(new ComponentName(this,Listener.class));}
        catch(RuntimeException e){return Listener.active!=null;}
    }
    private void reconnectPlayback(){
        if(Listener.active==null && playbackGranted()){
            try{android.service.notification.NotificationListenerService.requestRebind(
                new ComponentName(this,Listener.class));}catch(RuntimeException ignored){}
        }
        render();
    }
    private void shieldSetup(){
        if(setupRunning)return;
        if(playbackGranted() || Listener.active!=null){
            reconnectPlayback();
            Toast.makeText(this,Listener.active==null?"Access granted. Reconnecting…":"Playback ready",Toast.LENGTH_LONG).show();
            return;
        }
        // Shield firmware can route generic Settings to its home page.
        if(!Build.MODEL.toUpperCase(Locale.ROOT).contains("SHIELD")){
            try{startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));return;}
            catch(ActivityNotFoundException | SecurityException ignored){}
        }
        dialogBuilder().setTitle("Enable playback access on this TV")
            .setMessage("Turn on Network debugging in Developer options first. Android will ask you to approve a powerful debugging connection. Approve once only. This app uses it locally to enable notification access for TV playback. Notification access covers all apps. Turn debugging off after setup.")
            .setNegativeButton("Cancel",null)
            .setNeutralButton("Manual",(d,w)->manualAccess("Run this from your connected phone."))
            .setPositiveButton("Enable now",(d,w)->startShieldGrant()).show();
    }
    private void manualAccess(String reason){
        dialogBuilder().setTitle("Playback setup")
            .setMessage(reason+"\n\n"+ACCESS_COMMAND)
            .setPositiveButton("Check again",(d,w)->reconnectPlayback()).setNegativeButton("Close",null).show();
    }
    private AlertDialog setupProgress;
    private void startShieldGrant(){
        if(setupRunning || playbackGranted()){reconnectPlayback();return;}
        setupRunning=true;
        setupProgress=dialogBuilder().setTitle("Enabling playback access")
            .setMessage("Connecting to this TV…").setCancelable(false).show();
        new Thread(()->{
            String reason="Permission still missing. Check Network debugging.";
            try{
                LocalAdb.grant(message->runOnUiThread(()->{
                    if(setupProgress!=null && setupProgress.isShowing())setupProgress.setMessage(message);
                }));
                for(int i=0;i<20 && !playbackGranted();i++)Thread.sleep(250);
            }catch(Exception e){reason="Local setup failed ("+e.getClass().getSimpleName()+"). Check Network debugging and approval.";}
            final String failure=reason;
            runOnUiThread(()->{
                setupRunning=false;
                if(isDestroyed() || isFinishing() || pin!=null)return;
                if(setupProgress!=null)setupProgress.dismiss();
                setupProgress=null;
                if(playbackGranted()){
                    reconnectPlayback();
                    dialogBuilder().setTitle("Playback access granted")
                        .setMessage("Turn off Network debugging. Choose Share on Discord when playback is ready.")
                        .setPositiveButton("Done",null).show();
                }else manualAccess(failure);
            });
        },"ShieldSetup").start();
    }
    void account(){
        LinearLayout l=pages[3];
        label(l,"Account",28,WHITE,true,4);
        if(Bridge.available)section(l,"DISCORD");
        LinearLayout c=card(l,10);
        identity=label(c,"",16,WHITE,true,0);identity.setTextIsSelectable(false);
        label(c,"Choose Link to open Discord authorization. Approve access and verify the linked account before sharing.",14,SOFT,false,10);
        login=button(c,"Link Discord",LILAC,BG,14);
        forget=button(c,"Disconnect and forget account",0xff382333,ROSE,14);
        if(!Bridge.available){c.setVisibility(View.GONE);label(l,"Discord is unavailable in this preview.",15,SOFT,false,8);}
    }
    String clock(long ms){
        long s=ms/1000;
        return s<3600?String.format(Locale.ROOT,"%d:%02d",s/60,s%60):String.format(Locale.ROOT,"%d:%02d:%02d",s/3600,s/60%60,s%60);
    }
    void render(){
        if(pin!=null || !built)return;
        boolean live=Listener.enabled,playing=!Listener.title.isEmpty();
        linked=!Bridge.account.isEmpty();connected=Listener.active!=null;
        String username=Bridge.account.split(" \\(",2)[0];
        boolean ready=connected && linked;
        String flag=live?(linked && connected?"Sharing":"Retrying"):"Private";
        if(!Bridge.available)flag="Local";
        if(!("●  "+flag).contentEquals(badge.getText())){
            badge.setText("●  "+flag);badge.setTextColor(live?MINT:SOFT);
            badge.setBackground(shape(live?0xff153d37:0xff202739,20,0));
            toggle.setText(live?"Stop sharing":"Share on Discord");
            touch(toggle,live?0xff342333:MINT,15,0);toggle.setTextColor(live?ROSE:BG);
        }
        boolean browsing=live && "Browsing".equals(Listener.status) && !playing;
        title.setText(playing?Listener.title:browsing?"Browsing "+Policy.source():"Nothing playing");
        sub.setText(playing?NowPlaying.episode(Listener.title,Listener.subtitle):browsing?Listener.browseLine:connected?"Play something in "+Policy.source()+".":"Connect playback to see your titles here.");
        sub.setVisibility(playing && Listener.subtitle.isEmpty()?View.GONE:View.VISIBLE);
        state.setText(playing || browsing?Policy.source()+"  ·  "+Listener.status:"Local preview");
        if(shown!=Listener.art){
            shown=Listener.art;cover.setImageBitmap(shown);
        }
        cover.setVisibility(shown==null?View.GONE:View.VISIBLE);
        title.setPadding(shown==null?0:dp(12),0,0,0);sub.setPadding(shown==null?0:dp(12),0,0,0);
        long total=Listener.duration, pos=Listener.position;
        bar.setProgress(total>0?(int)(pos*1000/total):0);
        elapsed.setText(clock(pos));remaining.setText(total>0?"−"+clock(Math.max(0,total-pos)):"–:––");
        String message=Listener.result;
        if(live && !linked && Bridge.busy)message="Reconnecting to Discord…";
        else if(!live && !connected)message="Android grants broad notification access. This app checks only your selected apps and ignores notification text.";
        else if(!live && !linked && !Bridge.busy && message.startsWith("Private"))message="Select Link to authorize your Discord account.";
        else if(!live && ready && (message.startsWith("Private") || message.startsWith("Connected")))
            message="Share playback, episode details and a FindIt link. Titles are sent to artwork providers.";
        if(!Bridge.available)message=connected?"Local preview only. Discord is disabled.":message;
        if(live && !playing && linked && connected && Policy.owner==Policy.NUVIO && NuvioProfiles.slot(this)==ProfileGate.ADDON){
            state.setText("Nuvio • Household Mode");
            sub.setText("Waiting for matching playback from the tracking addon.");
            message=Tracking.status()+" • Playback only";
        }else if(live && !playing && browse!=null && browse.isChecked() && !Browsing.granted(this))
            message+="\nBrowsing needs usage access in Settings.";
        result.setText(message);
        step.setVisibility(!live && !ready && (!connected || Bridge.available)?View.VISIBLE:View.GONE);
        step.setText(!connected?"Set up playback access":Bridge.busy?"Cancel connection":Bridge.saved?"Reconnect Discord":"Link Discord");
        step.setEnabled(!connected || Bridge.ready);
        house.setNextFocusDownId(step.getVisibility()==View.VISIBLE?step.getId():toggle.getId());
        toggle.setVisibility(Bridge.available && (live || ready)?View.VISIBLE:View.GONE);
        toggle.setEnabled(live || (ready && !waitingForPermission));
        toggle.setAlpha(toggle.isEnabled()?1f:.5f);
        boolean granted=playbackGranted();
        access.setText(connected?"Playback ready":granted?"Access granted • waiting for listener":"Playback access needed");
        access.setTextColor(connected?MINT:granted?LILAC:ROSE);
        settings.setText(connected?"Check playback access":granted?"Reconnect listener":"Enable playback access");
        if(!connected)step.setText(granted?"Reconnect listener":"Enable playback access");
        badge.setContentDescription(live?"Discord sharing enabled":"Discord sharing off");
        handle.setText(linked?username:"Discord account");
        detail.setText(linked?"Connected"+Bridge.note():Bridge.busy?"Connecting…":"Not connected");
        String nick=username.replaceFirst("^@","");
        initial.setText(nick.isEmpty()?"D":nick.substring(0,nick.offsetByCodePoints(0,1)).toUpperCase(Locale.ROOT));
        identity.setText((linked?Bridge.account:Bridge.busy?"Waiting for Discord…":Bridge.saved?"Saved account • disconnected":"No account connected")+Bridge.note());
        forget.setVisibility(Bridge.saved || linked?View.VISIBLE:View.GONE);
        login.setVisibility(linked?View.GONE:View.VISIBLE);
        login.setText(Bridge.busy?"Cancel":Bridge.saved?"Reconnect":"Link Discord");
        login.setEnabled(Bridge.ready);
        updateProfiles();

    }
    final Runnable refresh=new Runnable(){public void run(){render();h.postDelayed(this,750);}};
    private final BroadcastReceiver sleepLock=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent intent){
            if(Intent.ACTION_SCREEN_OFF.equals(intent.getAction()) && !isFinishing() && !isDestroyed() && pins.enabled())
                showPin(PinScreen.UNLOCK);
        }
    };
    PinStore pins;
    PinScreen pin;
    private boolean built;
    private Button lockSetting,changePin;
    private final java.util.Set<AlertDialog> dialogs=java.util.Collections.newSetFromMap(new java.util.WeakHashMap<AlertDialog,Boolean>());
    AlertDialog.Builder dialogBuilder(){
        return new AlertDialog.Builder(this){
            @Override public AlertDialog create(){
                AlertDialog dialog=super.create();
                dialogs.add(dialog);
                if(pins.enabled())dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
                return dialog;
            }
        };
    }
    private void secure(boolean yes){
        if(yes)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    private void showPin(int purpose){
        secure(true);
        if(pin!=null)pin.destroy();
        if(updates!=null)updates.pause();
        h.removeCallbacks(refresh);
        endCopy();
        for(AlertDialog dialog:new java.util.ArrayList<>(dialogs))if(dialog.isShowing())dialog.dismiss();
        if(root!=null){
            root.setVisibility(View.GONE);
            root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        }
        pin=new PinScreen(this,purpose);
        setContentView(pin);
        pin.focus();
    }
    boolean canEnterPin(){return resumed && !isFinishing() && !isDestroyed() && hasWindowFocus();}
    void pinComplete(PinScreen source){
        if(pin!=source || !canEnterPin())return;
        boolean unlock=pin.purpose==PinScreen.UNLOCK;
        if(unlock && !source.authorized())return;
        pin.destroy();pin=null;
        if(!built)buildDashboard(null);
        else{
            setContentView(root);
            root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            root.setVisibility(View.VISIBLE);
        }
        secure(pins.enabled());
        securityLabels();
        if(!unlock){showCategory(2);lockSetting.requestFocus();}
        else tabs[page].requestFocus();
        resumeDashboard();
    }
    private void securityLabels(){
        boolean on=pins.enabled();
        lockSetting.setText(on?"Disable App Lock":"Enable App Lock");
        changePin.setVisibility(on?View.VISIBLE:View.GONE);
    }
    private void protect(){
        if(pins.enabled())showPin(PinScreen.UNLOCK);
        else if(pin!=null){
            pin.destroy();pin=null;
            setContentView(root);root.setVisibility(View.VISIBLE);
            root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            secure(false);securityLabels();
        }
    }
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);protect();
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        if(pin!=null && pin.key(event))return true;
        return super.dispatchKeyEvent(event);
    }
    @Override public void onBackPressed(){
        if(pin!=null){
            if(pin.purpose==PinScreen.UNLOCK)finish();
            else pinComplete(pin);
            return;
        }
        if(page!=0){select(0,true);tabs[0].requestFocus();}else super.onBackPressed();
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        pins=new PinStore(this);
        IntentFilter sleepFilter=new IntentFilter(Intent.ACTION_SCREEN_OFF);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(sleepLock,sleepFilter,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(sleepLock,sleepFilter);
        if(pins.enabled())showPin(PinScreen.UNLOCK);
        else buildDashboard(b);
    }
    @Override protected void onRestoreInstanceState(Bundle state){
        if(pin==null && !pins.enabled())super.onRestoreInstanceState(state);
    }
    private void buildDashboard(Bundle b){
        built=true;

        NuvioProfiles.discardDirectory(this);
        getSharedPreferences("browsing",MODE_PRIVATE).edit().remove("afk").apply();
        Listener.selectPlayer(getPreferences(MODE_PRIVATE).getInt("playerMode",getPreferences(MODE_PRIVATE).getBoolean("stremio",false)?1:0));
        BG=getPreferences(MODE_PRIVATE).getBoolean("oled",false)?Color.BLACK:0xff0a0e19;
        activityApp=Policy.mode==Policy.AUTO?(b==null?lastManual():b.getInt("activityApp",lastManual())):Policy.mode;
        shell();dashboard();preferences();account();
        if(b!=null)showCategory(b.getInt("category",category));
        settings.setOnClickListener(v->shieldSetup());
        if(Bridge.available){
            login.setOnClickListener(v->{
                if(Bridge.busy) Bridge.close();
                else Bridge.connect();
            });
            forget.setOnClickListener(v->dialogBuilder()
                .setTitle("Forget Discord account?")
                .setMessage("Stops sharing and removes the saved sign-in from this TV.")
                .setNegativeButton("Cancel",null)
                .setPositiveButton("Forget",(dialog,which)->Bridge.disconnect()).show());
            Bridge.init(this);
            notificationSettings.setOnClickListener(v->{
                try{startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));}
                catch(ActivityNotFoundException e){startActivity(new Intent(Settings.ACTION_SETTINGS));}
            });
            if(b!=null && b.containsKey("pendingAccount")){
                pendingAccount=b.getString("pendingAccount","");
                waitingForPermission=b.getBoolean("waiting");
                startWhenResumed=!waitingForPermission;
            }
            toggle.setOnClickListener(v->{
                if(Listener.enabled){Listener.stopSharing();render();return;}
                if(Listener.active==null){Listener.result="Enable notification access first";return;}
                if(Bridge.account.isEmpty()) return;
                if(waitingForPermission || startWhenResumed) return;
                pendingAccount=Bridge.account;
                if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0
                    && !getPreferences(MODE_PRIVATE).getBoolean("asked",false)){
                    waitingForPermission=true;
                    toggle.setEnabled(false);
                    requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},POST_REQUEST);
                    return;
                }
                startWhenResumed=true;
                startIfReady();
            });
        }
        select(b==null?0:b.getInt("page",0),false);
        if(page==0){
            View target=autoRow;
            for(int i=0;i<APP_IDS.length;i++)if(APP_IDS[i]==Policy.mode)target=players[i];
            target.requestFocus();
        }
        else if(page==2)categories[category].requestFocus();
        else tabs[page].requestFocus();
        if(b==null && !pins.enabled() && animate()){
            FrameLayout overlay=new FrameLayout(this);
            overlay.setBackgroundColor(BG);
            ImageView dragon=new ImageView(this);dragon.setImageResource(R.drawable.mireu);
            overlay.addView(dragon,new FrameLayout.LayoutParams(dp(140),dp(140),Gravity.CENTER));
            addContentView(overlay,new ViewGroup.LayoutParams(-1,-1));
            dragon.setScaleX(.76f);dragon.setScaleY(.76f);dragon.setAlpha(0f);
            dragon.animate().alpha(1).scaleX(1).scaleY(1).setDuration(390).start();
            overlay.animate().alpha(0).setStartDelay(440).setDuration(220)
                .withEndAction(()->overlay.setVisibility(View.GONE)).start();
            logo.setScaleX(.35f);logo.setScaleY(.35f);logo.setRotation(-28);
            logo.animate().scaleX(1).scaleY(1).rotation(0).setDuration(520)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.25f)).start();
            enter(scene,445,12);enter(share,490,10);enter(accountLink,530,8);
            enter(devices,465,9);sky.launch();
        }
    }
    private void updateNotice(){
        if(Bridge.available && notificationSettings!=null){
            boolean show=Sharing.notificationBlocked(this) && (Listener.enabled ||
                getPreferences(MODE_PRIVATE).getBoolean("asked",false) || Build.VERSION.SDK_INT<33);
            notificationSettings.setVisibility(show?View.VISIBLE:View.GONE);
        }
    }
    protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        if(pin!=null || pins.enabled())return;
        out.putInt("page",page);out.putInt("category",category);out.putInt("activityApp",activityApp);
        if(waitingForPermission || startWhenResumed){
            out.putString("pendingAccount",pendingAccount);
            out.putBoolean("waiting",waitingForPermission);
        }
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(code,permissions,grants);
        if(code!=POST_REQUEST || !waitingForPermission) return;
        waitingForPermission=false;
        if(grants.length==0){
            pendingAccount="";
            Listener.result="Notification prompt cancelled • tap Share to try again";
            return;
        }
        getPreferences(MODE_PRIVATE).edit().putBoolean("asked",true).apply();
        startWhenResumed=true;
        startIfReady();
    }
    private void startIfReady(){
        if(pin!=null || !resumed || !startWhenResumed || isFinishing()) return;
        startWhenResumed=false;
        String requested=pendingAccount;
        pendingAccount="";
        if(Listener.enabled) return;
        if(Listener.active==null || requested.isEmpty() || !requested.equals(Bridge.account)){
            Listener.result="Check playback access and Discord account, then tap Share again";
            return;
        }
        if(!Sharing.begin(this)) return;
        Listener.enabled=true;
        Tracking.sync(this);
        Listener.result="Sharing enabled • waiting for playback";
        updateNotice();
        Listener.active.check();render();
    }
    private void resumeDashboard(){
        if(!resumed || pin!=null || !built)return;
        updates.resume();startIfReady();updateNotice();browseSettings();h.removeCallbacks(refresh);refresh.run();
    }
    protected void onResume(){
        super.onResume();resumed=true;
        if(pins.enabled() && (pin==null || pin.purpose!=PinScreen.UNLOCK))showPin(PinScreen.UNLOCK);
        if(pin!=null)pin.focus();else resumeDashboard();
    }
    protected void onPause(){
        resumed=false;
        if(updates!=null)updates.pause();
        h.removeCallbacks(refresh);
        if(!isFinishing())protect();
        super.onPause();
    }
    protected void onDestroy(){
        unregisterReceiver(sleepLock);
        if(pin!=null)pin.destroy();
        endCopy();
        for(AlertDialog dialog:new java.util.ArrayList<>(dialogs))if(dialog.isShowing())dialog.dismiss();
        if(updates!=null)updates.close();
        if(isFinishing() && !Listener.enabled && built)Bridge.close();
        super.onDestroy();
    }
}
