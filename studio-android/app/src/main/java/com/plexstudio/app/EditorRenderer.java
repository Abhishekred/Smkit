package com.plexstudio.app;

import android.content.Context;
import android.net.Uri;
import android.graphics.*;
import android.media.MediaMetadataRetriever;
import android.os.Build;

final class EditorRenderer {
    static final class Frames implements AutoCloseable {
        final MediaMetadataRetriever retriever=new MediaMetadataRetriever();int w,h;long last=-1;Bitmap cached;
        Frames(Context c,Uri uri,int limit)throws Exception{try{retriever.setDataSource(c,uri);int a=Integer.parseInt(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)),b=Integer.parseInt(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));String rot=retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);if("90".equals(rot)||"270".equals(rot)){int z=a;a=b;b=z;}float scale=Math.min(1f,limit/(float)Math.max(a,b));w=Math.max(2,(int)(a*scale));h=Math.max(2,(int)(b*scale));}catch(Exception e){try{retriever.release();}catch(Exception ignored){}throw e;}}
        Bitmap get(long us)throws Exception{if(us==last&&cached!=null)return cached;Bitmap next=Build.VERSION.SDK_INT>=27?retriever.getScaledFrameAtTime(us,MediaMetadataRetriever.OPTION_CLOSEST,w,h):retriever.getFrameAtTime(us,MediaMetadataRetriever.OPTION_CLOSEST);if(next!=null){if(cached!=null&&cached!=next)cached.recycle();cached=next;last=us;}if(cached==null)throw new IllegalStateException("Cannot decode video frame");return cached;}
        @Override public void close(){if(cached!=null)cached.recycle();try{retriever.release();}catch(Exception ignored){}}
    }
    static long videoTime(Film.Spec s,float time){EditPlan p=s.plan;double end=p.end>p.start?p.end:s.videoMs/1000.0;double source=p.start+time*p.speed;if(p.mode.equals("promo"))source=p.start+Math.max(0,time-s.seconds*.15)*p.speed;return (long)(Math.max(0,Math.min(Math.min(end-.04,s.videoMs/1000.0-.04),source))*1000000);}
    static int accent(String l){switch(l){case "warm":return 0xffffb46b;case "cool":return 0xff6ce5ff;case "mono":return 0xffdddddd;case "crimson":return 0xffff526f;case "aurora":return 0xff66e7bb;case "cinematic":return 0xffffce91;case "natural":return 0xffeeeeee;default:return 0xffbf8dff;}}
    static ColorFilter grade(String l){ColorMatrix m=new ColorMatrix();switch(l){case "mono":m.setSaturation(0);break;case "cinematic":m.setSaturation(.70f);m.postConcat(new ColorMatrix(new float[]{1.12f,0,0,0,-9,0,1.03f,0,0,-7,0,0,.95f,0,4,0,0,0,1,0}));break;case "warm":m.setScale(1.12f,1.02f,.84f,1);break;case "cool":m.setScale(.87f,1.02f,1.13f,1);break;case "neon":m.setSaturation(1.22f);m.postConcat(new ColorMatrix(new float[]{1.04f,0,0,0,3,0,.94f,0,0,0,0,0,1.12f,0,8,0,0,0,1,0}));break;case "crimson":m.setScale(1.18f,.88f,.94f,1);break;case "aurora":m.setScale(.87f,1.12f,1.06f,1);break;default:return null;}return new ColorMatrixColorFilter(m);}
    static void media(Canvas c,Paint p,Bitmap b,RectF r,EditPlan plan,float phase,float time){
        float scale=plan.fit.equals("cover")?Math.max(r.width()/b.getWidth(),r.height()/b.getHeight()):Math.min(r.width()/b.getWidth(),r.height()/b.getHeight());
        float zoom=plan.motion.equals("zoom")?1f+.14f*phase:plan.motion.equals("pan")?1.12f:1f;
        float x=r.centerX(),y=r.centerY();if(plan.motion.equals("pan"))x+=(phase-.5f)*r.width()*.08f;if(plan.motion.equals("shake")){x+=(float)Math.sin(time*35)*r.width()*.008f;y+=(float)Math.cos(time*29)*r.height()*.006f;}
        float w=b.getWidth()*scale*zoom,h=b.getHeight()*scale*zoom;
        c.save();c.clipRect(r);p.setShader(null);p.setColor(Color.WHITE);p.setColorFilter(grade(plan.look));c.drawBitmap(b,null,new RectF(x-w/2,y-h/2,x+w/2,y+h/2),p);p.setColorFilter(null);c.restore();
    }
    static void draw(Canvas c,Film.Spec s,float time,Bitmap frame){
        EditPlan e=s.plan;float w=s.w,h=s.h,u=Math.min(w,h)/720f,t=Film.clamp(time/s.seconds);int a=accent(e.look);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        p.setShader(new RadialGradient(w*.5f,h*.43f,Math.max(w,h)*.68f,new int[]{(a&0xffffff)|0xff000000,0xff110e1b,0xff08070d},new float[]{0,.48f,1},Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);p.setShader(null);p.setColor(0x99080710);c.drawRect(0,0,w,h,p);
        boolean promo=e.mode.equals("promo");boolean middle=!promo||(t>=.15f&&t<.82f);Bitmap b=frame;float phase=t;
        if(b==null&&s.images.length>0){float z=(promo?Film.clamp((t-.15f)/.67f):t)*s.images.length;int index=Math.min(s.images.length-1,(int)z);phase=z-index;b=s.images[index];}
        if(middle&&b!=null){
            RectF r=promo?new RectF(w*.08f,h*.20f,w*.92f,h*.78f):new RectF(0,0,w,h);
            if(promo){p.setColor(a);c.drawRoundRect(r,24*u,24*u,p);r.inset(3*u,3*u);p.setColor(0xff100c18);c.drawRoundRect(r,23*u,23*u,p);c.save();Path clip=new Path();clip.addRoundRect(r,23*u,23*u,Path.Direction.CW);c.clipPath(clip);}
            media(c,p,b,r,e,phase,time);if(promo)c.restore();
        }else{
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2*u);for(int i=0;i<5;i++){p.setColor((a&0xffffff)|((48+i*8)<<24));float radius=(105+i*42)*u;c.save();c.rotate(time*9+i*23,w/2,h*.40f);c.drawOval(w/2-radius,h*.40f-radius*.63f,w/2+radius,h*.40f+radius*.63f,p);c.restore();}p.setStyle(Paint.Style.FILL);
            if(s.logo!=null){Film.image(c,p,s.logo,new RectF(w*.30f,h*.24f,w*.70f,h*.49f));}else for(int i=0;i<11;i++){float x=w/2+(i-5)*20*u,bh=(.2f+.8f*Math.abs((float)Math.sin(time*5+i*.73f)))*(1-Math.abs(i-5)*.075f)*145*u;p.setColor(a);c.drawRoundRect(x-6*u,h*.39f-bh/2,x+6*u,h*.39f+bh/2,8*u,8*u,p);}
            for(int i=0;i<64;i++){p.setColor((a&0xffffff)|((30+i%70)<<24));c.drawCircle((float)((i*97.2+time*17)%w),(float)((i*71.3+time*11)%h),(1+i%3)*u,p);}
        }
        if(e.text){
            if(promo){if(middle&&b!=null){Film.text(c,p,e.brand,w/2,h*.13f,53*u,Color.WHITE,true,w*.90f);Film.text(c,p,e.caption,w/2,h*.88f,32*u,Color.WHITE,true,w*.88f);}else{Film.text(c,p,e.brand,w/2,h*.59f,76*u,Color.WHITE,true,w*.9f);Film.text(c,p,e.caption,w/2,h*.67f,31*u,a,false,w*.9f);}}
            else if(!e.caption.isEmpty()){p.setShader(new LinearGradient(0,h*.66f,0,h,0x00000000,0xd9000000,Shader.TileMode.CLAMP));c.drawRect(0,h*.66f,w,h,p);p.setShader(null);Film.text(c,p,e.caption,w/2,h*.87f,37*u,Color.WHITE,true,w*.88f);}
        }
        if(e.look.equals("cinematic")&&!promo){p.setColor(0xff08070c);c.drawRect(0,0,w,h*.045f,p);c.drawRect(0,h*.955f,w,h,p);}
        if(e.transition.equals("fade")){float f=Math.min(Film.clamp(time/.35f),Film.clamp((s.seconds-time)/.35f));if(promo){float d=Math.min(Math.abs(t-.15f),Math.abs(t-.82f))*s.seconds;f=Math.min(f,Film.clamp(d/.18f));}else if(s.video==null&&s.images.length>1){float z=t*s.images.length;float d=Math.abs(z-Math.round(z))*s.seconds/s.images.length;f=Math.min(f,Film.clamp(d/.18f));}p.setColor(((int)(255*(1-f)))<<24);c.drawRect(0,0,w,h,p);}
        if(e.transition.equals("flash")){float beat=time%.5f;if(beat<.055f){p.setColor(((int)(75*(1-beat/.055f))<<24)|(a&0xffffff));c.drawRect(0,0,w,h,p);}}
    }
}
