package org.emocut.engine;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Independent, versioned project document. Only private, relative asset IDs are persisted. */
public final class Timeline {
    public static final int LIMIT=50;
    private static final int MAGIC=0x454D4531;
    public enum Kind { VIDEO, PHOTO }
    public record Clip(String asset, String name, Kind kind, long sourceUs, long inUs, long outUs) {
        public Clip {
            Objects.requireNonNull(asset);Objects.requireNonNull(name);Objects.requireNonNull(kind);
            if(!asset.matches("[a-f0-9-]{36}\\.(mp4|jpg|png|webp|media)"))throw new IllegalArgumentException("Asset identifier");
            if(name.trim().isEmpty()||name.length()>256)throw new IllegalArgumentException("Clip name");
            if(sourceUs<=0||sourceUs>86_400_000_000L||inUs<0||outUs<=inUs||outUs>sourceUs)
                throw new IllegalArgumentException("Invalid trim");
        }
        public long durationUs(){return outUs-inUs;}
        public Clip trim(long from,long to){return new Clip(asset,name,kind,sourceUs,from,to);}
    }
    private final String title;
    private final List<Clip> clips;
    public Timeline(String title,List<Clip> clips){
        this.title=Objects.requireNonNull(title).trim();
        if(this.title.isEmpty()||this.title.length()>80||clips.size()>LIMIT)throw new IllegalArgumentException("Project bounds");
        this.clips=Collections.unmodifiableList(new ArrayList<>(clips));
    }
    public String title(){return title;}
    public List<Clip> clips(){return clips;}
    public long durationUs(){long sum=0;for(Clip c:clips)sum=Math.addExact(sum,c.durationUs());return sum;}
    public Timeline append(Clip clip){var next=new ArrayList<>(clips);next.add(clip);return new Timeline(title,next);}
    public Timeline replace(int at,Clip c){var next=new ArrayList<>(clips);next.set(at,c);return new Timeline(title,next);}
    public Timeline remove(int at){var next=new ArrayList<>(clips);next.remove(at);return new Timeline(title,next);}
    public Timeline move(int from,int to){
        if(from<0||to<0||from>=clips.size()||to>=clips.size())throw new IndexOutOfBoundsException();
        var next=new ArrayList<>(clips);var c=next.remove(from);next.add(to,c);return new Timeline(title,next);
    }
    public static void save(File directory,Timeline timeline)throws IOException{
        if(!directory.isDirectory()&&!directory.mkdirs())throw new IOException("Project directory unavailable");
        Path dest=directory.toPath().resolve("timeline.bin"),tmp=Files.createTempFile(directory.toPath(),"timeline-", ".draft");
        try {
            try(FileOutputStream file=new FileOutputStream(tmp.toFile());DataOutputStream out=new DataOutputStream(new BufferedOutputStream(file))){
                out.writeInt(MAGIC);out.writeInt(1);out.writeUTF(timeline.title());out.writeInt(timeline.clips().size());
                for(Clip c:timeline.clips()){
                    out.writeUTF(c.asset());out.writeUTF(c.name());out.writeByte(c.kind().ordinal());
                    out.writeLong(c.sourceUs());out.writeLong(c.inUs());out.writeLong(c.outUs());
                }
                out.flush();file.getFD().sync();
            }
            // Never fall back to a non-atomic replacement. The previous project
            // stays valid if the filesystem cannot commit the temp file.
            Files.move(tmp,dest,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
        } finally { Files.deleteIfExists(tmp); }
    }
    public static Timeline load(File directory)throws IOException {
        File f=new File(directory,"timeline.bin");
        if(f.length()>256*1024)throw new IOException("Oversized project");
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(f)))){
            if(in.readInt()!=MAGIC||in.readInt()!=1)throw new IOException("Unknown project version");
            String title=in.readUTF();int count=in.readInt();
            if(count<0||count>LIMIT)throw new IOException("Invalid clip count");
            ArrayList<Clip> clips=new ArrayList<>();
            for(int i=0;i<count;i++){
                String id=in.readUTF(),name=in.readUTF();int kind=in.readUnsignedByte();
                if(kind>=Kind.values().length)throw new IOException("Invalid media kind");
                clips.add(new Clip(id,name,Kind.values()[kind],in.readLong(),in.readLong(),in.readLong()));
            }
            if(in.read()!=-1)throw new IOException("Unexpected project data");
            return new Timeline(title,clips);
        }catch(IllegalArgumentException ex){throw new IOException("Invalid project",ex);}
    }
    public static File asset(File directory,Clip c)throws IOException{
        File folder=new File(directory,"assets");
        File file=new File(folder,c.asset());
        if(!file.getCanonicalFile().getParentFile().equals(folder.getCanonicalFile()))throw new IOException("Unsafe asset");
        if(!file.isFile())throw new FileNotFoundException("Media missing: "+c.name());
        return file;
    }
}
