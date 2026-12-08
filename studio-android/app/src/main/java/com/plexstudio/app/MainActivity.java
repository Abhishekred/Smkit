package com.plexstudio.app;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadataRetriever;
import android.view.*;
import android.widget.*;
import android.text.InputType;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public final class MainActivity extends Activity {
    private final int bg=0xff100c19,panel=0xff251c33,ink=0xfff6efff,purple=0xffc3a0ff;
    private EditText prompt,key,model;
    private TextView status,planText,assets;
    private Button apply,ai,export,reset,add,logoBtn,clear;
    private Preview preview;
    private EditPlan plan=new EditPlan();
    private final ArrayList<Bitmap> images=new ArrayList<>();
    private Bitmap logo,previewFrame;
    private Uri video,lastOutput;
    private long videoMs,previewStart=SystemClock.uptimeMillis(),generation=0;
    private final ExecutorService worker=Executors.newSingleThreadExecutor(),previewWorker=Executors.newSingleThreadExecutor();
    private volatile boolean busy=false,closing=false;
    private boolean previewLoading=false;
    private Film.Spec pending;
    private static final int MEDIA=10,LOGO=11,SAVE=12;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(bg);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(16),dp(18),dp(28));scroll.addView(root);setContentView(scroll);
        root.addView(text("PLEX / DIRECTOR MODE",12,purple));TextView title=text("Plex Studio",32,ink);title.setTypeface(null,Typeface.BOLD);root.addView(title);root.addView(text("Describe the edit. Import footage. Make it yours.",14,0xffc4b7d5));
        preview=new Preview();LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(270));p.topMargin=dp(12);root.addView(preview,p);
        root.addView(text("SILENT LIVE PREVIEW",11,0xffc4b7d5));
        assets=text("No media • generate a brand promo or import footage",13,0xffc4b7d5);root.addView(assets);
        add=button("＋  Import photos / video");logoBtn=button("Import logo");clear=button("Clear media");root.addView(add);root.addView(logoBtn);root.addView(clear);
        add.setOnClickListener(v->pick(MEDIA));logoBtn.setOnClickListener(v->pick(LOGO));clear.setOnClickListener(v->{if(busy)return;images.clear();logo=null;video=null;videoMs=0;plan=new EditPlan();refresh();status.setText("Media cleared.");});
        root.addView(text("01 / Describe your edit",17,purple));
        prompt=new EditText(this);prompt.setTextColor(ink);prompt.setHintTextColor(0xffaaa0b7);prompt.setHint("e.g. 2 se 10 sec trim, cinematic, 9:16, zoom, beat, text \"Feel the vibe\"");prompt.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);prompt.setMinLines(3);prompt.setMaxLines(6);prompt.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(2000)});root.addView(prompt);
        LinearLayout examples=new LinearLayout(this);examples.setOrientation(0);for(String[] item:new String[][]{{"Cinematic","cinematic 9:16 zoom fade"},{"MusicPlex","MusicPlex promo, neon, 15 seconds, beat, text \"Feel every beat\""},{"Clean","natural, fit, no motion, no text"}}){Button b=button(item[0]);LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(0,dp(48),1);q.setMargins(dp(2),0,dp(2),0);examples.addView(b,q);b.setOnClickListener(v->prompt.setText(item[1]));}root.addView(examples);
        apply=button("Apply prompt • offline");apply.setBackground(shape(purple));apply.setTextColor(bg);root.addView(apply);apply.setOnClickListener(v->{String q=prompt.getText().toString().trim();if(q.isEmpty()){status.setText("Write an edit instruction.");return;}plan=EditPlan.local(q,plan,videoMs,!images.isEmpty());refresh();status.setText("Local edit plan updated. Preview and export when ready.");});
        root.addView(text("02 / Optional AI planner",17,purple));root.addView(text("Groq interprets your text into supported edit settings. Only prompt, settings and media count/duration are sent; no images or video. API usage may be limited or charged.",12,0xffc4b7d5));
        key=new EditText(this);key.setHint("Groq API key (session only)");key.setTextColor(ink);key.setHintTextColor(0xffaaa0b7);key.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);key.setSaveEnabled(false);root.addView(key);
        model=new EditText(this);model.setSingleLine(true);model.setText("openai/gpt-oss-20b");model.setTextColor(ink);root.addView(model);
        ai=button("Interpret with AI");root.addView(ai);ai.setOnClickListener(v->{String q=prompt.getText().toString().trim(),k=key.getText().toString().trim(),m=model.getText().toString().trim();if(q.isEmpty()||k.isEmpty()||m.isEmpty()){status.setText("Enter prompt, model and your Groq key.");return;}EditPlan snapshot=plan.copy();long ms=videoMs;int count=images.size();setBusy(true);status.setText("AI is preparing an edit plan…");worker.execute(()->{try{EditPlan out=GroqPlanner.plan(k,m,q,snapshot,ms,count);runOnUiThread(()->{if(closing)return;plan=out;refresh();status.setText("AI plan applied. Review preview and settings.");});}catch(Exception e){runOnUiThread(()->status.setText("AI plan failed: "+e.getMessage()+". Offline Apply is available."));}finally{runOnUiThread(()->setBusy(false));}});});
        root.addView(text("03 / Current edit plan",17,purple));planText=text("",14,ink);planText.setPadding(dp(12),dp(12),dp(12),dp(12));planText.setBackground(shape(panel));root.addView(planText);
        reset=button("Reset edit settings");root.addView(reset);reset.setOnClickListener(v->{plan=new EditPlan();defaultsForMedia();refresh();});
        export=button("EXPORT MP4");export.setBackground(shape(purple));export.setTextColor(bg);root.addView(export);status=text("Ready • local rendering",14,0xffc4b7d5);status.setPadding(0,dp(12),0,dp(12));root.addView(status);
        export.setOnClickListener(v->{if(busy)return;plan.normalize(videoMs,!images.isEmpty());pending=spec();Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("video/mp4");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"PlexStudio-"+System.currentTimeMillis()+".mp4");startActivityForResult(i,SAVE);});
        Button open=button("Open last export");root.addView(open);open.setOnClickListener(v->{if(lastOutput==null){status.setText("Export a video first.");return;}try{Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(lastOutput,"video/mp4");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(i);}catch(Exception e){status.setText("No video player available.");}});
        root.addView(text("V1.1 • one video OR up to six images • local H.264/AAC export • no generative video model",12,0xffaa9dbb));refresh();
    }
    private int dp(float x){return (int)(getResources().getDisplayMetrics().density*x+.5f);}
    private GradientDrawable shape(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(14));return d;}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private Button button(String s){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextColor(ink);b.setBackground(shape(panel));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48));p.topMargin=dp(8);b.setLayoutParams(p);return b;}
    private Film.Spec spec(){return new Film.Spec(plan,getApplicationContext(),video,videoMs,logo,images.toArray(new Bitmap[0]));}
    private void setBusy(boolean value){busy=value;for(Button b:new Button[]{apply,ai,export,reset,add,logoBtn,clear})b.setEnabled(!value);if(!value)preview.invalidate();}
    private void defaultsForMedia(){if(video!=null){plan.mode="edit";plan.text=false;plan.look="natural";plan.motion="none";plan.fit="contain";plan.audio="original";plan.start=0;plan.end=videoMs/1000.0;plan.seconds=Math.max(1,Math.min(60,(int)Math.ceil(plan.end)));}else if(!images.isEmpty()){plan.mode="edit";plan.text=false;plan.look="natural";plan.audio="beat";}}
    private void refresh(){generation++;previewStart=SystemClock.uptimeMillis();if(previewFrame!=null){previewFrame.recycle();previewFrame=null;}assets.setText((video==null?images.size()+" image(s)":String.format(Locale.US,"Video • %.1fs",videoMs/1000.0))+(logo!=null?" • Logo imported":""));planText.setText(plan.summary());preview.invalidate();}
    private void pick(int req){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(req==LOGO?"image/*":"*/*");if(req==MEDIA){i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","video/*"});i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);}startActivityForResult(i,req);}
    private Bitmap readImage(Uri u)throws IOException{BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(u)){BitmapFactory.decodeStream(in,null,o);}o.inJustDecodeBounds=false;o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>1440)o.inSampleSize*=2;try(InputStream in=getContentResolver().openInputStream(u)){Bitmap b=BitmapFactory.decodeStream(in,null,o);if(b==null)throw new IOException("Unsupported image");return b;}}
    @Override protected void onActivityResult(int req,int result,Intent data){
        super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null)return;Uri u=data.getData();
        if(req==MEDIA||req==LOGO){ArrayList<Uri> selected=new ArrayList<>();if(data.getClipData()!=null){ClipData clips=data.getClipData();for(int i=0;i<Math.min(clips.getItemCount(),6);i++)selected.add(clips.getItemAt(i).getUri());}else if(u!=null)selected.add(u);if(selected.isEmpty())return;setBusy(true);status.setText("Importing media…");
            worker.execute(()->{try{if(req==LOGO){Bitmap b=readImage(selected.get(0));runOnUiThread(()->{logo=b;refresh();status.setText("Logo imported.");});}else{Uri v=null;long ms=0;ArrayList<Bitmap> pics=new ArrayList<>();for(Uri x:selected){String type=getContentResolver().getType(x);if(type!=null&&type.startsWith("video/")){v=x;MediaMetadataRetriever r=new MediaMetadataRetriever();try{r.setDataSource(this,x);ms=Long.parseLong(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));if(ms<=0)throw new IOException("Invalid video duration");}finally{r.release();}break;}pics.add(readImage(x));}final Uri fv=v;final long fm=ms;runOnUiThread(()->{video=fv;videoMs=fm;images.clear();if(fv==null)images.addAll(pics);plan=new EditPlan();defaultsForMedia();refresh();status.setText(fv==null?"Photos imported. Describe your edit.":"Video imported. Describe your edit.");});}}catch(Exception e){runOnUiThread(()->status.setText("Import failed: "+e.getMessage()));}finally{runOnUiThread(()->setBusy(false));}});return;}
        if(req==SAVE&&u!=null&&pending!=null&&!busy){Film.Spec config=pending;pending=null;setBusy(true);status.setText("Preparing encoder…");worker.execute(()->{File out=null;try{out=File.createTempFile("plex",".mp4",getCacheDir());Film.export(config,out,p->runOnUiThread(()->status.setText("Rendering "+p+"%")));try(InputStream in=new FileInputStream(out);OutputStream os=getContentResolver().openOutputStream(u,"w")){if(os==null)throw new IOException("Cannot open destination");byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)os.write(buf,0,n);}runOnUiThread(()->{lastOutput=u;status.setText("MP4 saved successfully.");});}catch(Exception e){try{android.provider.DocumentsContract.deleteDocument(getContentResolver(),u);}catch(Exception ignored){}runOnUiThread(()->status.setText("Export failed: "+e.getMessage()));}finally{if(out!=null)out.delete();runOnUiThread(()->setBusy(false));}});}
    }
    private final class Preview extends View{
        Preview(){super(MainActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        protected void onDraw(Canvas c){super.onDraw(c);if(planText==null||closing)return;Film.Spec s=spec();float time=((SystemClock.uptimeMillis()-previewStart)/1000f)%s.seconds;float f=Math.min(getWidth()/(float)s.w,getHeight()/(float)s.h);if(f<=0)return;
            if(s.video!=null&&!busy&&!previewLoading){previewLoading=true;final long version=generation;long us=EditorRenderer.videoTime(s,time);previewWorker.execute(()->{Bitmap b=null;try(EditorRenderer.Frames frames=new EditorRenderer.Frames(s.context,s.video,480)){Bitmap frame=frames.get(us);b=frame.copy(Bitmap.Config.ARGB_8888,false);}catch(Exception ignored){}final Bitmap result=b;runOnUiThread(()->{previewLoading=false;if(closing||version!=generation){if(result!=null)result.recycle();return;}if(result!=null){if(previewFrame!=null)previewFrame.recycle();previewFrame=result;}invalidate();});});}
            c.save();c.translate((getWidth()-s.w*f)/2,(getHeight()-s.h*f)/2);c.scale(f,f);c.clipRect(0,0,s.w,s.h);EditorRenderer.draw(c,s,time,previewFrame);c.restore();postInvalidateDelayed(s.video==null?50:200);
        }
    }
    @Override protected void onDestroy(){closing=true;super.onDestroy();worker.shutdown();previewWorker.shutdown();if(previewFrame!=null)previewFrame.recycle();}
}
