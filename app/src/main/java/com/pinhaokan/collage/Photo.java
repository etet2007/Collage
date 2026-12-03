package com.pinhaokan.collage;
import android.net.Uri;
final class Photo {
 final Uri uri;
 final String name,album,path;
 int width,height;
 Photo(Uri uri,String name,String album,String path,int width,int height) {
  this.uri=uri;this.name=name;this.album=album;this.path=path;this.width=width;this.height=height;
 }
}
