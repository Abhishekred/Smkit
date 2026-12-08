package com.plexstudio.app;

import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

final class GroqPlanner {
    static EditPlan plan(String key,String model,String prompt,EditPlan base,long ms,int photos)throws Exception{
        JSONObject body=new JSONObject();
        String rules="You are a video EDIT PLAN translator, not a video generator. Return one JSON object containing all current plan fields, updating only requested fields. Understand English, Hindi and Hinglish. Allowed mode promo or edit; ratio 9:16,16:9,1:1; look neon,cinematic,warm,cool,mono,natural,crimson,aurora; motion none,zoom,pan,shake; fit contain,cover; audio beat,mute,original (original AAC only at 1x); transition fade,cut,flash; seconds integer 1-60; quality 720 or 1080; start and end in seconds, end -1 means end of source; speed 0.25-4; text boolean; brand <=70 chars; caption <=100 chars; unsupported string. For trimming source, set duration to ceil((end-start)/speed), max 60, unless shorter duration requested. For direct video edits use mode edit. You have only media count/duration, not media contents. Never claim to analyze visuals. Report unsupported requests such as object removal, generated footage, subtitles from speech, voiceover or matching reference style in unsupported. Do not invent content. Return JSON only.";
        body.put("model",model.trim()).put("temperature",0.2).put("max_completion_tokens",1024).put("response_format",new JSONObject().put("type","json_object"));
        JSONArray msgs=new JSONArray();msgs.put(new JSONObject().put("role","system").put("content",rules));msgs.put(new JSONObject().put("role","user").put("content",new JSONObject().put("current_plan",base.json()).put("video_seconds",ms/1000.0).put("image_count",photos).put("instruction",prompt).toString()));body.put("messages",msgs);
        HttpURLConnection c=(HttpURLConnection)new URL("https://api.groq.com/openai/v1/chat/completions").openConnection();
        try{c.setConnectTimeout(20000);c.setReadTimeout(45000);c.setInstanceFollowRedirects(false);c.setRequestMethod("POST");c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("Authorization","Bearer "+key.trim());c.setDoOutput(true);try(OutputStream out=c.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}int status=c.getResponseCode();if(status!=200)throw new IOException("Groq HTTP "+status+" (check key, model or quota)");StringBuilder raw=new StringBuilder();try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))){String line;while((line=r.readLine())!=null){raw.append(line);if(raw.length()>100000)throw new IOException("AI response too large");}}JSONObject j=new JSONObject(raw.toString());String content=j.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");JSONObject patch=new JSONObject(content);JSONObject merged=base.json();merged.put("unsupported","");java.util.Iterator<String> keys=patch.keys();while(keys.hasNext()){String k=keys.next();if(merged.has(k))merged.put(k,patch.get(k));}EditPlan p=EditPlan.from(merged);p.normalize(ms,photos>0);return p;}finally{c.disconnect();}
    }
}
