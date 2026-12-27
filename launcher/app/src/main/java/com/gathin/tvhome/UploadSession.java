package com.gathin.tvhome;

import java.io.*;
import java.security.SecureRandom;
import java.util.Base64;

/** A new private URL for each visible pairing dialog. No permanent shared credential. */
final class UploadSession {
    final String path;
    UploadSession(){
        byte[] bytes=new byte[16];
        new SecureRandom().nextBytes(bytes);
        path="/"+Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)+"/";
    }
    String route(String line) throws IOException {
        String[] parts=line.split(" ",3);
        if(parts.length!=3 || !parts[1].startsWith(path))throw new IOException("Pairing required");
        return parts[0]+" /"+parts[1].substring(path.length())+" "+parts[2];
    }
    static void receive(InputStream in,File file,long length,long max) throws IOException {
        if(length<=0 || length>max)throw new IOException("Invalid image size");
        boolean done=false;
        try {
            try(OutputStream out=new FileOutputStream(file)){
                byte[] buf=new byte[8192];
                while(length>0){
                    int n=in.read(buf,0,(int)Math.min(buf.length,length));
                    if(n<=0)throw new EOFException();
                    out.write(buf,0,n);
                    length-=n;
                }
            }
            android.graphics.BitmapFactory.Options bounds=new android.graphics.BitmapFactory.Options();
            bounds.inJustDecodeBounds=true;
            android.graphics.BitmapFactory.decodeFile(file.getPath(),bounds);
            if(bounds.outWidth<=0 || bounds.outHeight<=0 || (long)bounds.outWidth*bounds.outHeight>48000000)
                throw new IOException("Invalid image");
            done=true;
        } finally {
            if(!done)file.delete();
        }
    }
}
