package dev.mobilecodex.app;
import android.content.*;import android.database.Cursor;import android.net.Uri;import android.os.Environment;import android.provider.MediaStore;
import org.json.JSONObject;import java.io.*;import java.security.*;import static dev.mobilecodex.app.core.Json.obj;
/** App-owned Downloads row remains pending until a read-back hash succeeds. */
final class DownloadsApk {
 private DownloadsApk(){}
 private static String hash(InputStream in,long expected)throws Exception{MessageDigest d=MessageDigest.getInstance("SHA-256");byte[] b=new byte[65536];long size=0;int n;while((n=in.read(b))!=-1){size+=n;if(size>expected)throw new IOException("APK size changed");d.update(b,0,n);}if(size!=expected)throw new IOException("APK size changed");StringBuilder h=new StringBuilder();for(byte v:d.digest())h.append(String.format(java.util.Locale.ROOT,"%02x",v&255));return h.toString();}
 static JSONObject verify(Context context,File source,Uri uri)throws Exception {
  String expected;long size=source.length();try(InputStream in=new FileInputStream(source)){expected=hash(in,size);}
  String actual;try(InputStream in=context.getContentResolver().openInputStream(uri)){if(in==null)throw new IOException("Cannot verify saved APK");actual=hash(in,size);}
  if(!expected.equals(actual))throw new IOException("Saved APK verification failed");
  String name;try(Cursor c=context.getContentResolver().query(uri,new String[]{MediaStore.MediaColumns.DISPLAY_NAME},null,null,null)){if(c==null||!c.moveToFirst())throw new IOException("Cannot confirm APK filename");name=c.getString(0);if(name==null||name.isBlank())throw new IOException("Cannot confirm APK filename");}
  return obj("saved",true,"verified",true,"name",name,"uri",uri.toString(),"sha256",expected,"bytes",size);
 }
 static JSONObject save(Context context,File source,String name)throws Exception {
  ContentResolver resolver=context.getContentResolver();ContentValues values=new ContentValues();values.put(MediaStore.MediaColumns.DISPLAY_NAME,name);values.put(MediaStore.MediaColumns.MIME_TYPE,"application/vnd.android.package-archive");values.put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/");values.put(MediaStore.MediaColumns.IS_PENDING,1);
  Uri uri=resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values);if(uri==null)throw new IOException("Cannot create Downloads APK");boolean saved=false;
  try {
   try(InputStream in=new FileInputStream(source);OutputStream out=resolver.openOutputStream(uri,"w")){if(out==null)throw new IOException("Cannot open Downloads APK");byte[] b=new byte[65536];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}
   JSONObject result=verify(context,source,uri);ContentValues published=new ContentValues();published.put(MediaStore.MediaColumns.IS_PENDING,0);if(resolver.update(uri,published,null,null)!=1)throw new IOException("Cannot publish Downloads APK");
   saved=true;return result.put("location","Download/"+result.getString("name"));
  }finally{if(!saved)try{resolver.delete(uri,null,null);}catch(Exception ignored){}}
 }
}
