package dev.mobilecodex.app.core;
import java.io.*;import java.nio.file.*;import java.util.*;import java.util.zip.*;
/** Converts a bounded ordinary source ZIP into the existing verified app backup format. */
public final class SourceArchive {
 private SourceArchive(){}
 public static String normalize(Path input,Path output)throws IOException {
  var limits=SourceBackup.DEFAULT;if(Files.size(input)>limits.zipBytes())throw new IOException("ZIP 크기 상한을 초과했습니다.");
  Path stage=Files.createTempDirectory(output.getParent(),"source-unpack-");
  try(ZipFile zip=new ZipFile(input.toFile())) {
   if(zip.getEntry("backup.json")!=null){SourceBackup.inspect(input,limits);Files.copy(input,output,StandardCopyOption.REPLACE_EXISTING);return "app-backup";}
   var names=new HashSet<String>();long total=0;int count=0;String top=null;boolean wrapped=true;
   var entries=zip.entries();
   while(entries.hasMoreElements()){
    ZipEntry e=entries.nextElement();if(++count>limits.entries())throw new IOException("ZIP 파일 수 상한을 초과했습니다.");
    String n=e.getName();if(e.isDirectory()&&n.endsWith("/"))n=n.substring(0,n.length()-1);
    if(n.isBlank()||n.startsWith("/")||n.indexOf('\\')>=0||n.chars().anyMatch(c->c<32||c==127))throw new IOException("ZIP 상대 경로가 올바르지 않습니다.");
    String[] parts=n.split("/",-1);if(parts.length>limits.depth())throw new IOException("ZIP 경로 깊이 상한을 초과했습니다.");
    for(String part:parts)if(part.isEmpty()||part.equals(".")||part.equals(".."))throw new IOException("ZIP 경로 이탈을 거부했습니다.");
    if(!names.add(n))throw new IOException("ZIP 중복 경로를 거부했습니다.");
    if(!e.isDirectory()){if(parts.length<2)wrapped=false;if(top==null)top=parts[0];else if(!top.equals(parts[0]))wrapped=false;}
    Path dest=stage.resolve(n);if(!dest.normalize().startsWith(stage))throw new IOException("ZIP 경로 이탈을 거부했습니다.");
    if(e.isDirectory()){Files.createDirectories(dest);continue;}Files.createDirectories(dest.getParent());long size=0;
    try(InputStream in=zip.getInputStream(e);OutputStream out=Files.newOutputStream(dest,StandardOpenOption.CREATE_NEW)){byte[] b=new byte[65536];int k;while((k=in.read(b))!=-1){size+=k;total+=k;if(size>limits.fileBytes()||total>limits.totalBytes())throw new IOException("ZIP 압축 해제 크기 상한을 초과했습니다.");out.write(b,0,k);}}
   }
   if(total==0)throw new IOException("소스 ZIP이 비어 있습니다.");Path root=wrapped&&top!=null?stage.resolve(top):stage;
   SourceBackup.write(root,wrapped?top:"Imported source",output,limits);return "source-zip";
  } finally {try(var files=Files.walk(stage)){for(Path f:files.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(f);}}
 }
}
