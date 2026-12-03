package com.pinhaokan.collage;
import android.content.*;
import android.database.Cursor;
import android.provider.MediaStore;
import java.util.*;
final class Gallery {
 static List<Photo> load(ContentResolver resolver) {
  List<Photo> result=new ArrayList<>();
  String[] columns={"_id","_display_name","bucket_display_name","relative_path","width","height"};
  try(Cursor c=resolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,columns,null,null,"date_added DESC, _id DESC")) {
   if(c!=null) while(c.moveToNext()) {
    String path=c.getString(3), album=c.getString(2),name=c.getString(1);
    if(path==null) path="";
    if(album==null) album="未分类";
    result.add(new Photo(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,c.getLong(0)),name==null?"照片":name,album,path,c.getInt(4),c.getInt(5)));
   }
  }
  return result;
 }
}
