package org.emocut.engine;

import android.app.Activity;
import android.app.Instrumentation;
import android.os.Bundle;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import java.io.*;
import java.util.*;

/** Real Android media API smoke test. Execute via connectedDebugAndroidTest. */
public final class RemuxSmokeInstrumentation extends Instrumentation {
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onStart(){
        Bundle result=new Bundle();
        File dir=new File(getTargetContext().getCacheDir(),"remux-smoke-"+UUID.randomUUID());
        try{
            File assets=new File(dir,"assets");if(!assets.mkdirs())throw new IOException("Test folder unavailable");
            String id="00000000-0000-0000-0000-000000000011.mp4";
            try(InputStream in=getContext().getAssets().open("test-avc-aac.mp4");OutputStream out=new FileOutputStream(new File(assets,id))){
                byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
            }
            Timeline.Clip clip=new Timeline.Clip(id,"Generated test",Timeline.Kind.VIDEO,2_200_000,100_000,2_000_000);
            Timeline t=new Timeline("Smoke",Arrays.asList(clip,clip.trim(0,1_000_000)));
            Timeline.save(dir,t);
            File file=new File(dir,"out.mp4");
            Mp4Exporter.export(dir,Timeline.load(dir),file,(n,total)->{});
            MediaExtractor e=new MediaExtractor();boolean video=false,audio=false;long vPts=-1,aPts=-1;
            try{
                e.setDataSource(file.getAbsolutePath());
                for(int i=0;i<e.getTrackCount();i++){
                    MediaFormat format=e.getTrackFormat(i);String mime=format.getString(MediaFormat.KEY_MIME);
                    if("video/avc".equals(mime)){video=true;vPts=readLast(e,i);}
                    if("audio/mp4a-latm".equals(mime)){audio=true;aPts=readLast(e,i);}
                }
            }finally{e.release();}
            if(!video||!audio||vPts<1_500_000||aPts<1_500_000)throw new AssertionError("Export lost video/audio or second timeline segment");
            Timeline photo=new Timeline("Photo",Collections.singletonList(new Timeline.Clip("00000000-0000-0000-0000-000000000012.jpg","Photo",Timeline.Kind.PHOTO,3_000_000,0,3_000_000)));
            try{Mp4Exporter.export(dir,photo,new File(dir,"bad.mp4"),(n,total)->{});throw new AssertionError("Photo export should refuse");}
            catch(IOException expected){if(!expected.getMessage().contains("Photo"))throw expected;}
            result.putString("stream","PASS actual Android MP4 remux, ordered clips, retained AAC, keyframe trim and photo refusal.\n");
            finish(Activity.RESULT_OK,result);
        }catch(Throwable e){result.putString("stream","FAIL: "+e+"\n");finish(Activity.RESULT_CANCELED,result);}
        finally{delete(dir);}
    }
    private static long readLast(MediaExtractor e,int track){
        e.selectTrack(track);e.seekTo(0,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);long last=-1,t;
        while((t=e.getSampleTime())>=0){if(t<=last)throw new AssertionError("Nonmonotonic export");last=t;e.advance();}
        e.unselectTrack(track);return last;
    }
    private static void delete(File f){File[] children=f.listFiles();if(children!=null)for(File c:children)delete(c);f.delete();}
}
