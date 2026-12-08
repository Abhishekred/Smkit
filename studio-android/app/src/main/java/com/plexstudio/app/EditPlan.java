package com.plexstudio.app;

import java.util.*;
import java.util.regex.*;
import org.json.JSONObject;

final class EditPlan {
    String brand="MusicPlex",caption="Feel every beat.",mode="promo",ratio="9:16",look="neon",motion="zoom",fit="contain",audio="beat",transition="fade",unsupported="";
    int seconds=15,quality=720; double start=0,end=-1,speed=1; boolean text=true,watermark=false;
    static Set<String> set(String... values){return new HashSet<>(Arrays.asList(values));}
    static final Set<String> LOOK=set("neon","cinematic","warm","cool","mono","natural","crimson","aurora");
    static final Set<String> MOTION=set("none","zoom","pan","shake");
    static final Set<String> AUDIO=set("beat","mute","original");
    EditPlan copy(){return from(json());}
    JSONObject json(){JSONObject o=new JSONObject();try{o.put("brand",brand).put("caption",caption).put("mode",mode).put("ratio",ratio).put("look",look).put("motion",motion).put("fit",fit).put("audio",audio).put("transition",transition).put("seconds",seconds).put("quality",quality).put("start",start).put("end",end).put("speed",speed).put("text",text).put("unsupported",unsupported);}catch(Exception e){throw new IllegalStateException(e);}return o;}
    static String choice(JSONObject j,String k,String d,Set<String>s){String v=j.optString(k,d);return s.contains(v)?v:d;}
    static double number(double v,double fallback,double min,double max){return Double.isFinite(v)?Math.max(min,Math.min(max,v)):fallback;}
    static String shortText(String s,int n){s=s.trim();return s.length()>n?s.substring(0,n):s;}
    static EditPlan from(JSONObject j){EditPlan p=new EditPlan();p.brand=shortText(j.optString("brand",p.brand),70);p.caption=shortText(j.optString("caption",p.caption),100);p.mode=choice(j,"mode",p.mode,set("promo","edit"));p.ratio=choice(j,"ratio",p.ratio,set("9:16","16:9","1:1"));p.look=choice(j,"look",p.look,LOOK);p.motion=choice(j,"motion",p.motion,MOTION);p.fit=choice(j,"fit",p.fit,set("contain","cover"));p.audio=choice(j,"audio",p.audio,AUDIO);p.transition=choice(j,"transition",p.transition,set("fade","cut","flash"));p.seconds=(int)number(j.optDouble("seconds",15),15,1,60);p.quality=j.optInt("quality",720)==1080?1080:720;p.start=number(j.optDouble("start",0),0,0,86400);p.end=number(j.optDouble("end",-1),-1,-1,86400);p.speed=number(j.optDouble("speed",1),1,.25,4);p.text=j.optBoolean("text",true);p.unsupported=shortText(j.optString("unsupported",""),400);return p;}
    int width(){return ratio.equals("16:9")?quality*16/9:quality;}int height(){return ratio.equals("9:16")?quality*16/9:quality;}
    void normalize(long ms,boolean images){
        if(ms>0){double len=ms/1000.0;start=Math.min(start,Math.max(0,len-.05));if(end<=start||end>len)end=len;if(!audio.equals("mute")&&!audio.equals("beat")&&speed!=1){audio="mute";note("Original audio cannot be speed-adjusted in this version; muted.");}if(mode.equals("edit")){int available=Math.max(1,(int)Math.ceil((end-start)/speed));if(seconds>available){seconds=available;note("Duration limited to the selected footage.");}}}
        else{start=0;end=-1;speed=1;if(audio.equals("original")){audio="mute";note("No video audio source.");}if(mode.equals("edit")&&!images){mode="promo";note("Import media to edit existing footage.");}}
    }
    void note(String s){unsupported=shortText((unsupported.isEmpty()?"":unsupported+" ")+s,400);}
    String summary(){return mode.toUpperCase(Locale.ROOT)+" • "+seconds+"s • "+ratio+" • "+quality+"p\n"+look+" / "+motion+" / "+fit+" / "+transition+"\nAudio: "+audio+" • Speed: "+speed+"x"+(end>start?String.format(Locale.US," • Trim %.2f–%.2fs",start,end):"")+"\n"+(text?"Text: "+(mode.equals("promo")?brand+" — ":"")+caption:"No text")+(unsupported.isEmpty()?"":"\nNote: "+unsupported);}
    static boolean has(String q,String regex){return Pattern.compile(regex,Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(q).find();}
    static Matcher match(String q,String regex){return Pattern.compile(regex,Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(q);}
    static EditPlan local(String input,EditPlan previous,long videoMs,boolean images){
        EditPlan p=previous.copy();p.unsupported="";String q=input.toLowerCase(Locale.ROOT);int n=0;
        if(has(q,"\\b(promo|trailer|advert|advertisement|product reveal|app showcase)\\b")){p.mode="promo";n++;}
        if(has(q,"\\b(edit|reel|montage|footage|full screen|fullscreen|clip)\\b")&&(videoMs>0||images)){p.mode="edit";n++;}
        if(has(q,"9\\s*:\\s*16|vertical|portrait|shorts|reels?")){p.ratio="9:16";n++;}else if(has(q,"16\\s*:\\s*9|landscape|horizontal|widescreen")){p.ratio="16:9";n++;}else if(has(q,"1\\s*:\\s*1|square")){p.ratio="1:1";n++;}
        if(has(q,"1080p|full\\s*hd|1080\\b")){p.quality=1080;n++;}else if(has(q,"720p|720\\b")){p.quality=720;n++;}
        if(has(q,"black\\s*(?:and|&|&)\\s*white|b&w|monochrome|grayscale|black white|ब्लैक एंड व्हाइट")){p.look="mono";n++;}else if(has(q,"cinematic|cinema|film look|movie look|सिनेमैटिक")){p.look="cinematic";n++;}else if(has(q,"neon|purple|violet")){p.look="neon";n++;}else if(has(q,"warm|golden|orange|sunset")){p.look="warm";n++;}else if(has(q,"cool|blue|teal")){p.look="cool";n++;}else if(has(q,"red|crimson")){p.look="crimson";n++;}else if(has(q,"aurora|green|mint")){p.look="aurora";n++;}else if(has(q,"natural|original color|no filter")){p.look="natural";n++;}
        if(has(q,"no zoom|no motion|static|stabilize|stable")){p.motion="none";n++;}else if(has(q,"zoom|push in|ken burns")){p.motion="zoom";n++;}else if(has(q,"pan|slide")){p.motion="pan";n++;}else if(has(q,"shake|glitch")){p.motion="shake";n++;}
        if(has(q,"no crop|uncropped|fit|contain")){p.fit="contain";n++;}else if(has(q,"crop|fill screen|full bleed|fullscreen|full screen")){p.fit="cover";n++;}
        if(has(q,"no transition|hard cut|jump cut")){p.transition="cut";n++;}else if(has(q,"flash|beat drop|beat sync")){p.transition="flash";n++;}else if(has(q,"fade|smooth transition|dissolve")){p.transition="fade";n++;}
        if(has(q,"mute|silent|no music|no audio|remove audio|sound hata|audio hata|music hata|bina music")){p.audio="mute";n++;}else if(has(q,"original audio|original sound|keep audio|keep sound|asli audio")){p.audio="original";n++;}else if(has(q,"music|beat|soundtrack|background song")){p.audio="beat";n++;}
        Matcher m=match(q,"(?:from|trim\\s*)?\\s*(\\d+(?:\\.\\d+)?)\\s*(?:s(?:ec(?:ond)?s?)?)?\\s*(?:to|se|[-–—])\\s*(\\d+(?:\\.\\d+)?)\\s*(?:s(?:ec(?:ond)?s?)?)?(?=\\s|$|[,.;])");
        boolean explicitDuration=false,trim=false;
        if(m.find()&&videoMs>0){double a=Double.parseDouble(m.group(1)),b=Double.parseDouble(m.group(2));if(b>a){p.start=a;p.end=b;trim=true;n++;}}
        m=match(q,"(?:first|pehle)\\s*(\\d+(?:\\.\\d+)?)\\s*(?:s|sec|seconds)\\b");if(m.find()&&videoMs>0){p.start=0;p.end=Double.parseDouble(m.group(1));trim=true;n++;}
        m=match(q,"(?:last|aakhri|akhri)\\s*(\\d+(?:\\.\\d+)?)\\s*(?:s|sec|seconds)\\b");if(m.find()&&videoMs>0){p.start=Math.max(0,videoMs/1000.0-Double.parseDouble(m.group(1)));p.end=videoMs/1000.0;trim=true;n++;}
        m=match(q,"(\\d+(?:\\.\\d+)?)\\s*[x×](?=\\s|$|[,.;])");if(m.find()){p.speed=number(Double.parseDouble(m.group(1)),1,.25,4);n++;}else if(has(q,"slow\\s*mo|slow motion|slow kar")){p.speed=.5;n++;}else if(has(q,"speed up|fast kar|fast motion")){p.speed=2;n++;}else if(has(q,"normal speed")){p.speed=1;n++;}
        if(trim&&p.end>p.start)p.seconds=(int)Math.max(1,Math.min(60,Math.ceil((p.end-p.start)/p.speed)));
        else {m=match(q,"\\b(\\d{1,2})\\s*(?:seconds?|secs?|sec|s|second ka)\\b");if(m.find()){p.seconds=Math.max(1,Math.min(60,Integer.parseInt(m.group(1))));explicitDuration=true;n++;}}
        m=match(input,"(?:caption|text|tagline|title|likho|likh|add text)\\s*[:=]?\\s*[\"“]([^\"”]+)[\"”]");if(m.find()){p.caption=shortText(m.group(1),100);p.text=true;n++;}
        m=match(input,"(?:brand|app name)\\s*[:=]?\\s*[\"“]([^\"”]+)[\"”]");if(m.find()){p.brand=shortText(m.group(1),70);n++;}
        if(has(q,"no text|remove text|text hata|bina text")){p.text=false;n++;}
        if(has(q,"musicplex")){p.brand="MusicPlex";n++;}else if(has(q,"animeplex")){p.brand="AnimePlex";n++;}
        if(videoMs>0&&!trim&&!explicitDuration&&p.mode.equals("edit")&&p.end>p.start&&has(q,"speed|slow|fast|[0-9]x"))p.seconds=(int)Math.max(1,Math.min(60,Math.ceil((p.end-p.start)/p.speed)));
        if(has(q,"remove background|object remov|remove person|face swap|voiceover|auto subtitle|auto caption|generate video|ai video|lip sync|same style as|match reference"))p.note("Semantic/generative edits are not supported.");
        if(n==0)p.note("No supported command detected. Try trim 2–10, cinematic, 9:16, zoom, mute, or quoted text.");
        else p.note("Offline parser applied recognized commands only.");
        p.normalize(videoMs,images);return p;
    }
}
