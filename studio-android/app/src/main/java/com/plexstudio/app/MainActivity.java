package com.plexstudio.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.SystemClock;
import android.content.Intent;
import android.net.Uri;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import java.io.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public final class MainActivity extends Activity {
    private final int bg=0xff100c19, panel=0xff21182d, ink=0xfff6efff, purple=0xffc3a0ff;
    private EditText brand,tag;
    private Spinner theme,duration,aspect,resolution;
    private TextView status;
    private Button export;
    private Preview preview;
    private Bitmap logo,screenshot;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile boolean busy=false;
    private static final int LOGO=10, SCREEN=11, SAVE=12;
    private Film.Spec pending;
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(bg);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(20),dp(20),dp(20),dp(28));scroll.addView(root);setContentView(scroll);
        TextView label=text("PLEX / CREATIVE LAB",12,purple);root.addView(label);
        TextView title=text("Plex Studio",34,ink);title.setTypeface(null,Typeface.BOLD);root.addView(title);
        root.addView(text("Create cinematic promos on your phone.",15,0xffc4b7d5));
        preview=new Preview();LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(300));pp.topMargin=dp(16);root.addView(preview,pp);
        LinearLayout presets=new LinearLayout(this);presets.setOrientation(0);
        Button music=button("MusicPlex"), anime=button("AnimePlex"), custom=button("Custom");
        for(Button v:new Button[]{music,anime,custom}){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),1);p.setMargins(dp(2),dp(10),dp(2),0);presets.addView(v,p);}root.addView(presets);
        brand=edit(root,"Brand","MusicPlex");tag=edit(root,"Tagline","Feel every beat.");
        theme=spin(root,"Visual style",new String[]{"Neon pulse","Dark keynote","Aurora glass","Retro grid","Crimson cinema","Ocean glow"});
        duration=spin(root,"Duration",new String[]{"10 seconds","15 seconds","30 seconds"});duration.setSelection(1);
        aspect=spin(root,"Aspect ratio",new String[]{"9:16 • Reels","16:9 • Landscape","1:1 • Square"});
        resolution=spin(root,"Resolution",new String[]{"720p • Faster","1080p • Full HD"});
        root.addView(text("Artwork (optional)",14,0xffc4b7d5));
        Button l=button("Import logo"),s=button("Import app screenshot"),clear=button("Clear imported artwork");
        root.addView(l);root.addView(s);root.addView(clear);
        l.setOnClickListener(v->pick(LOGO));s.setOnClickListener(v->pick(SCREEN));clear.setOnClickListener(v->{logo=null;screenshot=null;status.setText("Artwork cleared.");});
        music.setOnClickListener(v->{brand.setText("MusicPlex");tag.setText("Feel every beat.");theme.setSelection(0);});
        anime.setOnClickListener(v->{brand.setText("AnimePlex");tag.setText("Enter another world.");theme.setSelection(4);});
        custom.setOnClickListener(v->{brand.setText("");tag.setText("");brand.requestFocus();});
        export=button("EXPORT MP4");export.setBackground(shape(purple));export.setTextColor(bg);root.addView(export,new LinearLayout.LayoutParams(-1,dp(56)));
        status=text("Ready • local export • no API key",14,0xffc4b7d5);status.setPadding(0,dp(12),0,dp(12));root.addView(status);
        export.setOnClickListener(v->{if(busy)return;if(brand.getText().toString().trim().isEmpty()){status.setText("Enter a brand name.");return;}pending=spec();Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("video/mp4");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"PlexStudio-"+System.currentTimeMillis()+".mp4");startActivityForResult(i,SAVE);});
        Button cloud=button("Smkit cloud renders / GitHub Actions");root.addView(cloud);cloud.setOnClickListener(v->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/Abhishekred/Smkit/actions"))));
        root.addView(text("V1 • 6 local styles • original synthesized beat • artwork stays on device",12,0xffaa9dbb));
    }
    private int dp(float x){return (int)(getResources().getDisplayMetrics().density*x+.5f);}
    private GradientDrawable shape(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(14));return d;}
    private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private Button button(String s){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextColor(ink);b.setBackground(shape(panel));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(48));p.topMargin=dp(8);b.setLayoutParams(p);return b;}
    private EditText edit(LinearLayout root,String label,String value){TextView t=text(label,14,0xffc4b7d5);t.setPadding(0,dp(12),0,0);root.addView(t);EditText e=new EditText(this);e.setSingleLine(true);e.setTextColor(ink);e.setText(value);e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(70)});root.addView(e);return e;}
    private Spinner spin(LinearLayout root,String label,String[] values){TextView t=text(label,14,0xffc4b7d5);t.setPadding(0,dp(12),0,0);root.addView(t);Spinner s=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);root.addView(s,new LinearLayout.LayoutParams(-1,dp(48)));return s;}
    private Film.Spec spec(){int d=new int[]{10,15,30}[duration.getSelectedItemPosition()];int shortSide=resolution.getSelectedItemPosition()==0?720:1080;int longSide=shortSide*16/9;int w=shortSide,h=longSide;if(aspect.getSelectedItemPosition()==1){w=longSide;h=shortSide;}else if(aspect.getSelectedItemPosition()==2)h=w;return new Film.Spec(brand.getText().toString(),tag.getText().toString(),theme.getSelectedItemPosition(),d,w,h,logo,screenshot);}
    private void pick(int request){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,request);}
    private Bitmap readImage(Uri u)throws IOException{BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(u)){BitmapFactory.decodeStream(in,null,o);}o.inJustDecodeBounds=false;o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>1600)o.inSampleSize*=2;try(InputStream in=getContentResolver().openInputStream(u)){Bitmap b=BitmapFactory.decodeStream(in,null,o);if(b==null)throw new IOException("Unsupported image");return b;}}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;Uri u=data.getData();if(req==LOGO||req==SCREEN){try{Bitmap b=readImage(u);if(req==LOGO)logo=b;else screenshot=b;status.setText(req==LOGO?"Logo imported":"Screenshot imported");}catch(Exception e){status.setText("Image error: "+e.getMessage());}return;}if(req==SAVE&&pending!=null&&!busy){Film.Spec config=pending;pending=null;busy=true;export.setEnabled(false);status.setText("Preparing encoder…");worker.execute(()->{File out=null;try{out=File.createTempFile("plex",".mp4",getCacheDir());Film.export(config,out,p->runOnUiThread(()->status.setText("Rendering "+p+"%")));try(InputStream in=new FileInputStream(out);OutputStream os=getContentResolver().openOutputStream(u,"w")){if(os==null)throw new IOException("Cannot open destination");byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1)os.write(buf,0,n);}runOnUiThread(()->{status.setText("Video saved successfully.");Toast.makeText(this,"MP4 exported",Toast.LENGTH_LONG).show();});}catch(Exception e){try{android.provider.DocumentsContract.deleteDocument(getContentResolver(),u);}catch(Exception ignored){}runOnUiThread(()->status.setText("Export failed: "+e.getMessage()));}finally{if(out!=null)out.delete();busy=false;runOnUiThread(()->export.setEnabled(true));}});}}
    private final class Preview extends View {private final long start=SystemClock.uptimeMillis();Preview(){super(MainActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}protected void onDraw(Canvas c){super.onDraw(c);if(brand!=null){Film.Spec s=spec();float f=Math.min((float)getWidth()/s.w,(float)getHeight()/s.h);c.save();c.translate((getWidth()-s.w*f)/2,(getHeight()-s.h*f)/2);c.scale(f,f);c.clipRect(0,0,s.w,s.h);Film.draw(c,s,((SystemClock.uptimeMillis()-start)/1000f)%s.seconds);c.restore();}postInvalidateDelayed(40);}}
    @Override protected void onDestroy(){super.onDestroy();worker.shutdown();}
}
