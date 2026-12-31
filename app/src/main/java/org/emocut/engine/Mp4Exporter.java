package org.emocut.engine;

import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;

/** Lossless sample remuxer for a deliberately narrow, honest export contract.
 * No encoding, resampling, still-photo compositing or external media service.
 */
final class Mp4Exporter {
    interface Progress { void onClip(int n,int total); }
    private record Tracks(int video, int audio, MediaFormat v, MediaFormat a, int rotation) {}
    private record Run(long lastUs,long stepUs,int samples) {
        long endUs(){return lastUs+stepUs;}
    }

    private static Tracks inspect(File file)throws IOException{
        int v=-1,a=-1,rotation=0;
        MediaFormat video=null,audio=null;
        MediaExtractor e=new MediaExtractor();
        try{
            e.setDataSource(file.getAbsolutePath());
            for(int i=0;i<e.getTrackCount();i++){
                MediaFormat f=e.getTrackFormat(i);
                String mime=f.getString(MediaFormat.KEY_MIME);
                if(mime==null)continue;
                if(mime.startsWith("video/")){
                    if(v>=0)throw new IOException("Multiple video tracks are not supported.");
                    if(!mime.equals("video/avc"))throw new IOException("Export requires H.264/AVC video.");
                    v=i;video=f;
                }else if(mime.startsWith("audio/")){
                    if(a>=0)throw new IOException("Multiple audio tracks are not supported.");
                    if(!mime.equals("audio/mp4a-latm"))throw new IOException("Export requires AAC audio.");
                    a=i;audio=f;
                }
            }
            if(v<0)throw new IOException("No supported video track.");
        }finally{e.release();}
        MediaMetadataRetriever m=new MediaMetadataRetriever();
        try{
            m.setDataSource(file.getAbsolutePath());
            String r=m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION);
            if(r!=null)rotation=Integer.parseInt(r);
            if(rotation!=0&&rotation!=90&&rotation!=180&&rotation!=270)throw new IOException("Unsupported video rotation.");
        }finally{try{m.release();}catch(IOException ignored){}}
        return new Tracks(v,a,video,audio,rotation);
    }

    private static boolean sameInt(MediaFormat a,MediaFormat b,String key){
        return a.containsKey(key)==b.containsKey(key)&&(!a.containsKey(key)||a.getInteger(key)==b.getInteger(key));
    }
    private static boolean sameBytes(MediaFormat a,MediaFormat b,String key){
        ByteBuffer x=a.getByteBuffer(key),y=b.getByteBuffer(key);
        return x==null?y==null:y!=null&&x.duplicate().equals(y.duplicate());
    }
    private static boolean sameConfig(MediaFormat a,MediaFormat b,String... ints){
        if(a==null||b==null)return a==b;
        if(!Objects.equals(a.getString(MediaFormat.KEY_MIME),b.getString(MediaFormat.KEY_MIME)))return false;
        for(String s:ints)if(!sameInt(a,b,s))return false;
        for(int i=0;i<4;i++)if(!sameBytes(a,b,"csd-"+i))return false;
        return true;
    }
    private static boolean compatible(Tracks a,Tracks b){
        return a.rotation()==b.rotation()
            &&sameConfig(a.v(),b.v(),MediaFormat.KEY_WIDTH,MediaFormat.KEY_HEIGHT,"color-standard","color-range","color-transfer")
            &&sameConfig(a.a(),b.a(),MediaFormat.KEY_SAMPLE_RATE,MediaFormat.KEY_CHANNEL_COUNT);
    }
    private static long videoStart(File file,int track,long requested,long end)throws IOException{
        MediaExtractor e=new MediaExtractor();
        try{
            e.setDataSource(file.getAbsolutePath());e.selectTrack(track);
            e.seekTo(requested,MediaExtractor.SEEK_TO_NEXT_SYNC);
            long t=e.getSampleTime();
            if(t<requested||t>=end||(e.getSampleFlags()&MediaExtractor.SAMPLE_FLAG_SYNC)==0)
                throw new IOException("No video keyframe inside a trim. Move the in-point earlier or extend the end.");
            return t;
        }finally{e.release();}
    }
    private static int getInt(MediaFormat f,String key,int fallback){
        try{return f.containsKey(key)?f.getInteger(key):fallback;}catch(RuntimeException e){return fallback;}
    }
    /** Stream both tracks chronologically so the platform muxer is never
     * forced to queue an entire video track while waiting for audio. */
    private static final class Cursor implements AutoCloseable {
        final MediaExtractor extractor=new MediaExtractor();
        final boolean video;final long start,end;final int outputTrack;
        long last=-1,step;int count=0;
        Cursor(File file,int track,MediaFormat format,boolean video,long start,long end,int outputTrack)throws IOException{
            this.video=video;this.start=start;this.end=end;this.outputTrack=outputTrack;
            step=video?1_000_000L/Math.max(1,getInt(format,MediaFormat.KEY_FRAME_RATE,30)):
                1_024_000_000L/Math.max(1,getInt(format,MediaFormat.KEY_SAMPLE_RATE,48_000));
            boolean opened=false;
            try{
                extractor.setDataSource(file.getAbsolutePath());extractor.selectTrack(track);
                extractor.seekTo(start,MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
                while(extractor.getSampleTime()>=0&&extractor.getSampleTime()<start)extractor.advance();
                opened=true;
            }finally{if(!opened)extractor.release();}
        }
        long next(){
            long t=extractor.getSampleTime();
            return t<start||t>=end?Long.MAX_VALUE:t;
        }
        void write(MediaMuxer mux,ByteBuffer sample,long offset)throws IOException{
            long t=next();if(t==Long.MAX_VALUE)throw new IOException("No remaining sample.");
            int flags=extractor.getSampleFlags();
            if((flags&MediaExtractor.SAMPLE_FLAG_ENCRYPTED)!=0||(flags&MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME)!=0)
                throw new IOException("Encrypted or partial encoded samples are not supported.");
            long here=t-start;
            if(last>=0&&here<=last)throw new IOException("Reordered/nonmonotonic timestamps require transcoding, unavailable in this version.");
            if(count==0&&video&&((flags&MediaExtractor.SAMPLE_FLAG_SYNC)==0||t!=start))
                throw new IOException("Trim does not start on a keyframe.");
            sample.clear();
            if(android.os.Build.VERSION.SDK_INT>=28&&extractor.getSampleSize()>sample.capacity())throw new IOException("Encoded sample exceeds export limit.");
            int n=extractor.readSampleData(sample,0);
            if(n<=0||n>sample.capacity())throw new IOException("Unreadable or oversized encoded sample.");
            MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
            info.set(0,n,Math.addExact(offset,here),(flags&MediaExtractor.SAMPLE_FLAG_SYNC)!=0?MediaCodec.BUFFER_FLAG_KEY_FRAME:0);
            mux.writeSampleData(outputTrack,sample,info);
            if(last>=0)step=Math.min(1_000_000L,here-last);
            last=here;count++;extractor.advance();
        }
        Run run()throws IOException{
            if(count==0)throw new IOException(video?"No video samples in the trim.":"The chosen audio track has no samples in the trim. Audio will not be silently discarded.");
            return new Run(last,Math.max(1,step),count);
        }
        public void close(){extractor.release();}
    }
    private static long copyClip(File file,Tracks tracks,long start,long end,long offset,MediaMuxer mux,int outVideo,int outAudio,ByteBuffer sample)throws IOException{
        try(Cursor v=new Cursor(file,tracks.video(),tracks.v(),true,start,end,outVideo);
            Cursor a=outAudio<0?null:new Cursor(file,tracks.audio(),tracks.a(),false,start,end,outAudio)){
            while(true){
                long vt=v.next(),at=a==null?Long.MAX_VALUE:a.next();
                if(vt==Long.MAX_VALUE&&at==Long.MAX_VALUE)break;
                if(vt<=at)v.write(mux,sample,offset);else a.write(mux,sample,offset);
            }
            long duration=v.run().endUs();
            if(a!=null)duration=Math.max(duration,a.run().endUs());
            return duration;
        }
    }
    static void export(File directory,Timeline timeline,File output,Progress callback)throws IOException{
        if(timeline.clips().isEmpty())throw new IOException("Add a video first.");
        ArrayList<File> files=new ArrayList<>();ArrayList<Tracks> tracks=new ArrayList<>();ArrayList<Long> starts=new ArrayList<>();
        for(Timeline.Clip c:timeline.clips()){
            if(c.kind()!=Timeline.Kind.VIDEO)throw new IOException("Photo clips can be imported and previewed, but MP4 photo rendering is not implemented. Remove the photos or use a video-only project.");
            File f=Timeline.asset(directory,c);Tracks t=inspect(f);
            if(!tracks.isEmpty()&&!compatible(tracks.get(0),t))
                throw new IOException("Videos must have matching H.264 resolution, codec settings, color metadata, rotation, and AAC audio format/presence. This engine does not transcode yet.");
            files.add(f);tracks.add(t);starts.add(videoStart(f,t.video(),c.inUs(),c.outUs()));
        }
        Tracks first=tracks.get(0);MediaMuxer mux=null;boolean started=false,succeeded=false;
        try{
            mux=new MediaMuxer(output.getAbsolutePath(),MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            int outVideo=mux.addTrack(first.v());int outAudio=first.audio()<0?-1:mux.addTrack(first.a());
            mux.setOrientationHint(first.rotation());mux.start();started=true;
            ByteBuffer sample=ByteBuffer.allocateDirect(16*1024*1024);
            long offset=0;
            for(int i=0;i<files.size();i++){
                callback.onClip(i+1,files.size());
                Tracks tr=tracks.get(i);Timeline.Clip clip=timeline.clips().get(i);
                long start=starts.get(i);
                long run=copyClip(files.get(i),tr,start,clip.outUs(),offset,mux,outVideo,outAudio,sample);
                offset=Math.addExact(offset,run);
            }
            mux.stop();started=false;succeeded=true;
        }catch(RuntimeException e){throw new IOException("MP4 export failed safely: "+e.getMessage(),e);}
        finally{
            if(mux!=null){
                if(started)try{mux.stop();}catch(RuntimeException ignored){}
                try{mux.release();}catch(RuntimeException ignored){}
            }
            if(!succeeded)output.delete();
        }
        if(!output.isFile()||output.length()==0)throw new IOException("No MP4 data was written.");
    }
}
