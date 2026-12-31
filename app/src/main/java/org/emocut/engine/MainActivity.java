package org.emocut.engine;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Native Android editing surface. All media and documents are local to this app. */
public final class MainActivity extends Activity {
    private static final int PICK=41,SAVE=42;
    private static final int BG=0xff10181d,CARD=0xff1c2a30,CARD2=0xff293b42,TEXT=0xfff0f6f5,
        MUTED=0xffaec4c6,MINT=0xff93f2ce,DARK=0xff102a24,ORANGE=0xfff0ae75;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private File root,project,stagedExport;
    private Timeline timeline;
    private int selected=0,previewToken=0,playToken=0;
    private boolean busy=false,sequence=false,playing=false;
    private LinearLayout screen;
    private FrameLayout preview;
    private TextView status,playButton;
    private VideoView video;
    private final Runnable tick=new Runnable(){public void run(){
        if(!playing||video==null||timeline==null)return;
        Timeline.Clip c=timeline.clips().get(selected);
        if((long)video.getCurrentPosition()*1000>=c.outUs()-35_000||!video.isPlaying()&&video.getCurrentPosition()>c.inUs()/1000+100){nextPlayback();return;}
        main.postDelayed(this,80);
    }};
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);root=new File(getFilesDir(),"projects");root.mkdirs();
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        if(android.os.Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(true);
        if(saved!=null){
            String pending=saved.getString("staged");
            if(pending!=null&&pending.matches("emocut-[0-9]+\\.mp4")){File f=new File(getCacheDir(),pending);if(f.isFile())stagedExport=f;}
            String id=saved.getString("project");if(id!=null&&id.matches("[a-f0-9-]{36}")){openProject(new File(root,id));return;}
        }
        showHome();
    }
    @Override public void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);if(project!=null)out.putString("project",project.getName());if(stagedExport!=null)out.putString("staged",stagedExport.getName());}
    @Override protected void onPause(){super.onPause();pausePlayback();}
    @Override protected void onDestroy(){stopPreview();worker.shutdown();super.onDestroy();}
    @Override public void onBackPressed(){
        if(busy){notice("Please wait for the current task.");return;}
        if(project!=null){showHome();return;}
        super.onBackPressed();
    }
    private int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    private GradientDrawable shape(int color,int corner){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(corner));return d;
    }
    private TextView label(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);
        return t;
    }
    private TextView button(String title,boolean primary,Runnable action){
        TextView t=label(title,14,primary?DARK:TEXT,true);
        t.setGravity(Gravity.CENTER);t.setPadding(dp(10),dp(10),dp(10),dp(10));
        t.setMinHeight(dp(44));t.setBackground(shape(primary?MINT:CARD2,9));
        t.setOnClickListener(v->{if(!busy)action.run();else notice("Work in progress…");});return t;
    }
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void add(LinearLayout where,View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(8);where.addView(v,p);}
    private void weight(LinearLayout where,View v){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1f);p.setMargins(dp(3),0,dp(3),0);where.addView(v,p);}
    private void begin(){
        stopPreview();screen=col();screen.setBackgroundColor(BG);screen.setPadding(dp(16),dp(12),dp(16),dp(10));
        setContentView(screen);
        if(android.os.Build.VERSION.SDK_INT>=35)screen.setOnApplyWindowInsetsListener((view,insets)->{
            android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars());
            view.setPadding(dp(16)+bars.left,dp(12)+bars.top,dp(16)+bars.right,dp(10)+bars.bottom);return insets;
        });
    }
    private void notice(String message){Toast.makeText(this,message,Toast.LENGTH_SHORT).show();}
    private void error(Throwable e){new AlertDialog.Builder(this).setTitle("Could not complete").setMessage(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage()).setPositiveButton("OK",null).show();}
    private void setBusy(String text){busy=true;pausePlayback();if(status!=null)status.setText(text);}
    private void clearBusy(){busy=false;if(status!=null)status.setText("Saved locally");}
    private void showHome(){
        project=null;timeline=null;begin();
        add(screen,label("EMOCUT / ENGINE",12,MINT,true));
        add(screen,label("Your cut starts here.",29,TEXT,true));
        add(screen,label("Independent, offline editing workspace",14,MUTED,false));
        add(screen,button("+  New project",true,this::newProject));
        add(screen,label("LOCAL PROJECTS",12,MUTED,true));
        status=label("Loading projects…",13,MUTED,false);add(screen,status);
        ScrollView sc=new ScrollView(this);LinearLayout list=col();sc.addView(list);screen.addView(sc,new LinearLayout.LayoutParams(-1,0,1f));
        worker.execute(()->{
            File[] dirs=root.listFiles(f->f.isDirectory()&&f.getName().matches("[a-f0-9-]{36}"));
            ArrayList<File> good=new ArrayList<>();ArrayList<Timeline> docs=new ArrayList<>();
            if(dirs!=null){Arrays.sort(dirs,Comparator.comparingLong(File::lastModified).reversed());
                for(File d:dirs)try{docs.add(Timeline.load(d));good.add(d);}catch(IOException ignored){}
            }
            main.post(()->{if(project!=null||isFinishing()||list.getWindowToken()==null)return;
                status.setText(docs.isEmpty()?"No projects yet. Create one and add your media.":docs.size()+" saved project(s)");
                for(int i=0;i<docs.size();i++){
                    Timeline d=docs.get(i);File f=good.get(i);LinearLayout card=col();card.setPadding(dp(14),dp(12),dp(14),dp(12));card.setBackground(shape(CARD,12));
                    add(card,label(d.title(),19,TEXT,true));add(card,label(d.clips().size()+" clips   •   "+time(d.durationUs()),13,MUTED,false));
                    card.setOnClickListener(v->{if(!busy)openProject(f);});add(list,card);
                }
            });
        });
    }
    private void newProject(){
        EditText name=new EditText(this);name.setSingleLine(true);name.setText("Untitled cut");
        new AlertDialog.Builder(this).setTitle("New project").setView(name).setNegativeButton("Cancel",null).setPositiveButton("Create",(d,w)->{
            try{
                File f=new File(root,UUID.randomUUID().toString());Timeline t=new Timeline(name.getText().toString(),Collections.emptyList());
                Timeline.save(f,t);project=f;timeline=t;selected=0;showEditor();
            }catch(Exception e){error(e);}
        }).show();
    }
    private void openProject(File f){
        try{timeline=Timeline.load(f);project=f;selected=0;showEditor();}catch(Exception e){showHome();error(e);}
    }
    private void showEditor(){
        boolean keepSequence=sequence;begin();sequence=keepSequence;
        LinearLayout header=row();weight(header,button("Projects",false,this::showHome));TextView title=label(timeline.title(),17,TEXT,true);title.setMaxLines(1);title.setGravity(Gravity.CENTER);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,2));weight(header,button("Export",true,this::startExport));add(screen,header);
        status=label(timeline.clips().size()+" clips   •   "+time(timeline.durationUs())+"   •   Saved locally",12,MUTED,false);add(screen,status);
        preview=new FrameLayout(this);preview.setBackground(shape(0xff05090c,12));screen.addView(preview,new LinearLayout.LayoutParams(-1,0,1f));
        LinearLayout controls=row();
        playButton=button("Play clip",false,()->{if(playing)pausePlayback();else playCurrent(false);});weight(controls,playButton);
        weight(controls,button("Play sequence",false,()->{if(timeline.clips().isEmpty())return;selected=0;showEditor();playCurrent(true);}));
        weight(controls,button("+ Add media",true,this::pickMedia));add(screen,controls);
        add(screen,label("TIMELINE · "+time(timeline.durationUs()),12,MINT,true));
        HorizontalScrollView strip=new HorizontalScrollView(this);strip.setHorizontalScrollBarEnabled(false);LinearLayout tracks=row();strip.addView(tracks);
        for(int i=0;i<timeline.clips().size();i++){
            final int index=i;Timeline.Clip c=timeline.clips().get(i);
            LinearLayout card=col();card.setPadding(dp(10),dp(9),dp(10),dp(8));GradientDrawable b=shape(i==selected?CARD2:CARD,9);
            if(i==selected)b.setStroke(dp(2),MINT);
            card.setBackground(b);TextView name=label((i+1)+"  "+c.kind().name(),12,i==selected?MINT:MUTED,true);add(card,name);
            TextView title2=label(c.name(),14,TEXT,true);title2.setMaxLines(1);add(card,title2);add(card,label(time(c.durationUs()),13,ORANGE,false));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(142),dp(96));p.rightMargin=dp(8);tracks.addView(card,p);
            card.setOnClickListener(v->{if(!busy){selected=index;showEditor();}});
        }
        if(timeline.clips().isEmpty())tracks.addView(label("Add a video or photo to start.",14,MUTED,false));
        screen.addView(strip,new LinearLayout.LayoutParams(-1,dp(102)));
        LinearLayout tools=row();weight(tools,button("Trim",false,this::trim));weight(tools,button("← Move",false,()->move(-1)));
        weight(tools,button("Move →",false,()->move(1)));weight(tools,button("Remove",false,this::remove));add(screen,tools);
        showCurrent();
    }
    private static String time(long us){long sec=us/1_000_000;return String.format(Locale.US,"%02d:%02d.%01d",sec/60,sec%60,(us/100_000)%10);}
    private Timeline.Clip current(){return timeline==null||timeline.clips().isEmpty()?null:timeline.clips().get(Math.min(selected,timeline.clips().size()-1));}
    private void showCurrent(){
        stopPreview();preview.removeAllViews();Timeline.Clip c=current();
        if(c==null){TextView t=label("Preview\nAdd your first clip",17,MUTED,true);t.setGravity(Gravity.CENTER);preview.addView(t,new FrameLayout.LayoutParams(-1,-1));return;}
        final int token=previewToken;
        try{
            File file=Timeline.asset(project,c);
            if(c.kind()==Timeline.Kind.PHOTO){
                ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.FIT_CENTER);preview.addView(image,new FrameLayout.LayoutParams(-1,-1));
                worker.execute(()->{Bitmap bmp=decodePhoto(file,720);main.post(()->{if(token==previewToken&&bmp!=null)image.setImageBitmap(bmp);else if(bmp!=null)bmp.recycle();});});
            }else{
                video=new VideoView(this);FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER);preview.addView(video,p);
                video.setVideoPath(file.getAbsolutePath());
                video.setOnPreparedListener(mp->{if(token!=previewToken)return;mp.setLooping(false);video.seekTo((int)(c.inUs()/1000));if(playing){video.start();main.removeCallbacks(tick);main.postDelayed(tick,80);}});
                video.setOnCompletionListener(mp->{if(token==previewToken&&playing)nextPlayback();});
                video.setOnErrorListener((mp,what,extra)->{if(token==previewToken){pausePlayback();notice("This video cannot be previewed by Android.");}return true;});
                // Prepare without playing sound; seeking displays the trim in-point.
                video.seekTo((int)(c.inUs()/1000));
            }
        }catch(IOException e){TextView t=label(e.getMessage(),14,ORANGE,false);t.setGravity(Gravity.CENTER);preview.addView(t,new FrameLayout.LayoutParams(-1,-1));}
    }
    private static Bitmap decodePhoto(File f,int max){
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getPath(),o);
        if(o.outWidth<=0||o.outHeight<=0)return null;int sample=1;
        while(Math.max(o.outWidth,o.outHeight)/sample>max*2)sample*=2;
        BitmapFactory.Options actual=new BitmapFactory.Options();actual.inSampleSize=sample;return BitmapFactory.decodeFile(f.getPath(),actual);
    }
    private void playCurrent(boolean all){
        Timeline.Clip c=current();if(c==null)return;sequence=all;playing=true;playToken++;if(playButton!=null)playButton.setText("Pause");
        if(c.kind()==Timeline.Kind.PHOTO){final int token=playToken;main.postDelayed(()->{if(playing&&token==playToken)nextPlayback();},c.durationUs()/1000);}
        else if(video!=null){video.seekTo((int)(c.inUs()/1000));video.start();main.removeCallbacks(tick);main.postDelayed(tick,180);}
    }
    private void nextPlayback(){
        boolean advance=sequence&&selected+1<timeline.clips().size();pausePlayback();
        if(advance){selected++;showEditor();playCurrent(true);}
    }
    private void pausePlayback(){
        playing=false;sequence=false;playToken++;main.removeCallbacks(tick);
        if(video!=null)try{video.pause();}catch(RuntimeException ignored){}
        if(playButton!=null)playButton.setText("Play clip");
    }
    private void stopPreview(){
        pausePlayback();previewToken++;if(video!=null){video.stopPlayback();video=null;}
    }
    private void commit(Timeline next,int newSelected){
        try{Timeline.save(project,next);timeline=next;selected=Math.max(0,Math.min(newSelected,next.clips().size()-1));showEditor();}
        catch(IOException e){error(e);}
    }
    private void move(int delta){if(current()==null)return;int next=selected+delta;if(next>=0&&next<timeline.clips().size())commit(timeline.move(selected,next),next);}
    private void remove(){if(current()==null)return;new AlertDialog.Builder(this).setTitle("Remove timeline clip?").setMessage("The imported source file remains in your project.").setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,w)->commit(timeline.remove(selected),selected)).show();}
    private void trim(){
        Timeline.Clip c=current();if(c==null)return;pausePlayback();
        LinearLayout content=col();content.setPadding(dp(20),dp(12),dp(20),dp(6));
        TextView info=label("",14,TEXT,false);add(content,info);
        SeekBar from=new SeekBar(this),to=new SeekBar(this);int scale=1000;
        from.setMax(scale);to.setMax(scale);from.setProgress((int)(c.inUs()*scale/c.sourceUs()));to.setProgress((int)(c.outUs()*scale/c.sourceUs()));
        Runnable refresh=()->info.setText("In "+time(c.sourceUs()*from.getProgress()/scale)+"    Out "+time(c.sourceUs()*to.getProgress()/scale));
        SeekBar.OnSeekBarChangeListener listener=new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int value,boolean user){refresh.run();}
            public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){}
        };from.setOnSeekBarChangeListener(listener);to.setOnSeekBarChangeListener(listener);
        add(content,label("In point",13,MUTED,true));add(content,from);add(content,label("Out point",13,MUTED,true));add(content,to);refresh.run();
        add(content,label("Video export snaps the in-point forward to an encoded keyframe; preview uses the chosen time.",12,MUTED,false));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Trim clip").setView(content).setNegativeButton("Cancel",null).setPositiveButton("Apply",null).create();
        dialog.setOnShowListener(x->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            long a=c.sourceUs()*from.getProgress()/scale,b=c.sourceUs()*to.getProgress()/scale;
            if(b-a<100_000){notice("Choose at least 0.1 seconds.");return;}dialog.dismiss();commit(timeline.replace(selected,c.trim(a,b)),selected);
        }));dialog.show();
    }
    private void pickMedia(){
        if(timeline.clips().size()>=Timeline.LIMIT){notice("50 clip limit reached.");return;}
        pausePlayback();Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"video/*","image/*"});i.addCategory(Intent.CATEGORY_OPENABLE);
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{startActivityForResult(i,PICK);}catch(android.content.ActivityNotFoundException e){error(e);}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==PICK&&result==RESULT_OK&&data!=null&&project!=null){
            LinkedHashSet<Uri> uris=new LinkedHashSet<>();
            if(data.getClipData()!=null)for(int i=0;i<data.getClipData().getItemCount();i++)uris.add(data.getClipData().getItemAt(i).getUri());
            if(data.getData()!=null)uris.add(data.getData());if(!uris.isEmpty())importMedia(uris);
        }else if(request==SAVE){
            File file=stagedExport;stagedExport=null;
            if(result==RESULT_OK&&data!=null&&data.getData()!=null&&file!=null)saveOutput(file,data.getData());
            else if(file!=null)file.delete();
        }
    }
    private String displayName(Uri uri){
        try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(c!=null&&c.moveToFirst()){String s=c.getString(0);if(s!=null&&!s.trim().isEmpty())return s.substring(0,Math.min(256,s.length()));}
        }catch(RuntimeException ignored){}
        return "Imported media";
    }
    private Timeline.Clip importOne(File directory,Uri uri)throws Exception{
        String mime=getContentResolver().getType(uri);
        if(mime==null)throw new IOException("Unknown media type.");
        Timeline.Kind kind=mime.startsWith("video/")?Timeline.Kind.VIDEO:mime.startsWith("image/")?Timeline.Kind.PHOTO:null;
        if(kind==null)throw new IOException("Only photos and videos can be imported.");
        String ext=mime.equals("video/mp4")?"mp4":mime.equals("image/jpeg")?"jpg":mime.equals("image/png")?"png":mime.equals("image/webp")?"webp":"media";
        File folder=new File(directory,"assets");if(!folder.isDirectory()&&!folder.mkdirs())throw new IOException("Media folder unavailable");
        String id=UUID.randomUUID()+"."+ext;File f=new File(folder,id);boolean complete=false;
        try{
            try(InputStream in=getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(f)){
                if(in==null)throw new IOException("Cannot open selected media.");
                byte[] bytes=new byte[128*1024];long size=0;int n;
                while((n=in.read(bytes))!=-1){size+=n;if(size>512L*1024*1024)throw new IOException("Media exceeds 512 MiB import limit.");out.write(bytes,0,n);}
                out.getFD().sync();if(size==0)throw new IOException("Empty media");
            }
            long duration=3_000_000;
            if(kind==Timeline.Kind.VIDEO){
                MediaMetadataRetriever meta=new MediaMetadataRetriever();
                try{meta.setDataSource(f.getAbsolutePath());String d=meta.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                    if(d==null)throw new IOException("Video duration unavailable.");duration=Math.multiplyExact(Long.parseLong(d),1000);}
                finally{try{meta.release();}catch(IOException ignored){}}
            }else{
                BitmapFactory.Options options=new BitmapFactory.Options();options.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getPath(),options);
                if(options.outWidth<=0||options.outHeight<=0)throw new IOException("Image cannot be decoded by Android.");
            }
            Timeline.Clip clip=new Timeline.Clip(id,displayName(uri),kind,duration,0,duration);complete=true;return clip;
        }finally{if(!complete)f.delete();}
    }
    private void importMedia(Collection<Uri> uris){
        final File directory=project;final Timeline start=timeline;setBusy("Importing selected files…");
        worker.execute(()->{
            Timeline next=start;ArrayList<String> failed=new ArrayList<>();
            for(Uri uri:uris){
                if(next.clips().size()>=Timeline.LIMIT){failed.add("50 clip limit reached.");break;}
                try{Timeline.Clip c=importOne(directory,uri);next=next.append(c);}
                catch(Exception e){failed.add(e.getMessage()==null?"Unreadable file":e.getMessage());}
            }
            try{Timeline.save(directory,next);Timeline done=next;main.post(()->{if(isFinishing())return;clearBusy();timeline=done;selected=done.clips().isEmpty()?0:Math.min(start.clips().size(),done.clips().size()-1);showEditor();
                if(!failed.isEmpty())new AlertDialog.Builder(this).setTitle("Some media was not imported").setMessage(String.join("\n",failed)).setPositiveButton("OK",null).show();
            });}catch(IOException e){main.post(()->{clearBusy();error(e);});}
        });
    }
    private void startExport(){
        if(timeline.clips().isEmpty()){notice("Add a video first.");return;}
        new AlertDialog.Builder(this).setTitle("Export MP4").setMessage("Lossless video remux (H.264 + matching AAC). Video trims snap forward to keyframes; photos and incompatible formats are refused, not silently skipped.")
            .setNegativeButton("Cancel",null).setPositiveButton("Export",(d,w)->export()).show();
    }
    private void export(){
        File directory=project;Timeline t=timeline;setBusy("Preparing MP4…");
        worker.execute(()->{
            File out=null;
            try{out=File.createTempFile("emocut-",".mp4",getCacheDir());Mp4Exporter.export(directory,t,out,(n,total)->main.post(()->{if(status!=null)status.setText("Exporting clip "+n+"/"+total);}));
                File ready=out;main.post(()->{if(isFinishing()){ready.delete();return;}clearBusy();stagedExport=ready;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("video/mp4");i.putExtra(Intent.EXTRA_TITLE,t.title()+".mp4");
                    try{startActivityForResult(i,SAVE);}catch(android.content.ActivityNotFoundException e){ready.delete();stagedExport=null;error(e);}
                });
            }catch(Exception e){if(out!=null)out.delete();main.post(()->{clearBusy();error(e);});}
        });
    }
    private void saveOutput(File file,Uri destination){
        setBusy("Saving MP4…");
        worker.execute(()->{
            try(InputStream in=new FileInputStream(file);OutputStream out=getContentResolver().openOutputStream(destination,"wt")){
                if(out==null)throw new IOException("Destination could not be opened.");byte[] buf=new byte[128*1024];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);out.flush();
                main.post(()->{clearBusy();notice("MP4 saved.");});
            }catch(IOException e){main.post(()->{clearBusy();error(e);});}
            finally{file.delete();}
        });
    }
}
