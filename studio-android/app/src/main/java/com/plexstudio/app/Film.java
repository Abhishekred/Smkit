package com.plexstudio.app;

import android.graphics.*;
import android.media.*;
import android.opengl.*;
import android.view.Surface;
import java.io.File;
import java.nio.*;
import java.util.*;

final class Film {
    static final int FPS=24;
    static final class Spec {
        final String brand,tag;final int theme,seconds,w,h;final Bitmap logo,shot; final EditPlan plan; final android.content.Context context; final android.net.Uri video; final Bitmap[] images; final long videoMs;
        Spec(EditPlan p,android.content.Context c,android.net.Uri v,long ms,Bitmap l,Bitmap[] imgs){plan=p.copy();context=c;video=v;videoMs=ms;images=imgs.clone();brand=p.brand;tag=p.caption;theme=0;seconds=p.seconds;w=p.width();h=p.height();logo=l;shot=imgs.length==0?null:imgs[0];}
    }
    interface Progress {void at(int p);}
    static final int[] ACC={0xffbd83ff,0xffe0e0ed,0xff79f7cf,0xffffb66c,0xffff577c,0xff60c8ff};
    static final int[] DARK={0xff150b28,0xff101018,0xff102e32,0xff271633,0xff2e0c1d,0xff071b37};
    static float clamp(float a){return Math.max(0,Math.min(1,a));}
    static void text(Canvas c,Paint p,String t,float x,float y,float size,int color,boolean bold,float max){p.setShader(null);p.setColor(color);p.setStyle(Paint.Style.FILL);p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);float m=p.measureText(t);if(m>max)p.setTextSize(size*max/m);c.drawText(t,x,y,p);}
    static void image(Canvas c,Paint p,Bitmap b,RectF dst){if(b==null)return;float r=Math.min(dst.width()/b.getWidth(),dst.height()/b.getHeight());float w=b.getWidth()*r,h=b.getHeight()*r; p.setColor(Color.WHITE);p.setShader(null);c.drawBitmap(b,null,new RectF(dst.centerX()-w/2,dst.centerY()-h/2,dst.centerX()+w/2,dst.centerY()+h/2),p);}
    static void draw(Canvas c,Spec s,float time){
        float w=s.w,h=s.h,u=Math.min(w,h)/720f,t=time/s.seconds;int a=ACC[s.theme];Paint p=new Paint(3);
        p.setShader(new RadialGradient(w*.5f,h*(.48f+.08f*(float)Math.sin(time*.8)),Math.max(w,h)*.72f,new int[]{DARK[s.theme],0xff090710},null,Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);p.setShader(null);
        // Seek-safe ambient orbits, deterministic particles, visual rhythm.
        float cx=w*.5f,cy=h*.51f;
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f*u);
        for(int i=0;i<5;i++){float r=(125+i*60+(float)Math.sin(time*.9+i)*12)*u;p.setColor((a&0xffffff)|((36+i*5)<<24));c.save();c.rotate(time*7+i*18,cx,cy);c.drawOval(cx-r,cy-r*.63f,cx+r,cy+r*.63f,p);c.restore();}
        p.setStyle(Paint.Style.FILL);
        if(s.theme==3){p.setColor(0x22ffffff);for(int i=0;i<w;i+=Math.max(1,(int)(45*u)))c.drawRect(i,0,i+u,h,p);for(int i=0;i<h;i+=Math.max(1,(int)(45*u)))c.drawRect(0,i,w,i+u,p);}
        for(int i=0;i<80;i++){float x=(float)((i*97.31+time*(5+i%6)*u)%w),y=(float)((i*151.7+time*(3+i%9)*u)%h);p.setColor((a&0xffffff)|((30+i%95)<<24));c.drawCircle(x,y,(1+i%4)*u,p);}
        int stage=t<.2?0:t<.65?1:2;float local=stage==0?t/.2f:stage==1?(t-.2f)/.45f:(t-.65f)/.35f;
        float fade=clamp(local*8);float shift=(1-fade)*35*u;int alpha=(int)(255*fade);
        c.save();c.translate(0,shift);
        if(stage==1){
            text(c,p,"THE EXPERIENCE",cx,h*.13f,19*u,a,true,w*.8f);
            text(c,p,s.brand,cx,h*.21f,60*u,Color.WHITE,true,w*.86f);
            float ph=Math.min(h*.55f,440*u),pw=ph*.51f;float yy=h*.51f;
            c.save();c.rotate((float)Math.sin(time*.8)*6,cx,yy);
            RectF phone=new RectF(cx-pw/2,yy-ph/2,cx+pw/2,yy+ph/2);
            p.setColor(a);c.drawRoundRect(phone,32*u,32*u,p);
            phone.inset(4*u,4*u);p.setColor(0xff14101e);c.drawRoundRect(phone,28*u,28*u,p);
            phone.inset(10*u,12*u);
            if(s.shot!=null){c.save();Path clip=new Path();clip.addRoundRect(phone,20*u,20*u,Path.Direction.CW);c.clipPath(clip);image(c,p,s.shot,phone);c.restore();}
            else {float r=pw*.30f; p.setShader(new RadialGradient(cx,yy-ph*.13f,r,new int[]{a,DARK[s.theme]},null,Shader.TileMode.CLAMP));c.drawCircle(cx,yy-ph*.13f,r,p);p.setShader(null);text(c,p,"PLAY",cx,yy-ph*.11f,25*u,Color.WHITE,true,pw*.7f);text(c,p,"YOUR MOOD",cx,yy+ph*.14f,19*u,Color.WHITE,true,pw*.8f);p.setColor(a);c.drawRoundRect(cx-pw*.30f,yy+ph*.23f,cx+pw*.30f,yy+ph*.25f,4*u,4*u,p);text(c,p,"◀    II    ▶",cx,yy+ph*.36f,23*u,Color.WHITE,true,pw*.8f);}
            c.restore();
            text(c,p,s.tag,cx,h*.87f,32*u,Color.WHITE,true,w*.85f);
        }else{
            float markY=h*(stage==0?.38f:.35f);float size=150*u;
            if(s.logo!=null)image(c,p,s.logo,new RectF(cx-size,markY-size,cx+size,markY+size));
            else {for(int i=0;i<9;i++){float v=(.25f+.75f*(float)Math.abs(Math.sin(i*.64+time*5)))*(1-Math.abs(i-4)*.10f);float bh=v*150*u;p.setColor(a);float x=cx+(i-4)*22*u;c.drawRoundRect(x-7*u,markY-bh/2,x+7*u,markY+bh/2,9*u,9*u,p);}}
            text(c,p,s.brand,cx,h*.57f,82*u,Color.WHITE,true,w*.88f);
            text(c,p,s.tag,cx,h*.64f,34*u,a,false,w*.88f);
            if(stage==2){RectF r=new RectF(cx-140*u,h*.72f,cx+140*u,h*.72f+54*u);p.setColor(a);c.drawRoundRect(r,27*u,27*u,p);text(c,p,"DISCOVER MORE",cx,r.centerY()+7*u,18*u,0xff100b19,true,r.width()*.9f);}
        }
        c.restore();
        if(alpha<255){p.setColor(((255-alpha)/2)<<24);c.drawRect(0,0,w,h,p);}
        float beat=(time%0.5f)/.5f;
        if(beat<.07f){p.setColor(((int)(28*(1-beat/.07f))<<24)|(a&0xffffff));c.drawRect(0,0,w,h,p);}
    }
    static final class Packet{final byte[] data;final long pts;final int flags;Packet(byte[] d,long p,int f){data=d;pts=p;flags=f;}}
    static final class Audio{MediaFormat format;ArrayList<Packet> packets=new ArrayList<>();}
    static Audio audio(int seconds)throws Exception{
        int rate=44100,total=seconds*rate,pos=0;MediaCodec codec=MediaCodec.createEncoderByType("audio/mp4a-latm");Audio a=new Audio();
        try{MediaFormat f=MediaFormat.createAudioFormat("audio/mp4a-latm",rate,1);f.setInteger(MediaFormat.KEY_AAC_PROFILE,MediaCodecInfo.CodecProfileLevel.AACObjectLC);f.setInteger(MediaFormat.KEY_BIT_RATE,96000);codec.configure(f,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);codec.start();
            boolean inputEnd=false,done=false;MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();int idle=0;
            while(!done){if(!inputEnd){int id=codec.dequeueInputBuffer(10000);if(id>=0){ByteBuffer b=codec.getInputBuffer(id);b.clear();b.order(ByteOrder.LITTLE_ENDIAN);int count=Math.min(Math.min(b.remaining()/2,2048),total-pos);long pts=pos*1000000L/rate;for(int j=0;j<count;j++){double t=(pos+j)/(double)rate,q=t%.5,k=Math.sin(2*Math.PI*(45*q+4*(1-Math.exp(-30*q))))*Math.exp(-12*q);int ni=(int)(t/2)%4;double n=ni==0?55:ni==1?65.406:ni==2?49:73.416;double bass=Math.sin(2*Math.PI*n*t)*Math.exp(-3*q);double chord=(Math.sin(2*Math.PI*n*4*t)+Math.sin(2*Math.PI*n*5*t))*.08;double fade=Math.min(1,Math.min(t/.03,(seconds-t)/.3));b.putShort((short)(28000*(.4*k+.20*bass+chord)*fade));}pos+=count;inputEnd=pos>=total;codec.queueInputBuffer(id,0,count*2,pts,inputEnd?MediaCodec.BUFFER_FLAG_END_OF_STREAM:0);}}
                int id=codec.dequeueOutputBuffer(info,10000);if(id==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){a.format=codec.getOutputFormat();idle=0;}else if(id>=0){ByteBuffer b=codec.getOutputBuffer(id);if(info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){byte[] bytes=new byte[info.size];b.position(info.offset);b.limit(info.offset+info.size);b.get(bytes);a.packets.add(new Packet(bytes,info.presentationTimeUs,info.flags&~MediaCodec.BUFFER_FLAG_END_OF_STREAM));}done=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;codec.releaseOutputBuffer(id,false);idle=0;}else if(++idle>1000)throw new IllegalStateException("Audio encoder timeout");}
            if(a.format==null)throw new IllegalStateException("No audio format");return a;
        }finally{try{codec.stop();}catch(Exception ignored){}codec.release();}
    }
    static Audio sourceAudio(Spec s)throws Exception{
        if(s.video==null)return null;
        if(s.plan.speed!=1)throw new IllegalArgumentException("Original audio requires 1x speed; use mute or beat");
        MediaExtractor ex=new MediaExtractor();try{ex.setDataSource(s.context,s.video,null);int track=-1;MediaFormat f=null;for(int i=0;i<ex.getTrackCount();i++){MediaFormat x=ex.getTrackFormat(i);String m=x.getString(MediaFormat.KEY_MIME);if(m!=null&&m.startsWith("audio/")){if(!m.equals("audio/mp4a-latm"))throw new IllegalArgumentException("Original audio must be AAC; choose mute or beat");track=i;f=x;break;}}if(track<0)return null;
            ex.selectTrack(track);long begin=(long)(s.plan.start*1000000),lead=s.plan.mode.equals("promo")?(long)(s.seconds*.15*1000000):0,limit=Math.min((long)(s.plan.end*1000000),begin+s.seconds*1000000L-lead);ex.seekTo(begin,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);Audio a=new Audio();a.format=f;ByteBuffer b=ByteBuffer.allocate(2*1024*1024);while(true){long pts=ex.getSampleTime();if(pts<0||pts>=limit)break;b.clear();int size=ex.readSampleData(b,0);if(size<0)break;if(pts>=begin&&size>0){byte[] data=new byte[size];b.position(0);b.get(data);a.packets.add(new Packet(data,pts-begin+lead,0));}if(!ex.advance())break;}return a.packets.isEmpty()?null:a;
        }finally{ex.release();}
    }
    static void export(Spec s,File file,Progress progress)throws Exception{
        Audio audio=s.plan.audio.equals("beat")?audio(s.seconds):s.plan.audio.equals("original")?sourceAudio(s):null;
        MediaCodec codec=MediaCodec.createEncoderByType("video/avc");MediaMuxer mux=null;Surface surface=null;GL gl=null;Bitmap frame=null;boolean started=false;EditorRenderer.Frames source=null;
        try{if(s.video!=null)source=new EditorRenderer.Frames(s.context,s.video,Math.max(s.w,s.h));MediaFormat f=MediaFormat.createVideoFormat("video/avc",s.w,s.h);f.setInteger(MediaFormat.KEY_COLOR_FORMAT,MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);f.setInteger(MediaFormat.KEY_BIT_RATE,s.w*s.h*5);f.setInteger(MediaFormat.KEY_FRAME_RATE,FPS);f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL,1);codec.configure(f,null,null,MediaCodec.CONFIGURE_FLAG_ENCODE);surface=codec.createInputSurface();codec.start();gl=new GL(surface,s.w,s.h);mux=new MediaMuxer(file.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);int audioTrack=audio==null?-1:mux.addTrack(audio.format),videoTrack=-1;frame=Bitmap.createBitmap(s.w,s.h,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(frame);MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();boolean eos=false;
            for(int i=0;i<=s.seconds*FPS;i++){
                if(i<s.seconds*FPS){float time=i/(float)FPS;Bitmap sourceFrame=source==null?null:source.get(EditorRenderer.videoTime(s,(i/2*2)/(float)FPS));EditorRenderer.draw(c,s,time,sourceFrame);gl.frame(frame,i*1000000000L/FPS);if(i%FPS==0)progress.at(i*95/(s.seconds*FPS));}else codec.signalEndOfInputStream();
                int tries=0;while(!eos){int id=codec.dequeueOutputBuffer(info,i==s.seconds*FPS?10000:0);if(id==MediaCodec.INFO_TRY_AGAIN_LATER){if(i<s.seconds*FPS)break;if(++tries>1000)throw new IllegalStateException("Video encoder timeout");continue;}if(id==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){videoTrack=mux.addTrack(codec.getOutputFormat());mux.start();started=true;continue;}if(id>=0){ByteBuffer b=codec.getOutputBuffer(id);if(info.size>0&&(info.flags&MediaCodec.BUFFER_FLAG_CODEC_CONFIG)==0){if(!started)throw new IllegalStateException("Muxer not ready");b.position(info.offset);b.limit(info.offset+info.size);mux.writeSampleData(videoTrack,b,info);}eos=(info.flags&MediaCodec.BUFFER_FLAG_END_OF_STREAM)!=0;codec.releaseOutputBuffer(id,false);tries=0;}}
            }
            if(!started||!eos)throw new IllegalStateException("Incomplete video");if(audio!=null)for(Packet p:audio.packets){info.set(0,p.data.length,p.pts,p.flags);mux.writeSampleData(audioTrack,ByteBuffer.wrap(p.data),info);}mux.stop();started=false;progress.at(100);
        }finally{if(source!=null)source.close();if(gl!=null)gl.close();if(surface!=null)surface.release();try{codec.stop();}catch(Exception ignored){}codec.release();if(mux!=null){if(started)try{mux.stop();}catch(Exception ignored){}mux.release();}if(frame!=null)frame.recycle();}
    }
    static final class GL {
        EGLDisplay display;EGLContext context;EGLSurface target;int program,texture,w,h;FloatBuffer vertices;
        GL(Surface surface,int width,int height){w=width;h=height;display=EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);int[] version=new int[2];if(!EGL14.eglInitialize(display,version,0,version,1))throw new IllegalStateException("EGL init failed");int[] attrs={EGL14.EGL_RED_SIZE,8,EGL14.EGL_GREEN_SIZE,8,EGL14.EGL_BLUE_SIZE,8,EGL14.EGL_RENDERABLE_TYPE,EGL14.EGL_OPENGL_ES2_BIT,0x3142,1,EGL14.EGL_NONE};EGLConfig[] configs=new EGLConfig[1];int[] num=new int[1];if(!EGL14.eglChooseConfig(display,attrs,0,configs,0,1,num,0)||num[0]==0)throw new IllegalStateException("No encoder EGL config");context=EGL14.eglCreateContext(display,configs[0],EGL14.EGL_NO_CONTEXT,new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION,2,EGL14.EGL_NONE},0);target=EGL14.eglCreateWindowSurface(display,configs[0],surface,new int[]{EGL14.EGL_NONE},0);if(!EGL14.eglMakeCurrent(display,target,target,context))throw new IllegalStateException("EGL make current failed");
            int vs=shader(GLES20.GL_VERTEX_SHADER,"attribute vec2 pos;attribute vec2 uv;varying vec2 v;void main(){gl_Position=vec4(pos,0.,1.);v=uv;}");int fs=shader(GLES20.GL_FRAGMENT_SHADER,"precision mediump float;varying vec2 v;uniform sampler2D tex;void main(){gl_FragColor=texture2D(tex,v);}");program=GLES20.glCreateProgram();GLES20.glAttachShader(program,vs);GLES20.glAttachShader(program,fs);GLES20.glLinkProgram(program);int[] linked=new int[1];GLES20.glGetProgramiv(program,GLES20.GL_LINK_STATUS,linked,0);if(linked[0]==0)throw new IllegalStateException(GLES20.glGetProgramInfoLog(program));GLES20.glDeleteShader(vs);GLES20.glDeleteShader(fs);int[] ids=new int[1];GLES20.glGenTextures(1,ids,0);texture=ids[0];GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,texture);GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MIN_FILTER,GLES20.GL_LINEAR);GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_MAG_FILTER,GLES20.GL_LINEAR);GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_WRAP_S,GLES20.GL_CLAMP_TO_EDGE);GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D,GLES20.GL_TEXTURE_WRAP_T,GLES20.GL_CLAMP_TO_EDGE);vertices=ByteBuffer.allocateDirect(64).order(ByteOrder.nativeOrder()).asFloatBuffer();vertices.put(new float[]{-1,-1,0,1,1,-1,1,1,-1,1,0,0,1,1,1,0}).position(0);}
        int shader(int type,String source){int s=GLES20.glCreateShader(type);GLES20.glShaderSource(s,source);GLES20.glCompileShader(s);int[] ok=new int[1];GLES20.glGetShaderiv(s,GLES20.GL_COMPILE_STATUS,ok,0);if(ok[0]==0)throw new IllegalStateException(GLES20.glGetShaderInfoLog(s));return s;}
        void frame(Bitmap b,long pts){GLES20.glViewport(0,0,w,h);GLES20.glUseProgram(program);GLES20.glActiveTexture(GLES20.GL_TEXTURE0);GLES20.glBindTexture(GLES20.GL_TEXTURE_2D,texture);GLUtils.texImage2D(GLES20.GL_TEXTURE_2D,0,b,0);int p=GLES20.glGetAttribLocation(program,"pos"),u=GLES20.glGetAttribLocation(program,"uv");vertices.position(0);GLES20.glVertexAttribPointer(p,2,GLES20.GL_FLOAT,false,16,vertices);GLES20.glEnableVertexAttribArray(p);vertices.position(2);GLES20.glVertexAttribPointer(u,2,GLES20.GL_FLOAT,false,16,vertices);GLES20.glEnableVertexAttribArray(u);GLES20.glUniform1i(GLES20.glGetUniformLocation(program,"tex"),0);GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,4);EGLExt.eglPresentationTimeANDROID(display,target,pts);if(!EGL14.eglSwapBuffers(display,target))throw new IllegalStateException("Encoder surface swap failed");}
        void close(){EGL14.eglMakeCurrent(display,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_SURFACE,EGL14.EGL_NO_CONTEXT);EGL14.eglDestroySurface(display,target);EGL14.eglDestroyContext(display,context);EGL14.eglReleaseThread();EGL14.eglTerminate(display);}
    }
}
